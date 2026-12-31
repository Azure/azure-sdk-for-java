// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.compute.batch.models;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.util.BinaryData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Executable;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ApiNamingTests {
    private static final OffsetDateTime TIMESTAMP = OffsetDateTime.parse("2022-01-01T12:34:56Z");

    @ParameterizedTest
    @MethodSource("timestampAccessors")
    public void timestampAccessorsPreserveWireNames(Class<?> modelClass, String wireName, String getter)
        throws ReflectiveOperationException {
        Object model = BinaryData.fromString("{\"" + wireName + "\":\"" + TIMESTAMP + "\"}").toObject(modelClass);

        assertEquals(TIMESTAMP, modelClass.getMethod(getter).invoke(model));
        Map<?, ?> serialized = BinaryData.fromObject(model).toObject(Map.class);
        if (hasResponseOnlyProperties(modelClass)) {
            assertFalse(serialized.containsKey(wireName));
        } else {
            assertEquals(TIMESTAMP, OffsetDateTime.parse((String) serialized.get(wireName)));
        }
        assertFalse(serialized.containsKey(Character.toLowerCase(getter.charAt(3)) + getter.substring(4)));
        assertThrows(NoSuchMethodException.class,
            () -> modelClass.getMethod("get" + Character.toUpperCase(wireName.charAt(0)) + wireName.substring(1)));
    }

    private static Stream<Arguments> timestampAccessors() {
        return Stream.of(accessors(BatchJob.class, "lastModified=getLastModifiedAt", "creationTime=getCreatedAt",
            "stateTransitionTime=getStateTransitionedAt", "previousStateTransitionTime=getPreviousStateTransitionedAt"),
            accessors(BatchJobSchedule.class, "lastModified=getLastModifiedAt", "creationTime=getCreatedAt",
                "stateTransitionTime=getStateTransitionedAt",
                "previousStateTransitionTime=getPreviousStateTransitionedAt"),
            accessors(BatchPool.class, "lastModified=getLastModifiedAt", "creationTime=getCreatedAt",
                "stateTransitionTime=getStateTransitionedAt",
                "allocationStateTransitionTime=getAllocationStateTransitionedAt"),
            accessors(BatchTask.class, "lastModified=getLastModifiedAt", "creationTime=getCreatedAt",
                "stateTransitionTime=getStateTransitionedAt",
                "previousStateTransitionTime=getPreviousStateTransitionedAt"),
            accessors(BatchJobExecutionDetails.class, "startTime=getStartedAt", "endTime=getEndedAt"),
            accessors(BatchJobPreparationTaskExecutionDetails.class, "startTime=getStartedAt", "endTime=getEndedAt",
                "lastRetryTime=getLastRetriedAt"),
            accessors(BatchJobReleaseTaskExecutionDetails.class, "startTime=getStartedAt", "endTime=getEndedAt"),
            accessors(BatchJobScheduleExecutionDetails.class, "nextRunTime=getNextRunAt", "endTime=getEndedAt"),
            accessors(BatchJobScheduleStatistics.class, "startTime=getStartedAt", "lastUpdateTime=getLastUpdatedAt"),
            accessors(BatchJobStatistics.class, "startTime=getStartedAt", "lastUpdateTime=getLastUpdatedAt"),
            accessors(BatchNode.class, "stateTransitionTime=getStateTransitionedAt", "lastBootTime=getLastBootedAt",
                "allocationTime=getAllocatedAt"),
            accessors(BatchNodeAgentDetails.class, "lastUpdateTime=getLastUpdatedAt"),
            accessors(BatchNodeUserCreateParameters.class, "expiryTime=getExpiresAt"),
            accessors(BatchNodeUserUpdateParameters.class, "expiryTime=getExpiresAt"),
            accessors(BatchPoolResourceStatistics.class, "startTime=getStartedAt", "lastUpdateTime=getLastUpdatedAt"),
            accessors(BatchPoolStatistics.class, "startTime=getStartedAt", "lastUpdateTime=getLastUpdatedAt"),
            accessors(BatchStartTaskDetails.class, "startTime=getStartedAt", "endTime=getEndedAt",
                "lastRetryTime=getLastRetriedAt"),
            accessors(BatchSubtask.class, "startTime=getStartedAt", "endTime=getEndedAt",
                "stateTransitionTime=getStateTransitionedAt",
                "previousStateTransitionTime=getPreviousStateTransitionedAt"),
            accessors(BatchTaskCreateResult.class, "lastModified=getLastModifiedAt"),
            accessors(BatchTaskExecutionDetails.class, "startTime=getStartedAt", "endTime=getEndedAt",
                "lastRetryTime=getLastRetriedAt", "lastRequeueTime=getLastRequeuedAt"),
            accessors(BatchTaskStatistics.class, "startTime=getStartedAt", "lastUpdateTime=getLastUpdatedAt"),
            accessors(FileProperties.class, "creationTime=getCreatedAt", "lastModified=getLastModifiedAt"),
            accessors(AutoScaleRun.class, "timestamp=getLastEvaluatedAt")).flatMap(stream -> stream);
    }

    @ParameterizedTest
    @MethodSource("detailsAccessors")
    public void detailsAccessorsPreserveWireNames(Class<?> modelClass, String wireName, String getter)
        throws ReflectiveOperationException {
        Object model = BinaryData.fromString("{\"" + wireName + "\":{}}").toObject(modelClass);

        assertNotNull(modelClass.getMethod(getter).invoke(model));
        Map<?, ?> serialized = BinaryData.fromObject(model).toObject(Map.class);
        if (hasResponseOnlyProperties(modelClass)) {
            assertFalse(serialized.containsKey(wireName));
        } else {
            assertNotNull(serialized.get(wireName));
        }
        assertFalse(serialized.containsKey(Character.toLowerCase(getter.charAt(3)) + getter.substring(4)));
    }

    private static Stream<Arguments> detailsAccessors() {
        return Stream
            .of(accessors(BatchJob.class, "executionInfo=getExecutionDetails"),
                accessors(BatchJobPreparationAndReleaseTaskStatus.class,
                    "jobPreparationTaskExecutionInfo=getJobPreparationTaskExecutionDetails",
                    "jobReleaseTaskExecutionInfo=getJobReleaseTaskExecutionDetails"),
                accessors(BatchJobPreparationTaskExecutionDetails.class, "containerInfo=getContainerDetails",
                    "failureInfo=getFailureDetails"),
                accessors(BatchJobReleaseTaskExecutionDetails.class, "containerInfo=getContainerDetails",
                    "failureInfo=getFailureDetails"),
                accessors(BatchJobUpdateParameters.class, "poolInfo=getPoolDetails"),
                accessors(BatchNode.class, "startTaskInfo=getStartTaskDetails", "nodeAgentInfo=getNodeAgentDetails"),
                accessors(BatchStartTaskDetails.class, "containerInfo=getContainerDetails",
                    "failureInfo=getFailureDetails"),
                accessors(BatchSubtask.class, "nodeInfo=getNodeDetails", "containerInfo=getContainerDetails",
                    "failureInfo=getFailureDetails"),
                accessors(BatchTask.class, "affinityInfo=getAffinityDetails", "executionInfo=getExecutionDetails",
                    "nodeInfo=getNodeDetails"),
                accessors(BatchTaskCreateParameters.class, "affinityInfo=getAffinityDetails"),
                accessors(BatchTaskDetails.class, "executionInfo=getExecutionDetails"),
                accessors(BatchTaskExecutionDetails.class, "containerInfo=getContainerDetails",
                    "failureInfo=getFailureDetails"))
            .flatMap(stream -> stream);
    }

    private static Stream<Arguments> accessors(Class<?> modelClass, String... properties) {
        return Arrays.stream(properties).map(property -> {
            String[] parts = property.split("=");
            return Arguments.of(modelClass, parts[0], parts[1]);
        });
    }

    private static boolean hasResponseOnlyProperties(Class<?> modelClass) {
        return modelClass == BatchJob.class
            || modelClass == BatchJobSchedule.class
            || modelClass == BatchPool.class
            || modelClass == BatchTask.class
            || modelClass == BatchNode.class;
    }

    @Test
    public void renamedSettersPreserveValuesAndWireNames() {
        BatchNodeUserCreateParameters create = new BatchNodeUserCreateParameters("user").setExpiresAt(TIMESTAMP);
        BatchNodeUserUpdateParameters update = new BatchNodeUserUpdateParameters().setExpiresAt(TIMESTAMP);
        assertEquals(TIMESTAMP, create.getExpiresAt());
        assertEquals(TIMESTAMP, update.getExpiresAt());
        assertEquals(TIMESTAMP.toString(), BinaryData.fromObject(create).toObject(Map.class).get("expiryTime"));
        assertEquals(TIMESTAMP.toString(), BinaryData.fromObject(update).toObject(Map.class).get("expiryTime"));

        BatchPoolDetails pool = new BatchPoolDetails().setPoolId("pool");
        BatchJobUpdateParameters job = new BatchJobUpdateParameters().setPoolDetails(pool);
        assertSame(pool, job.getPoolDetails());
        assertNotNull(BinaryData.fromObject(job).toObject(Map.class).get("poolInfo"));

        BatchAffinityDetails affinity = new BatchAffinityDetails("node");
        BatchTaskCreateParameters task
            = new BatchTaskCreateParameters("task", "echo task").setAffinityDetails(affinity);
        assertSame(affinity, task.getAffinityDetails());
        assertNotNull(BinaryData.fromObject(task).toObject(Map.class).get("affinityInfo"));
    }

    @Test
    public void mountCollectionsPreserveWireName() {
        MountConfiguration mount
            = new MountConfiguration().setNfsMountConfiguration(new NfsMountConfiguration("server:/data", "data"));
        java.util.List<MountConfiguration> mounts = Collections.singletonList(mount);
        BatchPoolCreateParameters create = new BatchPoolCreateParameters("pool", "size").setMountConfigurations(mounts);
        BatchPoolSpecification specification = new BatchPoolSpecification("size").setMountConfigurations(mounts);
        BatchPoolUpdateParameters update = new BatchPoolUpdateParameters().setMountConfigurations(mounts);

        assertSame(mounts, create.getMountConfigurations());
        assertSame(mounts, specification.getMountConfigurations());
        assertSame(mounts, update.getMountConfigurations());
        for (Object model : Arrays.asList(create, specification, update)) {
            Map<?, ?> serialized = BinaryData.fromObject(model).toObject(Map.class);
            assertNotNull(serialized.get("mountConfiguration"));
            assertFalse(serialized.containsKey("mountConfigurations"));
        }
        BatchPool pool = BinaryData.fromString("{\"mountConfiguration\":[{\"nfsMountConfiguration\":"
            + "{\"source\":\"server:/data\",\"relativeMountPath\":\"data\"}}]}").toObject(BatchPool.class);
        assertEquals("data", pool.getMountConfigurations().get(0).getNfsMountConfiguration().getRelativeMountPath());
    }

    @Test
    public void languageAndFileLengthPreserveWireNames() {
        BatchErrorMessage message
            = BinaryData.fromString("{\"lang\":\"en-US\",\"value\":\"message\"}").toObject(BatchErrorMessage.class);
        assertEquals("en-US", message.getLanguage());
        assertEquals("en-US", BinaryData.fromObject(message).toObject(Map.class).get("lang"));

        FileProperties file
            = BinaryData.fromString("{\"lastModified\":\"2022-01-01T12:34:56Z\"," + "\"contentLength\":2147483648}")
                .toObject(FileProperties.class);
        assertEquals(2147483648L, file.getContentLengthInBytes());
        assertEquals("2147483648", BinaryData.fromObject(file).toObject(Map.class).get("contentLength"));
    }

    @Test
    public void headerCreationTimestampPreservesHeaderName() {
        assertNull(BatchFileProperties.fromHeaders(new HttpHeaders()).getOcpCreatedAt());
        HttpHeaders headers
            = new HttpHeaders().set(HttpHeaderName.fromString("ocp-creation-time"), "Sat, 1 Jan 2022 12:34:56 GMT");
        assertEquals(TIMESTAMP, BatchFileProperties.fromHeaders(headers).getOcpCreatedAt());
        assertThrows(NoSuchMethodException.class, () -> BatchFileProperties.class.getMethod("getCreatedAt"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "data/input.txt", "data\\input.txt" })
    public void remotePathsRemainStrings(String path) {
        assertEquals(path, new ResourceFile().setFilePath(path).getFilePath());
        assertEquals(path, new NfsMountConfiguration("server:/data", path).getRelativeMountPath());
        assertEquals(path,
            new CifsMountConfiguration("user", "//server/data", path, "fake-password").getRelativeMountPath());
        assertEquals(path, new AzureBlobFileSystemConfiguration("account", "container", path).getRelativeMountPath());
        AzureFileShareConfiguration azureFiles
            = new AzureFileShareConfiguration("account", "fake-key", "https://example.com", path);
        assertEquals(path, azureFiles.getRelativeMountPath());
        assertEquals(path, BinaryData.fromObject(azureFiles).toObject(Map.class).get("relativeMountPath"));
        assertEquals(path,
            BinaryData.fromObject(azureFiles).toObject(AzureFileShareConfiguration.class).getRelativeMountPath());
    }

    @Test
    public void remotePathApisHaveNoLocalPathOverloads() {
        for (Class<?> model : Arrays.asList(ResourceFile.class, NfsMountConfiguration.class,
            CifsMountConfiguration.class, AzureBlobFileSystemConfiguration.class, AzureFileShareConfiguration.class)) {
            Stream<Executable> executables
                = Stream.concat(Arrays.stream(model.getConstructors()), Arrays.stream(model.getDeclaredMethods()));
            assertFalse(executables.flatMap(executable -> Arrays.stream(executable.getParameterTypes()))
                .anyMatch(Path.class::equals), model.getSimpleName());
        }
        assertNull(new ResourceFile().setFilePath(null).getFilePath());
        assertNull(new NfsMountConfiguration("server:/data", null).getRelativeMountPath());
        assertNull(
            new AzureFileShareConfiguration("account", "fake-key", "https://example.com", null).getRelativeMountPath());
    }

    @Test
    public void timeRangesAndDurationsAreNotEventTimestamps() {
        UploadBatchServiceLogsParameters logs
            = new UploadBatchServiceLogsParameters("https://example.com", TIMESTAMP).setEndTime(TIMESTAMP.plusHours(1));
        assertEquals(TIMESTAMP, logs.getStartTime());
        assertEquals(TIMESTAMP.plusHours(1), logs.getEndTime());
        assertEquals(java.time.Duration.ofHours(1),
            new BatchTaskConstraints().setMaxWallClockTime(java.time.Duration.ofHours(1)).getMaxWallClockTime());
    }
}
