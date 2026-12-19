# Release History

## 1.1.0-beta.1 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

### Other Changes

## 1.0.0 (2026-12-17)

- Azure Resource Manager Compute Recommender client library for Java. This package contains Microsoft Azure SDK for Compute Recommender Management SDK. The Compute Recommender Resource Provider Client. Package api-version 2026-12-05. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.SkuMixPlacementBase` was removed

#### `models.SkuMixPlacementItem` was removed

#### `models.SkuMixPlacementCapacityLimit` was removed

#### `models.SkuMixPlacementResponse` was removed

#### `models.SkuMixPlacementProperties` was removed

#### `models.SkuMixPlacementPartialFulfillmentReason` was removed

#### `models.SkuMixPlacementCapacityProfile` was removed

#### `models.SkuMixPlacementPriority` was removed

#### `models.SkuMixPlacementCapacityLimitReason` was removed

#### `models.SkuMixPlacementRequest` was removed

#### `models.SkuMixPlacementInstanceDescription` was removed

#### `models.SkuMixPlacementSpotPriorityProfile` was removed

#### `models.SkuMixPlacementCapacityType` was removed

#### `models.SkuMixPlacementZoneAllocationPolicy` was removed

#### `models.SkuMixPlacementAllocationStrategy` was removed

#### `models.SkuMixPlacementScores` was removed

#### `models.SkuMixPlacementDeploymentChoice` was removed

#### `models.SkuMixPlacementVMSize` was removed

#### `models.SkuMixPlacementZonePreference` was removed

#### `models.SkuMixPlacementOSType` was removed

#### `models.SkuMixPlacementZonalDistributionStrategy` was removed

#### `ComputeRecommenderManager` was modified

* `skuMixPlacementScores()` was removed

### Features Added

- Package API version: Microsoft.Compute to `2026-12-05`.
* `models.SpotPlacementPriority` was added

#### `models.SpotPlacementScoresInput` was modified

* `withPriority(models.SpotPlacementPriority)` was added
* `priority()` was added

#### `models.SpotPlacementScoresResponse` was modified

* `priority()` was added

## 1.0.0-beta.4 (2026-11-05)

- Azure Resource Manager Compute Recommender client library for Java. This package contains Microsoft Azure SDK for Compute Recommender Management SDK. The Compute Recommender Resource Provider Client. Package api-version 2026-10-05-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.DiagnosticProperties` was removed

#### `models.ComputeDiagnosticBase` was removed

#### `models.SpotPlacementScores` was modified

* `models.ComputeDiagnosticBase get(java.lang.String)` -> `models.SpotPlacementScoresBase get(java.lang.String)`

#### `models.PlacementScore` was modified

* `isQuotaAvailable()` was removed
* `java.lang.String score()` -> `models.PlacementScoreValue score()`

### Features Added

* `models.ComputePlacementScoresResponse` was added

* `models.PlacementScoreValue` was added

* `models.ComputePlacementScoresInput` was added

* `models.PlacementScoresProperties` was added

* `models.ComputePlacementScores` was added

* `models.SpotPlacementScoresBase` was added

* `models.ComputePlacementScoresBase` was added

#### `ComputeRecommenderManager` was modified

* `computePlacementScores()` was added

#### `models.PlacementScore` was modified

* `placementPreference()` was added

## 1.0.0-beta.3 (2026-08-28)

- Azure Resource Manager Compute Recommender client library for Java. This package contains Microsoft Azure SDK for Compute Recommender Management SDK. The Compute Recommender Resource Provider Client. Package api-version 2026-09-05-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.SkuMixPlacementItem` was modified

* `capacityMax()` was removed

#### `models.SkuMixPlacementDeploymentChoice` was modified

* `id()` was removed

### Features Added

* `models.SkuMixPlacementCapacityLimit` was added

* `models.SkuMixPlacementCapacityLimitReason` was added

#### `models.SkuMixPlacementResponse` was modified

* `id()` was added
* `capacityLimits()` was added

## 1.0.0-beta.2 (2026-08-03)

- Azure Resource Manager Compute Recommender client library for Java. This package contains Microsoft Azure SDK for Compute Recommender Management SDK. The Compute Recommender Resource Provider Client. Package api-version 2026-05-05-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.SkuMixPlacementBase` was added

* `models.SkuMixPlacementItem` was added

* `models.SkuMixPlacementResponse` was added

* `models.SkuMixPlacementProperties` was added

* `models.SkuMixPlacementPartialFulfillmentReason` was added

* `models.SkuMixPlacementCapacityProfile` was added

* `models.SkuMixPlacementPriority` was added

* `models.SkuMixPlacementRequest` was added

* `models.SkuMixPlacementInstanceDescription` was added

* `models.SkuMixPlacementSpotPriorityProfile` was added

* `models.SkuMixPlacementCapacityType` was added

* `models.SkuMixPlacementZoneAllocationPolicy` was added

* `models.SkuMixPlacementAllocationStrategy` was added

* `models.SkuMixPlacementScores` was added

* `models.SkuMixPlacementDeploymentChoice` was added

* `models.SkuMixPlacementVMSize` was added

* `models.SkuMixPlacementZonePreference` was added

* `models.SkuMixPlacementOSType` was added

* `models.SkuMixPlacementZonalDistributionStrategy` was added

#### `ComputeRecommenderManager` was modified

* `skuMixPlacementScores()` was added

## 1.0.0-beta.1 (2025-09-24)

- Azure Resource Manager Compute Recommender client library for Java. This package contains Microsoft Azure SDK for Compute Recommender Management SDK. The Compute Recommender Resource Provider Client. Package api-version 2025-06-05. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).
### Features Added

- Initial release for the azure-resourcemanager-compute-recommender Java SDK.
