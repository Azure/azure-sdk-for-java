# Azure DataPlane client library for Java

Azure DataPlane client library for Java.

This package contains Microsoft Azure DataPlane client library.

## Documentation

Various documentation is available to help you get started

- [API reference documentation][docs]
- [Product documentation][product_documentation]

## Getting started

### Prerequisites

- [Java Development Kit (JDK)][jdk] with version 8 or above
- [Azure Subscription][azure_subscription]

### Adding the package to your product

[//]: # ({x-version-update-start;com.azure:azure-monitor-cloudhealth;current})
```xml
<dependency>
    <groupId>com.azure</groupId>
    <artifactId>azure-monitor-cloudhealth</artifactId>
    <version>1.0.0-beta.1</version>
</dependency>
```
[//]: # ({x-version-update-end})

### Authentication

[Azure Identity][azure_identity] package provides the default implementation for authenticating the client.

To use `DefaultAzureCredential` in the example below, add the `azure-identity` package to your project:

[//]: # ({x-version-update-start;com.azure:azure-identity;dependency})
```xml
<dependency>
    <groupId>com.azure</groupId>
    <artifactId>azure-identity</artifactId>
    <version>1.19.0</version>
</dependency>
```
[//]: # ({x-version-update-end})

## Key concepts

## Examples

```java com.azure.monitor.cloudhealth.readme
ModelClient modelClient = new DataPlaneClientBuilder()
    .endpoint("https://contoso-1f33ba.eastus.data.cloudhealth.azure.com")
    .credential(new DefaultAzureCredentialBuilder().build())
    .buildModelClient();
QueryEchoResult response = modelClient.status();
```

### Analyze current entity health

Health analysis lookback windows must start within the last 30 days. Omit the optional `endAt` and `timestamp`
parameters to use the current time and the latest entity version rather than fixed historical timestamps.

See the [health analysis sample](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/monitor/azure-monitor-cloudhealth/src/samples/java/com/azure/monitor/cloudhealth/generated/GetEntityHealthAnalysis.java)
for an example using 24-hour and 7-day lookback windows.

### Service API versions

The client library targets the latest service API version by default.
The service client builder accepts an optional service API version parameter to specify which API version to communicate.

#### Select a service API version

You have the flexibility to explicitly select a supported service API version when initializing a service client via the service client builder.
This ensures that the client can communicate with services using the specified API version.

When selecting an API version, it is important to verify that there are no breaking changes compared to the latest API version.
If there are significant differences, API calls may fail due to incompatibility.

Always ensure that the chosen API version is fully supported and operational for your specific use case and that it aligns with the service's versioning policy.

## Troubleshooting

## Next steps

## Contributing

For details on contributing to this repository, see the [contributing guide](https://github.com/Azure/azure-sdk-for-java/blob/main/CONTRIBUTING.md).

1. Fork it
1. Create your feature branch (`git checkout -b my-new-feature`)
1. Commit your changes (`git commit -am 'Add some feature'`)
1. Push to the branch (`git push origin my-new-feature`)
1. Create new Pull Request

<!-- LINKS -->
[product_documentation]: https://azure.microsoft.com/services/
[docs]: https://azure.github.io/azure-sdk-for-java/
[jdk]: https://learn.microsoft.com/azure/developer/java/fundamentals/
[azure_subscription]: https://azure.microsoft.com/free/
[azure_identity]: https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/identity/azure-identity
