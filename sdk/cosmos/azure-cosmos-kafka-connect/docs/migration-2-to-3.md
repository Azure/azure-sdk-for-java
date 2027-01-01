# Migrating the Cosmos DB Kafka connector from 2.x to 3.x

This guide covers the changes needed to move an existing source or sink connector from 2.x to 3.x while preserving its configuration and processing state. Validate the migration in a non-production environment before upgrading a production deployment.

Consult the prerequisites (`../README.md#prerequisites`) and release notes (`../CHANGELOG.md`) for your chosen 3.x release for its specific runtime requirements and any additional changes.

## What you need to change

- **Java runtime:** Connector 3.x requires Java 17 or newer, rather than the Java 8 baseline of 2.x. Ensure the JVM running each Kafka Connect worker also meets the requirements of your chosen worker distribution.
- **Kafka Connect worker:** Move to a Kafka Connect 4.x worker that meets the minimum version documented for your chosen connector release. Check compatibility of your other plugins before upgrading the worker.
- **Connector plugin:** Replace the 2.x shaded connector JAR with the selected 3.x JAR on every worker.

Replacing the connector JAR does not upgrade the Kafka Connect worker or broker.

## What remains unchanged

- Maven coordinates: `com.azure.cosmos.kafka:azure-cosmos-kafka-connect`.
- Source class: `com.azure.cosmos.kafka.connect.CosmosSourceConnector`.
- Sink class: `com.azure.cosmos.kafka.connect.CosmosSinkConnector`.
- Existing configuration keys (`configuration-reference.md`), converters' configured wire formats, and topic-to-container mappings.
- Source partition identities, change feed continuation state, and existing offset/metadata formats.

No connector class rename or connector-specific state conversion is required for this major-version migration. Retain existing connector names, even if a name includes `v2`: the name identifies the connector and its processing state, not the installed plugin version.

## Preserve Cosmos connector state

- Preserve source metadata settings (`azure.cosmos.source.metadata.storage.type` and `azure.cosmos.source.metadata.storage.name`) and the existing Kafka metadata topic or Cosmos metadata container.
- Preserve Cosmos database/container identities and source change feed continuation state. Do not change `azure.cosmos.source.changeFeed.startFrom` to force a restart.

Do not recreate the connector or clear its offsets or metadata as part of the migration.

## Upgrade procedures

Follow your distribution's procedures for replacing plugins, upgrading workers or brokers, and rollback:

- [Upgrade a connector plugin (Confluent)](https://docs.confluent.io/platform/current/connect/upgrade.html)
- [Upgrade Confluent Platform](https://docs.confluent.io/platform/current/installation/upgrade.html)
- [Apache Kafka 4 upgrade guidance](https://kafka.apache.org/40/getting-started/upgrade/)
