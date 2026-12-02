// Databricks notebook source
// MAGIC %md
// MAGIC # Repair invalid Cosmos DB IDs, then delete normally
// MAGIC This is a **synthetic, disposable-data demonstration**, not a production migration.
// MAGIC **Live-validated with disposable synthetic data on 2026-12-02.** See the README for results and runtime scope.
// MAGIC Based on https://learn.microsoft.com/en-us/azure/cosmos-db/troubleshoot-not-found#invalid-character-in-an-item-id
// MAGIC The documented repair is **RID-addressed replacement with a new ID**, not URL-encoding a delete request.
// MAGIC Requires Spark 3.5 / Scala 2.12, JDK 11+, and Maven library
// MAGIC `com.azure.cosmos.spark:azure-cosmos-spark_3-5_2-12:4.47.0`.
// MAGIC Supply `COSMOS_ENDPOINT` and `COSMOS_KEY` through your platform's secret injection, never notebook literals.
// MAGIC Use an approved network path. No TLS bypass, firewall changes, existing-container scans, or application-level write retries.
// MAGIC Configure cluster `spark.redaction.regex` to include `(?i)secret|password|token|key`
// MAGIC and disable verbose HTTP wire logging before running. Do not display configuration or credentials.

// COMMAND ----------
import java.net.{URI, URLEncoder}
import java.net.http.{HttpClient, HttpRequest, HttpResponse}
import java.nio.charset.StandardCharsets.UTF_8
import java.time.{Duration, ZonedDateTime, ZoneOffset}
import java.time.format.DateTimeFormatter
import java.util.{Base64, Locale, UUID}
import java.util.concurrent.{Callable, Executors, TimeUnit, TimeoutException}
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import com.fasterxml.jackson.databind.{JsonNode, ObjectMapper}
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fasterxml.jackson.core.JsonProcessingException
import org.apache.spark.SparkException
import org.apache.spark.sql.{Row, SparkSession}
import org.apache.spark.sql.types.{StringType, StructField, StructType}
import scala.collection.JavaConverters._
import scala.collection.mutable.ArrayBuffer
import azure_cosmos_spark.com.azure.cosmos.CosmosException

object CosmosInvalidIdWorkaround {
  private val mapper = new ObjectMapper()
  private val httpDate = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.US)
  private val systemFields = Set("_rid", "_self", "_etag", "_ts", "_attachments")
  val invalidIdQuery =
    """SELECT * FROM c WHERE CONTAINS(c.id, "/") OR CONTAINS(c.id, "#") OR CONTAINS(c.id, "?") OR CONTAINS(c.id, "\\")"""
  def invalid(id: String): Boolean = id.exists("/#?\\".contains(_))
  def encodedId(id: String): String = {
    val result = Base64.getEncoder.encodeToString(id.getBytes(UTF_8)).replace('/', '!')
    // Conservative demo bound; deliberately refuse oversized repairs instead of truncating identities.
    require(result.nonEmpty && result.getBytes(UTF_8).length <= 255,
      "Encoded ID exceeds this demonstration's conservative 255-byte limit")
    require(!invalid(result), "Encoding produced an invalid ID")
    result
  }
  def userBody(document: JsonNode): ObjectNode = {
    val copy = document.deepCopy[ObjectNode]()
    systemFields.foreach(copy.remove)
    copy
  }
  def replacement(document: JsonNode): ObjectNode = {
    require(document.isObject && document.path("id").isTextual && document.path("pk").isTextual,
      "This demonstration requires an object with string id and pk")
    require(invalid(document.path("id").asText()), "Only invalid IDs may be repaired")
    userBody(document).put("id", encodedId(document.path("id").asText()))
  }
  def ridPath(self: String, containerSelf: String): String = {
    val path = self.stripSuffix("/")
    val parent = containerSelf.stripSuffix("/")
    require(parent.matches("dbs/[^/]+/colls/[^/]+"), "Invalid RID container link")
    require(path.startsWith(parent + "/docs/") &&
      path.substring(parent.length + 6).matches("[^/]+"), "Unexpected document RID link")
    path
  }
  final case class Reply(status: Int, json: JsonNode, activity: String, substatus: String,
                         continuation: Option[String] = None)
  final class RestFailure(val status: Int) extends RuntimeException(s"Cosmos REST HTTP $status; see safe request evidence")
  def expectedDeleteRejection(error: Throwable): Option[(Int, Int)] = {
    val causes = Iterator.iterate(error)(_.getCause).take(32).takeWhile(_ != null).toVector
    val status = causes.collectFirst {
      case cosmos: CosmosException => (cosmos.getStatusCode, cosmos.getSubStatusCode)
    }.orElse {
      // Spark can drop a non-serializable executor exception's cause, retaining only its description.
      // Accept only the pinned connector's bulk DELETE failure format; all other descriptions fail closed.
      causes.collectFirst { case spark: SparkException => spark }.flatMap { spark =>
        val marker = """{"ClassName":"BulkOperationFailedException","""
        val message = Option(spark.getMessage).getOrElse("")
        val offset = message.indexOf(marker)
        if (offset < 0) None
        else {
          val description = message.substring(offset).takeWhile(c => c != '\n' && c != '\r')
          try {
            val json = mapper.readTree(description)
            val statusPattern = "^All retries exhausted for 'DELETE' bulk operation - statusCode=\\[(400|404):0\\] ".r
            Option(json).filter(node => node.path("ClassName").asText() == "BulkOperationFailedException" &&
              node.path("statusCode").isInt).flatMap { node =>
              statusPattern.findFirstMatchIn(node.path("innerErrorMessage").asText())
                .filter(matched => matched.group(1).toInt == node.path("statusCode").asInt())
                .map(matched => (matched.group(1).toInt, 0))
            }
          } catch { case _: JsonProcessingException => None }
        }
      }
    }
    status.filter { case (http, substatus) => Set(400, 404).contains(http) && substatus == 0 }
  }
  private final class Rest(endpoint: String, key: String) {
    private val base = URI.create(endpoint)
    require(base.getScheme == "https" && base.getRawQuery == null &&
      base.getRawFragment == null && base.getUserInfo == null &&
      Option(base.getPath).forall(p => p.isEmpty || p == "/"), "Use a bare HTTPS Cosmos endpoint")
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
      .followRedirects(HttpClient.Redirect.NEVER).build()
    private var session: Option[String] = None
    val evidence = ArrayBuffer.empty[ObjectNode]
    def request(label: String, method: String, kind: String, authResource: String,
                path: String, body: Option[JsonNode] = None,
                extra: Map[String, String] = Map.empty): Reply = {
      require(!path.startsWith("/") && !path.contains(".."), "Unexpected REST path")
      val date = httpDate.format(ZonedDateTime.now(ZoneOffset.UTC))
      val text = s"${method.toLowerCase(Locale.ROOT)}\n$kind\n$authResource\n${date.toLowerCase(Locale.ROOT)}\n\n"
      val mac = Mac.getInstance("HmacSHA256")
      mac.init(new SecretKeySpec(Base64.getDecoder.decode(key), "HmacSHA256"))
      val sig = Base64.getEncoder.encodeToString(mac.doFinal(text.getBytes(UTF_8)))
      val authorization = URLEncoder.encode(s"type=master&ver=1.0&sig=$sig", "UTF-8")
      val builder = HttpRequest.newBuilder(base.resolve("/" + path)).timeout(Duration.ofSeconds(45))
        .header("authorization", authorization).header("x-ms-date", date)
        .header("x-ms-version", "2018-12-31")
      val contentType = extra.getOrElse("Content-Type", "application/json")
      builder.header("Content-Type", contentType)
      if (kind == "docs") {
        builder.header("x-ms-consistency-level", "Session")
        session.foreach(s => builder.header("x-ms-session-token", s))
      }
      extra.filterNot(_._1 == "Content-Type").foreach { case (k, v) => builder.header(k, v) }
      val publisher = body.map(b => HttpRequest.BodyPublishers.ofString(b.toString, UTF_8))
        .getOrElse(HttpRequest.BodyPublishers.noBody())
      val response = http.send(builder.method(method, publisher).build(), HttpResponse.BodyHandlers.ofString(UTF_8))
      val activity = response.headers().firstValue("x-ms-activity-id").orElse("")
      val sub = response.headers().firstValue("x-ms-substatus").orElse("not supplied")
      val event = mapper.createObjectNode().put("label", label).put("http", response.statusCode())
        .put("activityId", activity).put("substatus", sub)
      evidence += event
      println(event.toString)
      // Do not print raw failure bodies: they may contain request details.
      if (response.statusCode() == 403) {
        throw new RuntimeException(s"HTTP 403 activityId=$activity; stop without changing access settings.")
      }
      if (response.statusCode() >= 400) throw new RestFailure(response.statusCode())
      if (kind == "docs") {
        val token = response.headers().firstValue("x-ms-session-token")
        if (token.isPresent) session = Some(token.get())
      }
      val json = if (response.body().isEmpty) mapper.nullNode() else mapper.readTree(response.body())
      val next = response.headers().firstValue("x-ms-continuation")
      Reply(response.statusCode(), json, activity, sub,
        if (next.isPresent && next.get().nonEmpty) Some(next.get()) else None)
    }
    def pkHeader(pk: String): Map[String, String] =
      Map("x-ms-documentdb-partitionkey" -> mapper.createArrayNode().add(pk).toString)
    def query(label: String, collection: String, pk: String, id: Option[String]): Vector[JsonNode] = {
      val sql = id.map(_ => "SELECT * FROM c WHERE c.pk = @pk AND c.id = @id")
        .getOrElse("SELECT * FROM c WHERE c.pk = @pk AND (" + invalidIdQuery.split(" WHERE ", 2)(1) + ")")
      val body = mapper.createObjectNode().put("query", sql)
      val params = body.putArray("parameters")
      params.addObject().put("name", "@pk").put("value", pk)
      id.foreach(v => params.addObject().put("name", "@id").put("value", v))
      var continuation: Option[String] = None
      val found = ArrayBuffer.empty[JsonNode]
      var page = 0
      do {
        val reply = request(label + "-page-" + page, "POST", "docs", collection, collection + "/docs", Some(body),
          pkHeader(pk) ++ Map("Content-Type" -> "application/query+json",
            "x-ms-documentdb-isquery" -> "true", "x-ms-max-item-count" -> "-1") ++
            continuation.map(t => Map("x-ms-continuation" -> t)).getOrElse(Map.empty))
        require(reply.status == 200, "Unexpected query response")
        require(reply.json.path("Documents").isArray, "Query response has no Documents array")
        found ++= reply.json.path("Documents").elements().asScala
        page += 1
        continuation = reply.continuation
      } while (continuation.nonEmpty && page < 50)
      require(continuation.isEmpty, "Query exceeded the page safety bound; results are incomplete")
      found.toVector
    }
  }
  private def sparkDelete(spark: SparkSession, endpoint: String, key: String,
                          db: String, coll: String, id: String, pk: String): String = {
    val group = "invalid-id-demo-" + UUID.randomUUID().toString
    val executor = Executors.newSingleThreadExecutor()
    val job = executor.submit(new Callable[String] {
      override def call(): String = {
        spark.sparkContext.setJobGroup(group, "One synthetic Cosmos ItemDelete", true)
        try {
          val schema = StructType(Seq(StructField("id", StringType, false), StructField("pk", StringType, false)))
          val frame = spark.createDataFrame(spark.sparkContext.parallelize(Seq(Row(id, pk)), 1), schema)
          frame.write.format("cosmos.oltp").mode("append").options(Map(
            "spark.cosmos.accountEndpoint" -> endpoint, "spark.cosmos.accountKey" -> key,
            "spark.cosmos.database" -> db, "spark.cosmos.container" -> coll,
            "spark.cosmos.useGatewayMode" -> "true", "spark.cosmos.write.strategy" -> "ItemDelete",
            "spark.cosmos.write.bulk.enabled" -> "true")).save()
          "completed"
        } finally { spark.sparkContext.clearJobGroup() }
      }
    })
    try { job.get(180, TimeUnit.SECONDS) }
    catch {
      case _: TimeoutException =>
        spark.sparkContext.cancelJobGroup(group)
        job.cancel(true)
        // Do not proceed to repair while a timed-out writer could still execute.
        throw new RuntimeException("Spark timeout: repair aborted; a cancelled write may still be in flight")
      case error: java.util.concurrent.ExecutionException =>
        val expected = if (invalid(id)) expectedDeleteRejection(error) else None
        expected match {
          case Some((http, substatus)) =>
            println(s"Spark invalid-ID rejection: HTTP $http/$substatus")
            "failed"
          case None =>
            val classes = Iterator.iterate(error: Throwable)(_.getCause).take(32).takeWhile(_ != null)
              .map(_.getClass.getName).mkString(" -> ")
            println("Spark failure classes: " + classes)
            // Do not expose an exception chain that may contain connection options or credentials.
            throw new RuntimeException("Spark delete failed unexpectedly; repair aborted. Review redacted platform diagnostics.")
        }
    } finally { executor.shutdownNow() }
  }
  def selfTest(): Unit = {
    assert(httpDate.format(ZonedDateTime.of(2026, 1, 2, 3, 4, 5, 0, ZoneOffset.UTC)) ==
      "Fri, 02 Jan 2026 03:04:05 GMT")
    val ids = Seq("uri-reference", "/uri-reference", "uri/reference", "uri-reference/",
      "a#b", "a?b", "a\\b", "\u00ff/slash", "\uffff")
    ids.foreach { id =>
      val encoded = encodedId(id)
      assert(!invalid(encoded))
      assert(new String(Base64.getDecoder.decode(encoded.replace('!', '/')), UTF_8) == id)
    }
    assert(!invalid("uri-reference") && ids.slice(1, 7).forall(invalid))
    assert(encodedId("\uffff").contains("!"), "Base64 slash replacement was not exercised")
    val original = mapper.readTree("""{"id":"/a","pk":"p","nested":{"n":1},"_rid":"rid","_etag":"e"}""")
    val changed = replacement(original)
    assert(original.path("id").asText() == "/a" && changed.path("id").asText() == "L2E=")
    assert(changed.path("pk").asText() == "p" && changed.path("nested").path("n").asInt() == 1)
    assert(!changed.has("_rid") && !changed.has("_etag"))
    assert(changed == mapper.readTree("""{"id":"L2E=","pk":"p","nested":{"n":1}}"""))
    assert(ridPath("dbs/AA==/colls/BB==/docs/CC==/", "dbs/AA==/colls/BB==/") ==
      "dbs/AA==/colls/BB==/docs/CC==")
    try { encodedId("x" * 256); throw new AssertionError("Long ID accepted") }
    catch { case _: IllegalArgumentException => () }
    try {
      ridPath("dbs/AA==/colls/OTHER/docs/CC==/", "dbs/AA==/colls/BB==/")
      throw new AssertionError("Foreign container link accepted")
    } catch { case _: IllegalArgumentException => () }
    Seq("""{"id":"valid","pk":"p"}""", """{"id":42,"pk":"p"}""",
      """{"id":"/a","pk":null}""").foreach { json =>
      try { replacement(mapper.readTree(json)); throw new AssertionError("Unsafe repair accepted") }
      catch { case _: IllegalArgumentException => () }
    }
    Seq(400, 404).foreach { status =>
      assert(expectedDeleteRejection(new RuntimeException(new CosmosException(status, "synthetic") {})).nonEmpty)
    }
    Seq(401, 403, 408, 409, 412, 429, 500, 503).foreach { status =>
      assert(expectedDeleteRejection(new CosmosException(status, "synthetic") {}).isEmpty)
    }
    assert(expectedDeleteRejection(new CosmosException(404, "synthetic") {
      override def getSubStatusCode(): Int = 1002
    }).isEmpty)
    assert(expectedDeleteRejection(new java.io.IOException("synthetic network failure")).isEmpty)
    def serializedFailure(status: String, operation: String = "DELETE"): SparkException = {
      val body = mapper.createObjectNode().put("ClassName", "BulkOperationFailedException")
        .put("statusCode", status.takeWhile(_ != ':').toInt).put("innerErrorMessage",
        s"All retries exhausted for '$operation' bulk operation - statusCode=[$status] itemId=[synthetic]")
      new SparkException("Job aborted: " + body.toString)
    }
    Seq("400:0", "404:0").foreach { status =>
      assert(expectedDeleteRejection(serializedFailure(status)).nonEmpty)
    }
    Seq("503:0", "404:1002", "400", "400:01").foreach { status =>
      assert(expectedDeleteRejection(serializedFailure(status)).isEmpty)
    }
    assert(expectedDeleteRejection(serializedFailure("400:0", "UPSERT")).isEmpty)
    assert(expectedDeleteRejection(new SparkException("""{"ClassName":"BulkOperationFailedException",not JSON""")).isEmpty)
    assert(expectedDeleteRejection(new SparkException(
      """{"ClassName":"BulkOperationFailedException","statusCode":503,"innerErrorMessage":"All retries exhausted for 'DELETE' bulk operation - statusCode=[400:0] itemId=[synthetic]"}""")).isEmpty)
    assert(expectedDeleteRejection(new SparkException("""Other failure: {"statusCode":400,"subStatusCode":0}""")).isEmpty)
    println("OFFLINE CHECKS PASSED: HTTP date, encoding, payload preservation, RID-path and size guards, repair and failure guards")
  }
  def run(spark: SparkSession): Unit = {
    require(spark.version.startsWith("3.5."), "Requires Spark 3.5.x")
    val redaction = spark.sparkContext.getConf.get("spark.redaction.regex", "")
    require(redaction.r.findFirstIn("spark.cosmos.accountKey").nonEmpty &&
      redaction.r.findFirstIn("COSMOS_KEY").nonEmpty,
      "Configure cluster spark.redaction.regex to include (?i)secret|password|token|key, then restart")
    spark.conf.set("spark.sql.redaction.options.regex", "(?i)url|secret|password|token|key")
    val pomPath = "META-INF/maven/com.azure.cosmos.spark/azure-cosmos-spark_3-5_2-12/pom.properties"
    val pom = Option(Thread.currentThread().getContextClassLoader.getResourceAsStream(pomPath))
      .getOrElse(throw new IllegalArgumentException("Install the pinned Cosmos Spark 4.47.0 connector"))
    val properties = new java.util.Properties()
    try { properties.load(pom) } finally { pom.close() }
    require(properties.getProperty("version") == "4.47.0", "This notebook requires connector 4.47.0")
    val endpoint = sys.env.getOrElse("COSMOS_ENDPOINT", throw new IllegalArgumentException("Set COSMOS_ENDPOINT"))
    val key = sys.env.getOrElse("COSMOS_KEY", throw new IllegalArgumentException("Inject COSMOS_KEY through secrets"))
    val rest = new Rest(endpoint, key)
    val runId = UUID.randomUUID().toString.replace("-", "")
    val db = "invalid-id-demo-" + runId
    val collection = s"dbs/$db/colls/items"
    var created = false
    var databaseRid = ""
    val matrix = ArrayBuffer.empty[ObjectNode]
    try {
      require(rest.request("signed-read-only-probe", "GET", "dbs", "", "dbs").status == 200)
      println(s"Spark=${spark.version} Scala=${util.Properties.versionNumberString} Java=${System.getProperty("java.version")}; Connector=4.47.0; Gateway=true")
      println("DISPOSABLE DATABASE (retain for recovery if interrupted): " + db)
      val database = rest.request("create-disposable-database", "POST", "dbs", "", "dbs",
        Some(mapper.createObjectNode().put("id", db)))
      require(database.status == 201, "Database not newly created")
      created = true
      databaseRid = database.json.path("_rid").asText()
      val body = mapper.createObjectNode().put("id", "items")
      val partitionKey = body.putObject("partitionKey").put("kind", "Hash")
      partitionKey.putArray("paths").add("/pk")
      val container = rest.request("create-disposable-container", "POST", "colls", s"dbs/$db",
        s"dbs/$db/colls", Some(body), Map("x-ms-offer-throughput" -> "400"))
      require(container.status == 201, "Container not newly created")
      val containerSelf = container.json.path("_self").asText()
      Seq("uri-reference", "/uri-reference", "uri/reference", "uri-reference/").zipWithIndex.foreach {
        case (id, index) =>
          val pk = runId + "-" + index
          val row = mapper.createObjectNode().put("originalId", id).put("pk", pk)
          matrix += row
          val fixture = mapper.createObjectNode().put("id", id).put("pk", pk).put("synthetic", true)
          fixture.putObject("payload").put("message", "preserve this content").put("number", index)
          val seeded = try {
            val seed = rest.request("seed-" + index, "POST", "docs", collection, collection + "/docs",
              Some(fixture), rest.pkHeader(pk))
            require(seed.status == 201, "Fixture was not newly created")
            row.put("seedStatus", seed.status)
            true
          } catch {
            case rejection: RestFailure if rejection.status == 400 =>
              row.put("seedStatus", 400).put("verdict", "seed rejected; not a delete result")
              false
          }
          if (seeded) {
            val before = rest.query("before-" + index, collection, pk, Some(id))
            require(before.size == 1, "Fixture must exist before original delete")
            val oldRid = before.head.path("_rid").asText()
            row.put("beforeRid", oldRid)
            row.put("originalSparkOutcome", sparkDelete(spark, endpoint, key, db, "items", id, pk))
            val after = rest.query("after-original-" + index, collection, pk, Some(id))
            row.put("existsAfterOriginal", after.nonEmpty).put("afterOriginalCount", after.size)
            after.headOption.foreach(item => row.put("afterOriginalRid", item.path("_rid").asText()))
            if (after.isEmpty) row.put("verdict", "original delete removed item; no repair needed")
            else {
              require(after.size == 1 && after.head.path("_rid").asText() == oldRid, "Fixture identity changed")
              require(invalid(id), "Valid control survived; stop rather than apply invalid-ID workaround")
              val detected = rest.query("detect-invalid-" + index, collection, pk, None)
              require(detected.size == 1 && detected.head.path("_rid").asText() == oldRid,
                "Invalid-ID discovery must identify the same item")
              val snapshot = detected.head
              require(snapshot.path("pk").asText() == pk && snapshot.path("id").asText() == id,
                "Discovery changed the fixture ID or partition")
              require(snapshot.path("_etag").isTextual && snapshot.path("_etag").asText().nonEmpty,
                "Repair requires an ETag")
              val fixed = replacement(snapshot)
              val newId = fixed.path("id").asText()
              row.put("encodedId", newId)
              require(rest.query("collision-check-" + index, collection, pk, Some(newId)).isEmpty,
                "Encoded ID already exists; stop without overwriting it")
              val path = ridPath(snapshot.path("_self").asText(), containerSelf)
              require(path.split("/").last == oldRid, "Document RID and self-link disagree")
              // RID-based signatures use the lower-case resource RID, NOT the full self-link.
              val replaced = rest.request("replace-by-rid-" + index, "PUT", "docs",
                oldRid.toLowerCase(Locale.ROOT), path, Some(fixed),
                rest.pkHeader(pk) + ("If-Match" -> snapshot.path("_etag").asText()))
              require(replaced.status == 200, "RID replacement failed")
              val repaired = rest.query("verify-repaired-" + index, collection, pk, Some(newId))
              require(repaired.size == 1 && repaired.head.path("_rid").asText() == oldRid,
                "Repair must preserve the original RID")
              require(userBody(repaired.head) == fixed, "Repair changed user content beyond the ID")
              require(rest.query("verify-old-absent-" + index, collection, pk, Some(id)).isEmpty,
                "Original invalid ID still exists")
              row.put("repairStatus", replaced.status).put("ridPreserved", true).put("payloadPreserved", true)
                .put("repairedRid", repaired.head.path("_rid").asText()).put("oldIdAbsent", true)
              val outcome = sparkDelete(spark, endpoint, key, db, "items", newId, pk)
              row.put("repairedSparkOutcome", outcome)
              var survivors = rest.query("after-repaired-delete-" + index, collection, pk, Some(newId))
              var attempt = 0
              while (survivors.nonEmpty && attempt < 4) {
                Thread.sleep(1000)
                attempt += 1
                survivors = rest.query("after-repaired-delete-retry-" + index, collection, pk, Some(newId))
              }
              // Spark doesn't expose the delete session token here. Presence after the bounded polls is inconclusive.
              require(outcome == "completed" && survivors.isEmpty,
                "Repaired delete not confirmed; do not infer deletion from Spark completion")
              row.put("existsAfterRepairedDelete", false).put("afterRepairedDeleteCount", survivors.size)
                .put("verdict", "RID repair and normal Spark delete confirmed")
            }
          }
          println("CASE " + row.toString)
      }
    } finally {
      println("RESULT MATRIX " + mapper.writerWithDefaultPrettyPrinter().writeValueAsString(matrix.asJava))
      if (created) {
        // Never delete a caller-supplied database; verify the unique fixture's identity again.
        val current = rest.request("cleanup-identity", "GET", "dbs", s"dbs/$db", s"dbs/$db")
        require(databaseRid.nonEmpty && current.json.path("_rid").asText() == databaseRid,
          "Cleanup identity mismatch; stop and investigate")
        require(rest.request("cleanup-disposable-database", "DELETE", "dbs", s"dbs/$db", s"dbs/$db").status == 204)
        println("Disposed only synthetic database " + db)
      }
    }
  }
  def main(args: Array[String]): Unit = {
    selfTest()
    if (args.contains("--live")) run(SparkSession.builder().appName("Cosmos-invalid-ID-workaround").getOrCreate())
  }
}

// COMMAND ----------
// MAGIC %md
// MAGIC ## Offline checks (no account access)
// MAGIC Run the next cell first. The live cell below is disabled by default.
// MAGIC This notebook deliberately does not implement a production migration. Pause other writers, back up data,
// MAGIC review ID references/collisions, TTL reset on replace, and any change-feed consumers before adapting it.
// MAGIC Only invalid-ID Spark failures with Cosmos HTTP 400/0 or 404/0 may proceed to discovery.
// MAGIC Other failures, timeouts, RID changes, payload differences, or failed verification stop the workflow.
// MAGIC Encoding changes the public ID; it is not transparent escaping. `Base64(UTF8(id)).replace('/', '!')`
// MAGIC follows the guide; applications must use the new ID. Query uses exact ID + /pk and never a cached Spark frame.
// MAGIC The demonstration keeps one fixture per partition to avoid normalized-name collisions.
// MAGIC It reports Spark outcomes separately from existence; it does not invent item/batch HTTP statuses from job success.

// COMMAND ----------
CosmosInvalidIdWorkaround.selfTest()

// COMMAND ----------
val RUN_LIVE_DEMO = false
if (RUN_LIVE_DEMO) CosmosInvalidIdWorkaround.run(spark)

// COMMAND ----------
// MAGIC %md
// MAGIC ## Expected live observations (not pre-recorded results)
// MAGIC Affected slash IDs may survive the original bulk delete. The RID-addressed replace should change only `id`,
// MAGIC preserve `_rid` and user data, and make the original literal ID disappear from fresh queries.
// MAGIC Normal Spark ItemDelete should then remove the encoded-ID document. The valid control should delete without repair.
// MAGIC If the service rejects seeding, the result is setup rejection, not a deletion reproduction.
// MAGIC Save/export the executed notebook output as evidence. Cleanup runs in `finally`; an interrupted kernel cannot
// MAGIC guarantee cleanup. The output prints the uniquely named fixture database for targeted manual recovery.
