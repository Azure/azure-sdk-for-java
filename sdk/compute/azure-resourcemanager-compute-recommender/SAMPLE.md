# Code snippets and samples


## ComputePlacementScores

- [Get](#computeplacementscores_get)
- [Post](#computeplacementscores_post)

## Operations

- [List](#operations_list)

## SpotPlacementScores

- [Get](#spotplacementscores_get)
- [Post](#spotplacementscores_post)
### ComputePlacementScores_Get

```java
/**
 * Samples for ComputePlacementScores Get.
 */
public final class ComputePlacementScoresGetSamples {
    /*
     * x-ms-original-file: 2026-12-05/GetComputePlacementScores.json
     */
    /**
     * Sample code: Gets the metadata of Compute Placement Scores.
     * 
     * @param manager Entry point to ComputeRecommenderManager.
     */
    public static void getsTheMetadataOfComputePlacementScores(
        com.azure.resourcemanager.compute.recommender.ComputeRecommenderManager manager) {
        manager.computePlacementScores().getWithResponse("eastus", com.azure.core.util.Context.NONE);
    }
}
```

### ComputePlacementScores_Post

```java
import com.azure.resourcemanager.compute.recommender.models.ComputePlacementScoresInput;
import com.azure.resourcemanager.compute.recommender.models.ResourceSize;
import java.util.Arrays;

/**
 * Samples for ComputePlacementScores Post.
 */
public final class ComputePlacementScoresPostSamples {
    /*
     * x-ms-original-file: 2026-12-05/GenerateComputePlacementScoresWithoutDesiredLocation.json
     */
    /**
     * Sample code: Returns compute VM placement scores using the request URI location as the desired location when
     * desiredLocations is not specified.
     * 
     * @param manager Entry point to ComputeRecommenderManager.
     */
    public static void
        returnsComputeVMPlacementScoresUsingTheRequestURILocationAsTheDesiredLocationWhenDesiredLocationsIsNotSpecified(
            com.azure.resourcemanager.compute.recommender.ComputeRecommenderManager manager) {
        manager.computePlacementScores()
            .postWithResponse("eastus",
                new ComputePlacementScoresInput()
                    .withDesiredSizes(Arrays.asList(new ResourceSize().withSku("Standard_D2_v2")))
                    .withDesiredCount(1)
                    .withAvailabilityZones(true),
                com.azure.core.util.Context.NONE);
    }

    /*
     * x-ms-original-file: 2026-12-05/GenerateComputePlacementScores.json
     */
    /**
     * Sample code: Returns compute VM placement scores for given configurations.
     * 
     * @param manager Entry point to ComputeRecommenderManager.
     */
    public static void returnsComputeVMPlacementScoresForGivenConfigurations(
        com.azure.resourcemanager.compute.recommender.ComputeRecommenderManager manager) {
        manager.computePlacementScores()
            .postWithResponse("eastus",
                new ComputePlacementScoresInput().withDesiredLocations(Arrays.asList("eastus", "eastus2"))
                    .withDesiredSizes(Arrays.asList(new ResourceSize().withSku("Standard_D2_v2")))
                    .withDesiredCount(1)
                    .withAvailabilityZones(true),
                com.azure.core.util.Context.NONE);
    }
}
```

### Operations_List

```java
/**
 * Samples for Operations List.
 */
public final class OperationsListSamples {
    /*
     * x-ms-original-file: 2026-12-05/Operations_List_MinimumSet_Gen.json
     */
    /**
     * Sample code: Operations_List_MinimumSet_Gen.
     * 
     * @param manager Entry point to ComputeRecommenderManager.
     */
    public static void
        operationsListMinimumSetGen(com.azure.resourcemanager.compute.recommender.ComputeRecommenderManager manager) {
        manager.operations().list(com.azure.core.util.Context.NONE);
    }

    /*
     * x-ms-original-file: 2026-12-05/Operations_List_MaximumSet_Gen.json
     */
    /**
     * Sample code: Operations_List_MaximumSet_Gen.
     * 
     * @param manager Entry point to ComputeRecommenderManager.
     */
    public static void
        operationsListMaximumSetGen(com.azure.resourcemanager.compute.recommender.ComputeRecommenderManager manager) {
        manager.operations().list(com.azure.core.util.Context.NONE);
    }
}
```

### SpotPlacementScores_Get

```java
/**
 * Samples for SpotPlacementScores Get.
 */
public final class SpotPlacementScoresGetSamples {
    /*
     * x-ms-original-file: 2026-12-05/GetSpotPlacementScores.json
     */
    /**
     * Sample code: Gets the metadata of Spot Placement Scores.
     * 
     * @param manager Entry point to ComputeRecommenderManager.
     */
    public static void getsTheMetadataOfSpotPlacementScores(
        com.azure.resourcemanager.compute.recommender.ComputeRecommenderManager manager) {
        manager.spotPlacementScores().getWithResponse("eastus", com.azure.core.util.Context.NONE);
    }
}
```

### SpotPlacementScores_Post

```java
import com.azure.resourcemanager.compute.recommender.models.ResourceSize;
import com.azure.resourcemanager.compute.recommender.models.SpotPlacementPriority;
import com.azure.resourcemanager.compute.recommender.models.SpotPlacementScoresInput;
import java.util.Arrays;

/**
 * Samples for SpotPlacementScores Post.
 */
public final class SpotPlacementScoresPostSamples {
    /*
     * x-ms-original-file: 2026-12-05/GenerateSpotPlacementScoresWithSpotPlusPriority.json
     */
    /**
     * Sample code: Returns Spot Plus VM placement scores for given configurations.
     * 
     * @param manager Entry point to ComputeRecommenderManager.
     */
    public static void returnsSpotPlusVMPlacementScoresForGivenConfigurations(
        com.azure.resourcemanager.compute.recommender.ComputeRecommenderManager manager) {
        manager.spotPlacementScores()
            .postWithResponse("eastus",
                new SpotPlacementScoresInput().withDesiredLocations(Arrays.asList("eastus", "eastus2"))
                    .withDesiredSizes(Arrays.asList(new ResourceSize().withSku("Standard_D2_v2")))
                    .withDesiredCount(1)
                    .withAvailabilityZones(true)
                    .withPriority(SpotPlacementPriority.SPOT_PLUS),
                com.azure.core.util.Context.NONE);
    }

    /*
     * x-ms-original-file: 2026-12-05/GenerateSpotPlacementScoresWithoutDesiredLocation.json
     */
    /**
     * Sample code: Returns spot VM placement scores using the request URI location as the desired location when
     * desiredLocations is not specified.
     * 
     * @param manager Entry point to ComputeRecommenderManager.
     */
    public static void
        returnsSpotVMPlacementScoresUsingTheRequestURILocationAsTheDesiredLocationWhenDesiredLocationsIsNotSpecified(
            com.azure.resourcemanager.compute.recommender.ComputeRecommenderManager manager) {
        manager.spotPlacementScores()
            .postWithResponse("eastus",
                new SpotPlacementScoresInput()
                    .withDesiredSizes(Arrays.asList(new ResourceSize().withSku("Standard_D2_v2")))
                    .withDesiredCount(1)
                    .withAvailabilityZones(true),
                com.azure.core.util.Context.NONE);
    }

    /*
     * x-ms-original-file: 2026-12-05/GenerateSpotPlacementScores.json
     */
    /**
     * Sample code: Returns spot VM placement scores for given configurations.
     * 
     * @param manager Entry point to ComputeRecommenderManager.
     */
    public static void returnsSpotVMPlacementScoresForGivenConfigurations(
        com.azure.resourcemanager.compute.recommender.ComputeRecommenderManager manager) {
        manager.spotPlacementScores()
            .postWithResponse("eastus",
                new SpotPlacementScoresInput().withDesiredLocations(Arrays.asList("eastus", "eastus2"))
                    .withDesiredSizes(Arrays.asList(new ResourceSize().withSku("Standard_D2_v2")))
                    .withDesiredCount(1)
                    .withAvailabilityZones(true),
                com.azure.core.util.Context.NONE);
    }
}
```

