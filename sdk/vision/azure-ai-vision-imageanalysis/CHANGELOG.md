# Release History

## 1.2.0-beta.1 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

### Other Changes

## 1.1.2 (2026-12-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.62.0` to version `1.62.0`.
- Upgraded `azure-core-http-netty` from `1.18.0` to version `1.18.0`.

## 1.1.1 (2026-11-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.8` to version `1.17.0`.
- Upgraded `azure-core` from `1.60.0` to version `1.61.0`.

## 1.0.11 (2026-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.59.0` to version `1.60.0`.
- Upgraded `azure-core-http-netty` from `1.16.6` to version `1.16.8`.

## 1.0.10 (2026-08-18)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.5` to version `1.16.6`.
- Upgraded `azure-core` from `1.58.1` to version `1.59.0`.

## 1.0.9 (2026-07-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.4` to version `1.16.5`.
- Upgraded `azure-core` from `1.58.0` to version `1.58.1`.


## 1.0.8 (2026-05-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.57.1` to version `1.58.0`.
- Upgraded `azure-core-http-netty` from `1.16.3` to version `1.16.4`.

## 1.0.7 (2026-01-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.2` to version `1.16.3`.
- Upgraded `azure-core` from `1.57.0` to version `1.57.1`.

## 1.0.6 (2025-10-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.56.1` to version `1.57.0`.
- Upgraded `azure-core-http-netty` from `1.16.1` to version `1.16.2`.

## 1.0.5 (2025-09-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.0` to version `1.16.1`.
- Upgraded `azure-core` from `1.56.0` to version `1.56.1`.

## 1.0.4 (2025-08-21)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.5` to version `1.56.0`.
- Upgraded `azure-core-http-netty` from `1.15.13` to version `1.16.0`.

## 1.0.3 (2025-07-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.4` to version `1.55.5`.
- Upgraded `azure-core-http-netty` from `1.15.12` to version `1.15.13`.

## 1.0.2 (2025-06-19)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.3` to version `1.55.4`.
- Upgraded `azure-core-http-netty` from `1.15.11` to version `1.15.12`.

## 1.0.1 (2025-03-24)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.53.0` to version `1.55.3`.
- Upgraded `azure-core-http-netty` from `1.15.5` to version `1.15.11`.

## 1.0.0 (2024-10-18)

### Other Changes

First stable release. No changes compared to previous beta release (1.0.0-beta.3).

## 1.0.0-beta.3 (2024-09-06)

### Features Added

* Add support for Entra ID authentication.
* Migrate to stream-style serialization using the `azure-json` package. This is a new dependency introduced by `azure-core`.

## 1.0.0-beta.2 (2024-02-09)

### Breaking Changes

- In the previous version, you would call the `analyze` method on the `ImageAnalysisClient` or `ImageAnalysisAsyncClient` to analyze an image from a publicly accessible URL, or from a memory buffer. To better align with other Azure client libraires, this was changed in this release. Call the new dedicated `analyzeFromUrl` method to analyze an image from URL (and note that you now provide the URL as a `String` instead of `java.net.URL`). Keep calling the `analyze` method to analyze an image from a memory buffer.
- The class constructor `ImageAnalysisOptions(String language, Boolean genderNeutralCaption, List<Double> smartCropsAspectRatios, String modelVersion)` was removed, since it is redundant. Instead use the empty constructor and override default values by calling the individual `set` method. For example: `ImageAnalysisOptions options = new ImageAnalysisOptions().setGenderNeutralCaption(true)`

### Features Added

Two new public methods were added on the `ImageAnalysisClient`:

```java
Response<ImageAnalysisResult> analyzeFromUrlWithResponse(String imageUrl, List<VisualFeatures> visualFeatures, ImageAnalysisOptions imageAnalysisOptions, RequestOptions requestOptions)
Response<ImageAnalysisResult> analyzeWithResponse(BinaryData imageData, List<VisualFeatures> visualFeatures, ImageAnalysisOptions imageAnalysisOptions, RequestOptions requestOptions)
```

Two new public methods were added on the `ImageAnalysisAsyncClient`:

```java
Mono<Response<ImageAnalysisResult>> analyzeFromUrlWithResponse(String imageUrl, List<VisualFeatures> visualFeatures, ImageAnalysisOptions imageAnalysisOptions, RequestOptions requestOptions)
Mono<Response<ImageAnalysisResult>> analyzeWithResponse(BinaryData imageData, List<VisualFeatures> visualFeatures, ImageAnalysisOptions imageAnalysisOptions, RequestOptions requestOptions)
```

They provide customization of the HTTP request, and access to HTTP request and response details.
This is not commonly required, but can be useful for service customization or troubleshooting issues.

## 1.0.0-beta.1 (2024-01-09)

- Azure Image Analysis client library for Java. Uses the generally available [Computer Vision REST API (2023-10-01)](https://eastus.dev.cognitive.microsoft.com/docs/services/Cognitive_Services_Unified_Vision_API_2023-10-01). Starting with this version, the client library is auto-generated (with some hand customization) from TypeSpec files, to better align with other Azure client libraries.

### Breaking Changes

- A previous version of the Image Analysis client library (version 0.15.1-beta.1) used a preview version of the Computer Vision REST API, and was coded by hand. With this new version, all APIs have changed. Please see [documentation](https://github.com/Azure/azure-sdk-for-java/tree/main/sdk/vision/azure-ai-vision-imageanalysis) on how to use the new APIs.
- Image Analysis with a custom model is no longer supported by the client library, as Computer Vision REST API (2023-10-01) does not yet support it. To do Image Analysis with a custom model, write code to call the `Analyze` operation on [Computer Vision REST API (2023-04-01-preview)](https://eastus.dev.cognitive.microsoft.com/docs/services/unified-vision-apis-public-preview-2023-04-01-preview/operations/61d65934cd35050c20f73ab6).
- Image Segmentation (background removal) is no longer supported by the client library, as Computer Vision REST API (2023-10-01) does not yet support it. To do Image Segmentation, write code to call the `Segment` operation on [Computer Vision REST API (2023-04-01-preview)](https://eastus.dev.cognitive.microsoft.com/docs/services/unified-vision-apis-public-preview-2023-04-01-preview/operations/63e6b6d9217d201194bbecbd).

