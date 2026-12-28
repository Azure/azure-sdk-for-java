// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.spark

import com.azure.cosmos.{CosmosAsyncClient, CosmosAsyncContainer, CosmosAsyncDatabase, CosmosClientBuilder, CosmosException}
import com.azure.cosmos.models.CosmosContainerResponse
import com.fasterxml.jackson.databind.ObjectMapper
import org.apache.spark.sql.connector.catalog.{Identifier, Table}
import org.apache.spark.sql.connector.expressions.Transform
import org.apache.spark.sql.types.{StringType, StructField, StructType}
import org.apache.spark.sql.util.CaseInsensitiveStringMap
import org.mockito.Mockito.{atLeastOnce, mock, verify, when}
import reactor.core.publisher.Mono

import java.net.HttpURLConnection
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path}
import java.util.Locale
import scala.collection.JavaConverters.{asScalaIteratorConverter, mapAsJavaMapConverter, mapAsScalaMapConverter}

class CosmosViewMetadataPersistenceSpec extends UnitSpec with Spark {
  private val objectMapper = new ObjectMapper()
  private val catalogName = "metadataTestCatalog"
  private val databaseName = "test-database"
  private val containerName = "test-container"
  private val viewName = "test-view"
  private val enabled = "true"
  private val masterKeyAuthType = "MasterKey"
  private val servicePrincipalAuthType = "ServicePrincipal"
  private val schema = StructType(Seq(StructField("id", StringType, nullable = true)))
  private val catalogAccountKey = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="
  private val catalogClientSecret = "SYNTHETIC_CATALOG_CLIENT_SECRET"
  private val catalogClientCertificate = "U1lOVEhFVElDX0NBVEFMT0dfQ0VSVElGSUNBVEU="
  private val primaryEndpoint = "https://synthetic-primary.documents.azure.com:443/"
  private val primaryAccountOptions = Map(
    CosmosConfigNames.AccountEndpoint -> primaryEndpoint,
    CosmosConfigNames.AccountKey -> "SYNTHETIC_PRIMARY_ACCOUNT_KEY")
  private val safeOptions = Map(
    CosmosConfigNames.Database -> databaseName,
    CosmosConfigNames.Container -> containerName,
    CosmosConfigNames.AuthType -> servicePrincipalAuthType,
    CosmosConfigNames.TenantId -> "11111111-1111-1111-1111-111111111111",
    CosmosConfigNames.ClientId -> "22222222-2222-2222-2222-222222222222",
    CosmosConfigNames.ReadInferSchemaEnabled -> "false",
    CosmosConfigNames.ReadCustomQuery -> "SELECT * FROM c WHERE c.kind = 'test'",
    CosmosConfigNames.ReadMaxItemCount -> "10",
    CosmosConfigNames.ThroughputControlAccountEndpoint -> "https://synthetic-throughput.documents.azure.com:443/")
  private val sensitiveOptions = Map(
    CosmosConfigNames.AccountKey -> primaryAccountOptions(CosmosConfigNames.AccountKey),
    CosmosConfigNames.ClientSecret -> "SYNTHETIC_SERVICE_PRINCIPAL_SECRET",
    CosmosConfigNames.ClientCertPemBase64 -> "SYNTHETIC_CERTIFICATE_PRIVATE_KEY",
    CosmosConfigNames.ThroughputControlAccountKey -> "SYNTHETIC_THROUGHPUT_ACCOUNT_KEY",
    CosmosConfigNames.DiagnosticsAzureMonitorConnectionString -> "InstrumentationKey=SYNTHETIC_DIAGNOSTICS_KEY",
    CosmosConfigNames.MetricsAzureMonitorConnectionString -> "InstrumentationKey=SYNTHETIC_METRICS_KEY")
  private val credentialHeaderOptions = Map(
    CosmosConfigNames.AdditionalHeaders -> """{"Authorization":"Bearer SYNTHETIC_HEADER_TOKEN"}""")
  private val unrecognizedOptions = Map("application.accessToken" -> "SYNTHETIC_UNRECOGNIZED_TOKEN")
  private var repository: Option[Path] = None

  override def beforeEach(): Unit = {
    super.beforeEach()
    repository = Some(Files.createTempDirectory("cosmos-view-metadata-"))
  }

  override def afterEach(): Unit = {
    try {
      repository.foreach { root =>
        val paths = Files.walk(root)
        try {
          paths.iterator().asScala.toVector.sortBy(_.getNameCount).reverse.foreach(Files.delete)
        } finally {
          paths.close()
        }
      }
    } finally {
      repository = None
      super.afterEach()
    }
  }

  "Catalog view metadata" should "persist safe view options without credential values" in {
    val options = safeOptions ++ sensitiveOptions ++ primaryAccountOptions ++ unrecognizedOptions
    createView(options)

    val json = readPersistedEnvelope()
    val views = ViewDefinitionEnvelopeSerializer.fromJson(json)
    views.length shouldEqual 1
    assertViewMetadata(views.head, viewName, Some(schema), safeOptions)
    assertExcluded(json, views.head, sensitiveOptions ++ primaryAccountOptions ++ unrecognizedOptions)
    views.head.options.keySet shouldEqual safeOptions.keySet
  }

  it should "exclude mixed-case credentials and catalog-prefixed or unknown options" in {
    val mixedCaseSafeOptions = uppercaseKeys(safeOptions)
    val mixedCaseSensitiveOptions = uppercaseKeys(sensitiveOptions ++ primaryAccountOptions)
    val prefixedOptions = sensitiveOptions.map { case (key, _) =>
      s"spark.sql.catalog.$catalogName.$key" -> s"SYNTHETIC_PREFIXED_${key.toUpperCase(Locale.ROOT)}"
    }
    val excludedOptions = mixedCaseSensitiveOptions ++ prefixedOptions ++ unrecognizedOptions
    createView(mixedCaseSafeOptions ++ excludedOptions)

    val json = readPersistedEnvelope()
    val views = ViewDefinitionEnvelopeSerializer.fromJson(json)
    views.length shouldEqual 1
    assertViewMetadata(views.head, viewName, Some(schema), mixedCaseSafeOptions)
    assertExcluded(json, views.head, excludedOptions)
    views.head.options.keySet shouldEqual mixedCaseSafeOptions.keySet
  }

  "View snapshot serialization" should "filter existing options without changing the loaded definitions" in {
    val unknownCosmosOptions = Map("spark.cosmos.futureCredential" -> "SYNTHETIC_UNKNOWN_COSMOS_SECRET")
    val excludedOptions = sensitiveOptions ++ credentialHeaderOptions ++ unrecognizedOptions ++ unknownCosmosOptions
    val expectedSafeOptions = safeOptions ++ Map(CosmosConfigNames.AccountEndpoint -> primaryEndpoint)
    val originalOptions = expectedSafeOptions ++ excludedOptions
    val existingViews = ViewDefinitionEnvelopeSerializer.fromJson(legacyEnvelope(originalOptions))
    existingViews.head.options shouldEqual originalOptions

    val emptyViewName = "credential-only-view"
    val snapshot = existingViews ++ Array(ViewDefinition(databaseName, emptyViewName, None, excludedOptions))
    val json = ViewDefinitionEnvelopeSerializer.toJson(snapshot)
    val views = ViewDefinitionEnvelopeSerializer.fromJson(json)

    views.length shouldEqual snapshot.length
    assertViewMetadata(views.head, viewName, Some(schema), expectedSafeOptions)
    assertViewMetadata(views.last, emptyViewName, None, Map.empty[String, String])
    forEvery(views) { view =>
      assertExcluded(json, view, excludedOptions)
    }
    views.head.options shouldEqual expectedSafeOptions
    views.last.options shouldBe empty
    existingViews.head.options shouldEqual originalOptions
  }

  for ((credentialName, authType, credentials) <- Seq(
    ("account key", masterKeyAuthType, Map(CosmosConfigNames.AccountKey -> catalogAccountKey)),
    ("client secret", servicePrincipalAuthType, Map(CosmosConfigNames.ClientSecret -> catalogClientSecret)),
    ("client certificate", servicePrincipalAuthType, Map(CosmosConfigNames.ClientCertPemBase64 -> catalogClientCertificate)))) {

    "Catalog view credentials" should s"use the external $credentialName consistently during creation and reload" in {
      withMockCatalogLookup {
        val configuration = catalogOptions ++ credentials ++ Map(
          CosmosConfigNames.ClientBuilderInterceptors -> classOf[TestCosmosClientBuilderInterceptor].getName)
        val options = safeOptions ++ sensitiveOptions ++ primaryAccountOptions +
          (CosmosConfigNames.AuthType -> authType)
        val created = createView(options, createCatalog(configuration))
        val reloaded = createCatalog(configuration).loadTable(Identifier.of(Array(databaseName), viewName))

        assertExternalCredentials(created, credentials)
        assertExternalCredentials(reloaded, credentials)
        inside(created) { case createdView: ItemsReadOnlyTable =>
          inside(reloaded) { case reloadedView: ItemsReadOnlyTable =>
            reloadedView.userConfig.asScala.toMap shouldEqual createdView.userConfig.asScala.toMap
            reloadedView.userProvidedSchema shouldEqual Some(schema)
          }
        }
        val json = readPersistedEnvelope()
        val persisted = ViewDefinitionEnvelopeSerializer.fromJson(json).head
        assertExcluded(json, persisted, sensitiveOptions ++ primaryAccountOptions)
      }
    }
  }

  for ((credentialName, authType, configuration) <- Seq(
    ("account key", masterKeyAuthType, () => catalogOptions - CosmosConfigNames.AccountKey),
    ("service-principal credentials", servicePrincipalAuthType, () => catalogOptions))) {

    it should s"reject view-only $credentialName before writing metadata" in {
      val options = safeOptions ++ sensitiveOptions ++ primaryAccountOptions +
        (CosmosConfigNames.AuthType -> authType)
      val error = intercept[AssertionError] {
        createView(options, createCatalog(configuration()))
      }
      error.getMessage should include (
        if (authType == masterKeyAuthType) CosmosConfigNames.AccountKey else CosmosConfigNames.ClientSecret)
      metadataFiles() shouldBe empty
    }
  }

  it should "retain externally configured credentials when legacy snapshots are rewritten" in {
    withMockCatalogLookup {
      val legacyJson = legacyEnvelope(safeOptions ++ sensitiveOptions)
      Files.write(
        repository.value.resolve("1"),
        objectMapper.writeValueAsString(legacyJson).getBytes(StandardCharsets.UTF_8))
      val configuration = catalogOptions ++ Map(
        CosmosConfigNames.ClientSecret -> catalogClientSecret,
        CosmosConfigNames.ClientBuilderInterceptors -> classOf[TestCosmosClientBuilderInterceptor].getName)
      val catalog = createCatalog(configuration)
      val newViewName = "new-view"
      createView(safeOptions + (CosmosConfigNames.AuthType -> masterKeyAuthType), catalog, newViewName)

      val expectedCredentials = Map(CosmosConfigNames.ClientSecret -> catalogClientSecret)
      val identifier = Identifier.of(Array(databaseName), viewName)
      assertExternalCredentials(createCatalog(configuration).loadTable(identifier), expectedCredentials)
      catalog.dropTable(Identifier.of(Array(databaseName), newViewName)) shouldBe true
      assertExternalCredentials(createCatalog(configuration).loadTable(identifier), expectedCredentials)

      val json = readPersistedEnvelope()
      val views = ViewDefinitionEnvelopeSerializer.fromJson(json)
      views.length shouldEqual 1
      assertViewMetadata(views.head, viewName, Some(schema), safeOptions)
      assertExcluded(json, views.head, sensitiveOptions)
    }
  }

  it should "reject unknown Cosmos settings before filtering or writing metadata" in {
    val unknownName = "spark.cosmos.unknownSetting"
    val error = intercept[IllegalArgumentException] {
      createView(safeOptions + (unknownName -> "unexpected-setting"))
    }
    error.getMessage should include (unknownName)
    metadataFiles() shouldBe empty
  }

  private def catalogOptions: Map[String, String] = {
    Map(
      CosmosConfigNames.AccountEndpoint -> "https://synthetic-catalog.documents.azure.com:443/",
      CosmosConfigNames.AccountKey -> catalogAccountKey,
      CosmosConfigNames.ViewsRepositoryPath ->
        LocalJavaFileSystem.NAME.resolve(repository.value.toUri.getRawPath).toString)
  }

  private def createCatalog(options: Map[String, String]): CosmosCatalogBase = {
    val catalog = new CosmosCatalogBase()
    catalog.initialize(catalogName, new CaseInsensitiveStringMap(options.asJava))
    catalog
  }

  private def createView(options: Map[String, String],
                         catalog: CosmosCatalogBase = createCatalog(
                           catalogOptions + (CosmosConfigNames.ClientSecret -> catalogClientSecret)),
                         name: String = viewName): Table = {
    catalog.createTable(
      Identifier.of(Array(databaseName), name),
      schema,
      Array.empty[Transform],
      (options + ("isCosmosView" -> enabled)).asJava)
  }

  private def metadataFiles(): Vector[Path] = {
    val paths = Files.list(repository.value)
    try {
      paths.iterator().asScala.filter(_.getFileName.toString.matches("[0-9]+")).toVector
    } finally {
      paths.close()
    }
  }

  private def readPersistedEnvelope(): String = {
    val files = metadataFiles()
    files should not be empty
    val latest = files.maxBy(_.getFileName.toString.toLong)
    val storedJson = new String(Files.readAllBytes(latest), StandardCharsets.UTF_8)
    // HDFSMetadataLog[String] stores the view envelope inside an outer JSON string.
    val envelope = objectMapper.readTree(storedJson)
    envelope.isTextual shouldBe true
    envelope.asText()
  }

  private def withMockCatalogLookup(action: => Unit): Unit = {
    val client = mock(classOf[CosmosAsyncClient])
    val database = mock(classOf[CosmosAsyncDatabase])
    val container = mock(classOf[CosmosAsyncContainer])
    val builder = mock(classOf[CosmosClientBuilder])
    val notFound = mock(classOf[CosmosException])
    when(notFound.getStatusCode).thenReturn(HttpURLConnection.HTTP_NOT_FOUND)
    when(client.getDatabase(databaseName)).thenReturn(database)
    when(database.getContainer(viewName)).thenReturn(container)
    when(container.read()).thenReturn(Mono.error[CosmosContainerResponse](notFound))
    when(builder.buildAsyncClient()).thenReturn(client)

    TestCosmosClientBuilderInterceptor.setCallback(_ => builder)
    try {
      action
      verify(container, atLeastOnce()).read()
    } finally {
      try {
        CosmosClientCache.clearCache()
      } finally {
        TestCosmosClientBuilderInterceptor.resetCallback()
      }
    }
  }

  private def assertExternalCredentials(table: Table, expected: Map[String, String]): Unit = {
    inside(table) { case view: ItemsReadOnlyTable =>
      val options = view.userConfig.asScala.toMap
      forEvery(expected) { case (key, value) =>
        options.get(key) shouldEqual Some(value)
      }
      forEvery(sensitiveOptions) { case (key, viewOnlyValue) =>
        options.get(key) should not contain viewOnlyValue
      }
    }
  }

  private def assertViewMetadata(view: ViewDefinition,
                                 expectedName: String,
                                 expectedSchema: Option[StructType],
                                 expectedOptions: Map[String, String]): Unit = {
    view.databaseName shouldEqual databaseName
    view.viewName shouldEqual expectedName
    view.userProvidedSchema shouldEqual expectedSchema
    view.options.filter { case (key, _) => expectedOptions.contains(key) } shouldEqual expectedOptions
  }

  private def assertExcluded(json: String,
                             view: ViewDefinition,
                             excludedOptions: Map[String, String]): Unit = {
    val persistedKeys = view.options.keySet.intersect(excludedOptions.keySet)
    val persistedValues = excludedOptions.collect {
      case (key, value) if json.contains(value) => key
    }.toSet
    withClue("Unsafe option names or synthetic values persisted: ") {
      (persistedKeys ++ persistedValues) shouldBe empty
    }
  }

  private def uppercaseKeys(options: Map[String, String]): Map[String, String] = {
    options.map { case (key, value) => key.toUpperCase(Locale.ROOT) -> value }
  }

  private def legacyEnvelope(options: Map[String, String]): String = {
    val root = objectMapper.createObjectNode()
    root.put("id", ViewDefinitionEnvelopeSerializer.V1Identifier)
    val view = root.putArray("views").addObject()
    view.put("database", databaseName)
    view.put("name", viewName)
    view.put("customSchema", schema.toDDL)
    val entries = view.putArray("options")
    options.foreach { case (key, value) =>
      val entry = entries.addObject()
      entry.put("k", key)
      entry.put("v", value)
    }
    objectMapper.writeValueAsString(root)
  }
}
