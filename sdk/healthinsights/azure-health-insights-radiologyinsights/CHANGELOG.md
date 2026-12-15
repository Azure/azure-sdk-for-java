# Release History

## 1.3.0-beta.1 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

### Other Changes

## 1.2.2 (2026-12-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.62.0` to version `1.62.0`.
- Upgraded `azure-core-http-netty` from `1.18.0` to version `1.18.0`.

## 1.2.1 (2026-11-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.60.0` to version `1.61.0`.
- Upgraded `azure-core-http-netty` from `1.16.8` to version `1.17.0`.

## 1.1.10 (2026-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.6` to version `1.16.8`.
- Upgraded `azure-core` from `1.59.0` to version `1.60.0`.

## 1.1.9 (2026-08-18)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.58.1` to version `1.59.0`.
- Upgraded `azure-core-http-netty` from `1.16.5` to version `1.16.6`.

## 1.1.8 (2026-07-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.58.0` to version `1.58.1`.
- Upgraded `azure-core-http-netty` from `1.16.4` to version `1.16.5`.


## 1.1.7 (2026-05-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.3` to version `1.16.4`.
- Upgraded `azure-core` from `1.57.1` to version `1.58.0`.

## 1.1.6 (2026-01-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.2` to version `1.16.3`.
- Upgraded `azure-json` from `1.5.0` to version `1.5.1`.
- Upgraded `azure-core` from `1.57.0` to version `1.57.1`.

## 1.1.5 (2025-10-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.56.1` to version `1.57.0`.
- Upgraded `azure-core-http-netty` from `1.16.1` to version `1.16.2`.

## 1.1.4 (2025-09-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.0` to version `1.16.1`.
- Upgraded `azure-core` from `1.56.0` to version `1.56.1`.

## 1.1.3 (2025-08-21)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.5` to version `1.56.0`.
- Upgraded `azure-core-http-netty` from `1.15.13` to version `1.16.0`.

## 1.1.2 (2025-07-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.4` to version `1.55.5`.
- Upgraded `azure-core-http-netty` from `1.15.12` to version `1.15.13`.

## 1.1.1 (2025-06-19)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.15.11` to version `1.15.12`.
- Upgraded `azure-core` from `1.55.3` to version `1.55.4`.

## 1.1.0 (2025-06-02)

### Features Added

- Class `QualityMeasureInference` added
- Class `GuidanceInference` added
- Class `ScoringAndAssessmentInference` added

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.15.5` to version `1.15.11`.
- Upgraded `azure-core` from `1.53.0` to version `1.55.3`.

## 1.0.0 (2024-10-09)

- GA release

### Features Added

- Added sample code for all Inference types
- Added tests for all Inference types

### Breaking Changes

- Request changes:
    - POST call replaced with PUT (this change is taken care of automatically by the SDK)
    - Method `RadiologyInsightsClient.beginInferRadiologyInsights()` expects a String specifying a unique job id as well as a RadiologyInsightsJob (wrapping a RadiologyInsightsData object) instead of a RadiologyInsightsData object
    - Method `RadiologyInsightsAsyncClient.beginInferRadiologyInsights()` expects a String specifying a unique job id as well as a RadiologyInsightsJob (wrapping a RadiologyInsightsData object) instead of a RadiologyInsightsData object
    - Class `Encounter` renamed into `PatientEncounter`
    - Class `FhirR4Extendible` renamed into `OrderedProcedure`
    - Method `PatientDocument.setCreatedDateTime()` renamed into `PatientDocument.setCreatedAt()`
    - Method `PatientRecord.setPatientInfo()` renamed into `PatientRecord.setPatientDetails()`
- Response changes:
    - Class `FhirR4Extendible1` renamed into `RadiologyInsightsInference`
    - Method `FollowupCommunicationInference.getDateTime()` renamed into `FollowupCommunicationInference.getCommunicatedAt()`
    - Method `FollowupCommunicationInference.isWasAcknowledged()` renamed into `FollowupCommunicationInference.isAcknowledged()`
    - Method `FollowupRecommendationInference.getEffectiveDateTime()` renamed into `FollowupRecommendationInference.getEffectiveAt()`
    - Method `RadiologyInsightsJob.getCreatedDateTime()` renamed into `RadiologyInsightsJob.getCreatedAt()`
    - Method `RadiologyInsightsJob.getExpirationDateTime()` renamed into `RadiologyInsightsJob.getExpiresAt()`
    - Method `RadiologyInsightsJob.getLastUpdateDateTime()` renamed into `RadiologyInsightsJob.getUpdatedAt()`

## 1.0.0-beta.1 (2024-02-15)

- Initial preview of the Azure Health Insights Radiology Insights client library.

### Features Added
* Radiology Insights API: Scans radiology reports as text to provide quality checks as feedback on errors and inconsistencies (mismatches). Critical findings are identified and communicated using the full context of the report. Follow-up recommendations and clinical findings with measurements (sizes) documented by the radiologist are also identified.
