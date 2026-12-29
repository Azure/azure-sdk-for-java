// Databricks notebook source
// MAGIC %md
// MAGIC # Repair invalid Cosmos DB IDs, then delete normally
// MAGIC This is a **synthetic, disposable-data demonstration**, not a production migration.
// MAGIC Based on https://learn.microsoft.com/azure/cosmos-db/troubleshoot-not-found#invalid-character-in-an-item-id
// MAGIC The documented repair is **RID-addressed replacement with a new ID**, not URL-encoding a delete request.
// MAGIC Requires Spark 4.0 / Scala 2.13, JDK 17, and
// MAGIC `com.azure.cosmos.spark:azure-cosmos-spark_4-0_2-13:4.47.0`.
// MAGIC Set the endpoint and Databricks secret-scope/key names below; never paste an account key into this notebook.
// MAGIC Use an approved network path; no TLS/access changes or existing-data mutations.
// MAGIC Configure cluster `spark.redaction.regex` to include `(?i)secret|password|token|key`
// MAGIC and disable HTTP wire logging. See the README for costs, cleanup, validation, and migration limitations.

// COMMAND ----------
// MAGIC %md
// MAGIC ## Configuration (no account access)
// MAGIC Set names, not credentials; only the final opt-in cell retrieves the secret.
// MAGIC Use **Run all** after edits. With the switch false, all cells are offline.

// COMMAND ----------
val RUN_LIVE_DEMO = false
val cosmosEndpoint = "" // Bare HTTPS endpoint for an account approved for disposable demonstrations.
val cosmosSecretScope = "" // Existing Databricks secret scope.
val cosmosSecretKeyName = "" // Name of the account-key secret, not the key itself.

// COMMAND ----------
// MAGIC %md
// MAGIC ## Helpers and offline checks
// MAGIC Encoding, bounded queries/deletes, reproduction-only error handling, and cached-client ownership.

// COMMAND ----------
import java.net.URI
import java.nio.charset.StandardCharsets.UTF_8
import java.time.Duration
import java.util.{Base64, UUID}
import java.util.concurrent.{Callable, Executors, TimeUnit, TimeoutException}
import azure_cosmos_spark.com.fasterxml.jackson.databind.{JsonNode, ObjectMapper}
import azure_cosmos_spark.com.fasterxml.jackson.databind.node.ObjectNode
import azure_cosmos_spark.com.fasterxml.jackson.core.JsonProcessingException
import azure_cosmos_spark.com.azure.cosmos.{ConsistencyLevel, CosmosAsyncClient, CosmosAsyncContainer, CosmosException}
import azure_cosmos_spark.com.azure.cosmos.models._
import com.azure.cosmos.spark.udf.CosmosAsyncClientCache
import org.apache.spark.SparkException
import org.apache.spark.sql.{Row, SparkSession}
import org.apache.spark.sql.types.{StringType, StructField, StructType}
import scala.jdk.CollectionConverters._
import scala.collection.mutable.ArrayBuffer
import scala.util.control.NonFatal

object CosmosInvalidIdWorkaround {
  val mapper = new ObjectMapper()
  val requestTimeout = Duration.ofSeconds(45)
  private val systemFields = Set("_rid", "_self", "_etag", "_ts", "_attachments")
  private val invalidIdPredicate =
    """CONTAINS(c.id, "/") OR CONTAINS(c.id, "#") OR CONTAINS(c.id, "?") OR CONTAINS(c.id, "\\")"""
  final class DemoFailure(message: String) extends RuntimeException(message)
  def check(condition: Boolean, message: String): Unit =
    if (!condition) throw new DemoFailure(message)
  final case class Fixture(id: String, pk: String, index: Int) {
    check(id.nonEmpty && pk.nonEmpty && index >= 0, "Invalid synthetic fixture")
  }
  def text(document: JsonNode, field: String): String = {
    val value = document.path(field)
    check(value.isTextual && value.asText().nonEmpty, "Missing or invalid " + field)
    value.asText()
  }
  def invalid(id: String): Boolean = id.exists("/#?\\".contains(_))
  def encodedId(id: String): String = {
    val result = Base64.getUrlEncoder.encodeToString(id.getBytes(UTF_8))
    // Conservative demo bound; deliberately refuse oversized repairs instead of truncating identities.
    check(result.nonEmpty && result.getBytes(UTF_8).length <= 255,
      "Encoded ID exceeds this demonstration's conservative 255-byte limit")
    check(!invalid(result), "Encoding produced an invalid ID")
    result
  }
  def userBody(document: JsonNode): ObjectNode = {
    val copy = document.deepCopy[ObjectNode]()
    systemFields.foreach(copy.remove)
    copy
  }
  def replacement(document: JsonNode): ObjectNode = {
    check(document.isObject && document.path("id").isTextual && document.path("pk").isTextual,
      "This demonstration requires an object with string id and pk")
    check(invalid(document.path("id").asText()), "Only invalid IDs may be repaired")
    userBody(document).put("id", encodedId(document.path("id").asText()))
  }
  def documentRid(document: JsonNode, databaseRid: String, containerRid: String): String = {
    val rid = text(document, "_rid")
    check(Seq(databaseRid, containerRid, rid).forall(_.matches("[A-Za-z0-9+=-]+")),
      "Missing or invalid resource RID")
    check(text(document, "_self") == s"dbs/$databaseRid/colls/$containerRid/docs/$rid/",
      "Document RID link does not belong to this disposable container")
    rid
  }
  def record(label: String, status: Int, activity: String, substatus: String = "not supplied"): Unit =
    println(mapper.createObjectNode().put("label", label).put("http", status)
      .put("activityId", activity).put("substatus", substatus).toString)
  @scala.annotation.tailrec
  def failureCause(error: Throwable): Throwable = {
    val cause = error match {
      case wrapped: java.util.concurrent.ExecutionException if wrapped.getCause != null => wrapped.getCause
      case _ => azure_cosmos_spark.reactor.core.Exceptions.unwrap(error)
    }
    if (cause eq error) error else failureCause(cause)
  }
  def safeFailure(stage: String, error: Throwable): DemoFailure = failureCause(error) match {
    case authored: DemoFailure => authored
    case NonFatal(external) =>
      val status = external match {
        case cosmos: CosmosException =>
          val activity = Option(cosmos.getActivityId).filter(_.matches("[a-fA-F0-9-]{36}")).getOrElse("not supplied")
          s"; HTTP ${cosmos.getStatusCode}/${cosmos.getSubStatusCode}; activityId=$activity"
        case _ => ""
      }
      new DemoFailure(s"$stage failed (${external.getClass.getSimpleName})$status; raw diagnostics withheld")
    case excluded =>
      if (excluded.isInstanceOf[InterruptedException]) Thread.currentThread().interrupt()
      throw excluded
  }
  // Fatal/control/interruption failures remain unchanged and take precedence over ordinary failures.
  def retainFailure(primary: Throwable, stage: String, error: Throwable): Throwable = {
    val cause = failureCause(error)
    val next = cause match {
      case NonFatal(value) => safeFailure(stage, value)
      case _ => cause
    }
    if (cause.isInstanceOf[InterruptedException]) Thread.currentThread().interrupt()
    if (primary == null || (primary eq next)) next
    else if (NonFatal(cause)) { primary.addSuppressed(next); primary }
    else { next.addSuppressed(primary); next }
  }
  def expectedDeleteRejection(error: Throwable): Option[(Int, Int)] = {
    val causes = Iterator.iterate(error)(_.getCause).take(32).takeWhile(_ != null).toVector
    val status = causes.collectFirst {
      case cosmos: CosmosException => (cosmos.getStatusCode, cosmos.getSubStatusCode)
    }.orElse {
      // Spark can drop a non-serializable executor exception's cause, retaining only its description.
      // Reproduction-only: this pinned bulk DELETE parser is not part of the RID repair algorithm.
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
  final class Items(container: CosmosAsyncContainer) {
    private var session: Option[String] = None
    def observe(label: String, response: CosmosItemResponse[ObjectNode]): Unit = {
      record(label, response.getStatusCode, response.getActivityId)
      session = Option(response.getSessionToken).filter(_.nonEmpty).orElse(session)
    }
    def query(label: String, pk: String, id: Option[String]): Vector[ObjectNode] = {
      val sql = id.map(_ => "SELECT * FROM c WHERE c.pk = @pk AND c.id = @id")
        .getOrElse("SELECT * FROM c WHERE c.pk = @pk AND (" + invalidIdPredicate + ")")
      val parameters = Seq(new SqlParameter("@pk", pk)) ++ id.map(v => new SqlParameter("@id", v))
      val options = new CosmosQueryRequestOptions().setPartitionKey(new PartitionKey(pk))
        .setConsistencyLevel(ConsistencyLevel.SESSION).setMaxDegreeOfParallelism(1).setMaxBufferedItemCount(100)
      session.foreach(options.setSessionToken)
      val pages = container.queryItems(new SqlQuerySpec(sql, parameters.asJava), options, classOf[ObjectNode])
        .byPage(100).take(51).collectList().block(requestTimeout).asScala.toVector
      check(pages.size <= 50 && pages.lastOption.forall(p => Option(p.getContinuationToken).forall(_.isEmpty)),
        "Query exceeded the page safety bound; results are incomplete")
      pages.zipWithIndex.foreach { case (page, index) =>
        record(label + "-page-" + index, 200, page.getActivityId)
        session = Option(page.getSessionToken).filter(_.nonEmpty).orElse(session)
      }
      pages.flatMap(_.getResults.asScala)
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
        throw new DemoFailure("Spark timeout: repair aborted; a cancelled write may still be in flight")
      case error: java.util.concurrent.ExecutionException =>
        failureCause(error) match {
          case NonFatal(_) => ()
          case excluded => throw retainFailure(null, "Spark-delete", excluded)
        }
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
            throw new DemoFailure("Spark delete failed unexpectedly; repair aborted. Review redacted platform diagnostics.")
        }
    } finally { executor.shutdownNow() }
  }
  def selfTest(): Unit = {
    val underscoreId = 0xffff.toChar.toString
    Seq("/id", "id/", "a#b", "a?b", "a\\b", underscoreId, "\u083e").foreach { id =>
      val encoded = encodedId(id)
      assert(!invalid(encoded))
      assert(new String(Base64.getUrlDecoder.decode(encoded), UTF_8) == id)
    }
    assert(encodedId(underscoreId).contains("_") && encodedId("\u083e").contains("-"),
      "URL-safe Base64 alphabet was not exercised")
    val original = mapper.readTree("""{"id":"/a","pk":"p","nested":{"n":1},"_rid":"rid","_etag":"e"}""")
    val changed = replacement(original)
    assert(text(original, "id") == "/a")
    assert(changed == mapper.readTree("""{"id":"L2E=","pk":"p","nested":{"n":1}}"""))
    try { encodedId("x" * 256); throw new AssertionError("Long ID accepted") }
    catch { case _: DemoFailure => () }
    println("OFFLINE CHECKS PASSED: URL-safe encoding, payload preservation and size guard")
  }
  def validateConfiguration(endpoint: String, secretScope: String, secretKeyName: String): Unit = {
    check(secretScope.trim.nonEmpty && secretKeyName.trim.nonEmpty,
      "Set existing Databricks secret-scope and secret-key names before opting in")
    val base = URI.create(endpoint)
    check(base.getScheme == "https" && Option(base.getHost).exists(_.nonEmpty) &&
      base.getRawQuery == null && base.getRawFragment == null && base.getUserInfo == null &&
      Option(base.getPath).forall(p => p.isEmpty || p == "/"), "Use a bare HTTPS Cosmos endpoint")
  }
  final class Demo(val spark: SparkSession, val endpoint: String, key: String) {
    check(spark.version.startsWith("4.0.") && util.Properties.versionNumberString.startsWith("2.13."),
      "Requires Spark 4.0.x / Scala 2.13")
    val redaction = spark.sparkContext.getConf.get("spark.redaction.regex", "")
    check(redaction.r.findFirstIn("spark.cosmos.accountKey").nonEmpty &&
      redaction.r.findFirstIn("COSMOS_KEY").nonEmpty,
      "Configure cluster spark.redaction.regex to include (?i)secret|password|token|key, then restart")
    spark.conf.set("spark.sql.redaction.options.regex", "(?i)url|secret|password|token|key")
    val pomPath = "META-INF/maven/com.azure.cosmos.spark/azure-cosmos-spark_4-0_2-13/pom.properties"
    val pom = Option(Thread.currentThread().getContextClassLoader.getResourceAsStream(pomPath))
      .getOrElse(throw new DemoFailure("Install the pinned Cosmos Spark 4.47.0 connector"))
    val properties = new java.util.Properties()
    try { properties.load(pom) } finally { pom.close() }
    check(properties.getProperty("version") == "4.47.0", "This notebook requires connector 4.47.0")
    check(key.nonEmpty, "The configured account-key secret is empty")
    val runId = UUID.randomUUID().toString.replace("-", "")
    val db = "invalid-id-demo-" + runId
    private val configuration = Map("spark.cosmos.accountEndpoint" -> endpoint, "spark.cosmos.accountKey" -> key,
      "spark.cosmos.database" -> db, "spark.cosmos.container" -> "items", "spark.cosmos.useGatewayMode" -> "true")
    private val cached = CosmosAsyncClientCache.getCosmosClientFromCache(configuration)
    val client = try {
      cached.getClient match {
        case value: CosmosAsyncClient => value
        case _ => throw new DemoFailure("Pinned connector did not expose its shaded CosmosAsyncClient")
      }
    } catch {
      case error: Throwable =>
        var failure = retainFailure(null, "client-setup", error)
        try { cached.close() } catch {
          case closeError: Throwable => failure = retainFailure(failure, "release-client", closeError)
        }
        throw failure
    }
    var created = false
    var databaseRid = ""
    var containerRid = ""
    lazy val nameContainer = client.getDatabase(db).getContainer("items")
    lazy val ridContainer = client.getDatabase(databaseRid).getContainer(containerRid)
    lazy val items = new Items(nameContainer)
    def delete(id: String, pk: String): String = sparkDelete(spark, endpoint, key, db, "items", id, pk)
    def releaseClient(): Unit = cached.close()
  }
  def main(args: Array[String]): Unit = selfTest()
}

// COMMAND ----------
// MAGIC %md
// MAGIC ## Offline checks (no account access)
// MAGIC Check encoding and payload preservation before opting in.

// COMMAND ----------
CosmosInvalidIdWorkaround.selfTest()

// COMMAND ----------
// MAGIC %md
// MAGIC ## 1. Setup: probe first, then create disposable resources
// MAGIC Stage cells define functions; only the final runner executes them, under one `try/finally`.

// COMMAND ----------
import CosmosInvalidIdWorkaround._

def setup(demo: Demo): Unit = {
  val probe = demo.client.readAllDatabases().byPage(1).blockFirst(requestTimeout)
  check(probe != null, "Read-only database probe returned no response")
  record("signed-read-only-probe", 200, probe.getActivityId)
  println(s"Spark=${demo.spark.version} Scala=${util.Properties.versionNumberString} Java=${System.getProperty("java.version")}; Connector=4.47.0; Gateway=true")
  println("DISPOSABLE DATABASE (retain for recovery if interrupted): " + demo.db)
  val database = demo.client.createDatabase(demo.db).block(requestTimeout)
  check(database.getStatusCode == 201, "Database not newly created")
  demo.created = true
  demo.databaseRid = database.getProperties.getResourceId
  record("create-disposable-database", database.getStatusCode, database.getActivityId)
  val container = demo.client.getDatabase(demo.db).createContainer(
    new CosmosContainerProperties("items", "/pk"), ThroughputProperties.createManualThroughput(400))
    .block(requestTimeout)
  check(container.getStatusCode == 201, "Container not newly created")
  demo.containerRid = container.getProperties.getResourceId
  record("create-disposable-container", container.getStatusCode, container.getActivityId)
}

// COMMAND ----------
// MAGIC %md
// MAGIC ## 2. Seed and query one synthetic fixture
// MAGIC Separate partitions; rejected creates are not reproductions. Carry the queried RID, not result JSON.

// COMMAND ----------
def seedAndQuery(demo: Demo, fixtureId: Fixture, row: ObjectNode): Option[String] = {
  import fixtureId._
  val fixture = mapper.createObjectNode().put("id", id).put("pk", pk).put("synthetic", true)
  fixture.putObject("payload").put("message", "preserve this content").put("number", index)
  val seeded = try {
    val seed = demo.nameContainer.createItem(fixture, new PartitionKey(pk), new CosmosItemRequestOptions())
      .block(requestTimeout)
    check(seed.getStatusCode == 201, "Fixture was not newly created")
    demo.items.observe("seed-" + index, seed)
    row.put("seedStatus", seed.getStatusCode)
    true
  } catch {
    case rejection: CosmosException if rejection.getStatusCode == 400 =>
      record("seed-" + index, rejection.getStatusCode, rejection.getActivityId,
        rejection.getSubStatusCode.toString)
      row.put("seedStatus", 400).put("verdict", "seed rejected; not a delete result")
      false
  }
  if (!seeded) None
  else {
    val before = demo.items.query("before-" + index, pk, Some(id))
    check(before.size == 1, "Fixture must exist before original delete")
    val rid = documentRid(before.head, demo.databaseRid, demo.containerRid)
    check(text(before.head, "id") == id && text(before.head, "pk") == pk, "Seed identity changed")
    row.put("beforeRid", rid)
    Some(rid)
  }
}

// COMMAND ----------
// MAGIC %md
// MAGIC ## 3. Attempt the original Spark delete, then query again
// MAGIC Spark completion is not proof of deletion. Only the same surviving RID of an invalid ID can proceed.

// COMMAND ----------
def originalDelete(demo: Demo, fixture: Fixture, oldRid: String, row: ObjectNode): Boolean = {
  import fixture._
  row.put("originalSparkOutcome", demo.delete(id, pk))
  val after = demo.items.query("after-original-" + index, pk, Some(id))
  row.put("existsAfterOriginal", after.nonEmpty).put("afterOriginalCount", after.size)
  after.headOption.foreach(item => row.put("afterOriginalRid", text(item, "_rid")))
  if (after.isEmpty) row.put("verdict", "original delete removed item; no repair needed")
  else {
    check(after.size == 1 && documentRid(after.head, demo.databaseRid, demo.containerRid) == oldRid,
      "Fixture identity changed")
    check(invalid(id), "Valid control survived; stop rather than apply invalid-ID workaround")
  }
  after.nonEmpty
}

// COMMAND ----------
// MAGIC %md
// MAGIC ## 4. Discover and repair the existing item by RID
// MAGIC Use URL-safe Base64, unchanged `/pk`, and the queried ETag. Never upsert or create-copy/delete.
// MAGIC Fresh queries must prove RID/payload preservation and absence of the old ID.

// COMMAND ----------
def repairByRid(demo: Demo, fixture: Fixture, oldRid: String, row: ObjectNode): String = {
  import fixture._
  val detected = demo.items.query("detect-invalid-" + index, pk, None)
  check(detected.size == 1 && documentRid(detected.head, demo.databaseRid, demo.containerRid) == oldRid,
    "Invalid-ID discovery must identify the same item")
  val snapshot = detected.head
  check(text(snapshot, "pk") == pk && text(snapshot, "id") == id,
    "Discovery changed the fixture ID or partition")
  val fixed = replacement(snapshot)
  val newId = text(fixed, "id")
  row.put("encodedId", newId)
  check(demo.items.query("collision-check-" + index, pk, Some(newId)).isEmpty,
    "Encoded ID already exists; stop without overwriting it")
  val replaced = demo.ridContainer.replaceItem(fixed, oldRid, new PartitionKey(pk),
    new CosmosItemRequestOptions().setIfMatchETag(text(snapshot, "_etag"))).block(requestTimeout)
  check(replaced.getStatusCode == 200, "RID replacement failed")
  demo.items.observe("replace-by-rid-" + index, replaced)
  val repaired = demo.items.query("verify-repaired-" + index, pk, Some(newId))
  check(repaired.size == 1 && documentRid(repaired.head, demo.databaseRid, demo.containerRid) == oldRid,
    "Repair must preserve the original RID")
  check(userBody(repaired.head) == fixed, "Repair changed user content beyond the ID")
  check(demo.items.query("verify-old-absent-" + index, pk, Some(id)).isEmpty,
    "Original invalid ID still exists")
  row.put("repairStatus", replaced.getStatusCode).put("ridPreserved", true).put("payloadPreserved", true)
    .put("repairedRid", oldRid).put("oldIdAbsent", true)
  newId
}

// COMMAND ----------
// MAGIC %md
// MAGIC ## 5. Delete the repaired ID with ordinary Spark ItemDelete
// MAGIC Confirm absence with fresh queries, not a cached Spark frame; bounded polling may be inconclusive.

// COMMAND ----------
def repairedDelete(demo: Demo, fixture: Fixture, newId: String, row: ObjectNode): Unit = {
  import fixture._
  val outcome = demo.delete(newId, pk)
  row.put("repairedSparkOutcome", outcome)
  var survivors = demo.items.query("after-repaired-delete-" + index, pk, Some(newId))
  var attempt = 0
  while (survivors.nonEmpty && attempt < 4) {
    Thread.sleep(1000)
    attempt += 1
    survivors = demo.items.query("after-repaired-delete-retry-" + index, pk, Some(newId))
  }
  check(outcome == "completed" && survivors.isEmpty,
    "Repaired delete not confirmed; do not infer deletion from Spark completion")
  row.put("existsAfterRepairedDelete", false).put("afterRepairedDeleteCount", survivors.size)
    .put("verdict", "RID repair and normal Spark delete confirmed")
}

// COMMAND ----------
// MAGIC %md
// MAGIC ## 6. Cleanup only this run's database
// MAGIC Attempted after failed stages; cache release is independent. Primary errors retain sanitized secondary failures.
// MAGIC Kernel termination or loss of a create response can still leave resources; retain the printed database name.

// COMMAND ----------
def cleanup(demo: Demo): Unit = {
  if (demo.created) {
    val database = demo.client.getDatabase(demo.db)
    val current = database.read().block(requestTimeout)
    record("cleanup-identity", current.getStatusCode, current.getActivityId)
    check(demo.databaseRid.nonEmpty && current.getProperties.getResourceId == demo.databaseRid,
      "Cleanup identity mismatch; stop and investigate")
    val deleted = database.delete(
      new CosmosDatabaseRequestOptions().setIfMatchETag(current.getProperties.getETag)).block(requestTimeout)
    check(deleted.getStatusCode == 204, "Disposable database deletion failed")
    record("cleanup-disposable-database", deleted.getStatusCode, deleted.getActivityId)
    println("Disposed only synthetic database " + demo.db)
  }
}

// COMMAND ----------
// MAGIC %md
// MAGIC ## Run the stages together (live execution is opt-in)
// MAGIC **Restart and Run all after edits**; do not invoke stages manually or retain a `Demo` across cells.
// MAGIC Each run creates new resources, not a resume. A terminated kernel cannot guarantee cleanup.

// COMMAND ----------
def runDemo(spark: SparkSession, endpoint: String, key: String): Unit = {
  val demo = try { new Demo(spark, endpoint, key) }
    catch { case NonFatal(error) => throw safeFailure("client-setup", error) }
  val matrix = ArrayBuffer.empty[ObjectNode]
  var stage = "setup"
  var failure: Throwable = null
  try {
    setup(demo)
    Seq("uri-reference", "/uri-reference", "uri/reference", "uri-reference/").zipWithIndex.foreach {
      case (id, index) =>
        val fixture = Fixture(id, demo.runId + "-" + index, index)
        val row = mapper.createObjectNode().put("originalId", fixture.id).put("pk", fixture.pk)
        matrix += row
        stage = "seed-and-query"
        seedAndQuery(demo, fixture, row).foreach { oldRid =>
          stage = "original-delete"
          if (originalDelete(demo, fixture, oldRid, row)) {
            stage = "RID-repair"
            val newId = repairByRid(demo, fixture, oldRid, row)
            stage = "repaired-delete"
            repairedDelete(demo, fixture, newId, row)
          }
        }
        stage = "case-report"
        println("CASE " + row.toString)
    }
  } catch {
    case error: Throwable =>
      failure = retainFailure(null, stage, error)
      throw failure
  } finally {
    try { println("RESULT MATRIX " + mapper.writerWithDefaultPrettyPrinter().writeValueAsString(matrix.asJava)) }
    catch { case error: Throwable => failure = retainFailure(failure, "result-report", error) }
    // Let bounded finalization run after interruption, then restore cancellation for the caller.
    var interrupted = Thread.interrupted()
    try {
      try { cleanup(demo) }
      catch { case error: Throwable => failure = retainFailure(failure, "cleanup", error) }
      interrupted = Thread.interrupted() || interrupted
      try { demo.releaseClient() }
      catch { case error: Throwable => failure = retainFailure(failure, "release-client", error) }
    } finally { if (interrupted) Thread.currentThread().interrupt() }
    if (failure != null) throw failure
  }
}

// COMMAND ----------
if (RUN_LIVE_DEMO) {
  validateConfiguration(cosmosEndpoint, cosmosSecretScope, cosmosSecretKeyName)
  runDemo(spark, cosmosEndpoint, dbutils.secrets.get(scope = cosmosSecretScope, key = cosmosSecretKeyName))
}

// COMMAND ----------
// MAGIC %md
// MAGIC ## Expected live observations (not pre-recorded results)
// MAGIC Invalid-ID survivors should retain RID/payload through repair, then disappear after normal Spark deletion.
// MAGIC The valid control should delete without repair. Save only redacted evidence; see the README's observed matrix.
