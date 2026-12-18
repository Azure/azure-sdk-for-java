// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.storage.file.datalake;

import com.azure.core.http.HttpRequest;
import com.azure.core.http.rest.PagedResponse;
import com.azure.core.http.rest.Response;
import com.azure.core.util.BinaryData;
import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobUrlParts;
import com.azure.storage.common.ParallelTransferOptions;
import com.azure.storage.common.implementation.Constants;
import com.azure.storage.common.sas.AccountSasPermission;
import com.azure.storage.common.sas.AccountSasResourceType;
import com.azure.storage.common.sas.AccountSasService;
import com.azure.storage.common.sas.AccountSasSignatureValues;
import com.azure.storage.common.test.shared.extensions.LiveOnly;
import com.azure.storage.common.test.shared.extensions.PlaybackOnly;
import com.azure.storage.common.test.shared.extensions.RequiredServiceVersion;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import com.azure.storage.file.datalake.models.DataLakeAnalyticsLogging;
import com.azure.storage.file.datalake.models.DataLakeAudience;
import com.azure.storage.file.datalake.models.DataLakeCorsRule;
import com.azure.storage.file.datalake.models.DataLakeMetrics;
import com.azure.storage.file.datalake.models.DataLakeRetentionPolicy;
import com.azure.storage.file.datalake.models.DataLakeServiceProperties;
import com.azure.storage.file.datalake.models.DataLakeStaticWebsite;
import com.azure.storage.file.datalake.models.DataLakeStorageException;
import com.azure.storage.file.datalake.models.FileSystemItem;
import com.azure.storage.file.datalake.models.FileSystemItemProperties;
import com.azure.storage.file.datalake.models.FileSystemListDetails;
import com.azure.storage.file.datalake.models.ListFileSystemsOptions;
import com.azure.storage.file.datalake.models.ListPathsOptions;
import com.azure.storage.file.datalake.models.PathItem;
import com.azure.storage.file.datalake.options.DataLakeFileAppendOptions;
import com.azure.storage.file.datalake.options.DataLakeFileFlushOptions;
import com.azure.storage.file.datalake.options.DataLakePathCreateOptions;
import com.azure.storage.file.datalake.options.FileParallelUploadOptions;
import com.azure.storage.file.datalake.options.FileSystemEncryptionScopeOptions;
import com.azure.storage.file.datalake.options.FileSystemUndeleteOptions;
import com.azure.storage.file.datalake.options.PathSetAccessControlRecursiveOptions;
import com.azure.storage.file.datalake.options.ReadToFileOptions;
import com.azure.storage.file.datalake.specialized.DataLakeLeaseAsyncClient;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.azure.storage.file.datalake.ServiceApiTests.ACCESS_CONTROL_LIST;
import static com.azure.storage.file.datalake.ServiceApiTests.concat;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ServiceAsyncApiTests extends DataLakeTestBase {
    private List<HttpRequest> observedRequests;

    // This test is the same as setGetProperties, but without static website enabled to avoid live test pipeline failures.
    @ResourceLock("ServiceProperties")
    @Test
    public void setGetPropertiesNoStaticWebsite() {
        int retry = 0;

        // Retry this test up to 5 times as the service properties have propagation lag.
        while (retry < 5 && !interceptorManager.isPlaybackMode()) {
            try {
                DataLakeRetentionPolicy retentionPolicy = new DataLakeRetentionPolicy().setDays(5).setEnabled(true);
                DataLakeAnalyticsLogging logging = new DataLakeAnalyticsLogging().setRead(true)
                    .setVersion("1.0")
                    .setRetentionPolicy(retentionPolicy);
                List<DataLakeCorsRule> corsRules
                    = Collections.singletonList(new DataLakeCorsRule().setAllowedMethods("GET,PUT,HEAD")
                        .setAllowedOrigins("*")
                        .setAllowedHeaders("x-ms-version")
                        .setExposedHeaders("x-ms-client-request-id")
                        .setMaxAgeInSeconds(10));
                DataLakeMetrics hourMetrics = new DataLakeMetrics().setEnabled(true)
                    .setVersion("1.0")
                    .setRetentionPolicy(retentionPolicy)
                    .setIncludeApis(true);
                DataLakeMetrics minuteMetrics = new DataLakeMetrics().setEnabled(true)
                    .setVersion("1.0")
                    .setRetentionPolicy(retentionPolicy)
                    .setIncludeApis(true);

                DataLakeServiceProperties sentProperties = new DataLakeServiceProperties().setLogging(logging)
                    .setCors(corsRules)
                    .setDefaultServiceVersion("2016-05-31")
                    .setMinuteMetrics(minuteMetrics)
                    .setHourMetrics(hourMetrics)
                    .setDeleteRetentionPolicy(retentionPolicy);

                StepVerifier.create(primaryDataLakeServiceAsyncClient.setPropertiesWithResponse(sentProperties))
                    .assertNext(p -> {
                        assertNotNull(p.getHeaders().getValue(X_MS_REQUEST_ID));
                        assertNotNull(p.getHeaders().getValue(X_MS_VERSION));
                    })
                    .verifyComplete();

                // Service properties may take up to 30s to take effect. If they weren't already in place, wait.
                sleepIfRunningAgainstService(30 * 1000);

                StepVerifier.create(primaryDataLakeServiceAsyncClient.getProperties())
                    .assertNext(p -> validatePropsSet(sentProperties, p, false))
                    .verifyComplete();

                break;
            } catch (Exception ex) {
                // Retry delay
                sleepIfRunningAgainstService(30 * 1000);
            } finally {
                retry++;
            }
        }
    }

    @ResourceLock("ServiceProperties")
    @Test
    @PlaybackOnly
    public void setGetProperties() {
        int retry = 0;

        // Retry this test up to 5 times as the service properties have propagation lag.
        while (retry < 5 && !interceptorManager.isPlaybackMode()) {
            try {
                DataLakeRetentionPolicy retentionPolicy = new DataLakeRetentionPolicy().setDays(5).setEnabled(true);
                DataLakeAnalyticsLogging logging = new DataLakeAnalyticsLogging().setRead(true)
                    .setVersion("1.0")
                    .setRetentionPolicy(retentionPolicy);
                List<DataLakeCorsRule> corsRules
                    = Collections.singletonList(new DataLakeCorsRule().setAllowedMethods("GET,PUT,HEAD")
                        .setAllowedOrigins("*")
                        .setAllowedHeaders("x-ms-version")
                        .setExposedHeaders("x-ms-client-request-id")
                        .setMaxAgeInSeconds(10));
                DataLakeMetrics hourMetrics = new DataLakeMetrics().setEnabled(true)
                    .setVersion("1.0")
                    .setRetentionPolicy(retentionPolicy)
                    .setIncludeApis(true);
                DataLakeMetrics minuteMetrics = new DataLakeMetrics().setEnabled(true)
                    .setVersion("1.0")
                    .setRetentionPolicy(retentionPolicy)
                    .setIncludeApis(true);
                DataLakeStaticWebsite website = new DataLakeStaticWebsite().setEnabled(true)
                    .setIndexDocument("myIndex.html")
                    .setErrorDocument404Path("custom/error/path.html");

                DataLakeServiceProperties sentProperties = new DataLakeServiceProperties().setLogging(logging)
                    .setCors(corsRules)
                    .setDefaultServiceVersion("2016-05-31")
                    .setMinuteMetrics(minuteMetrics)
                    .setHourMetrics(hourMetrics)
                    .setDeleteRetentionPolicy(retentionPolicy)
                    .setStaticWebsite(website);

                StepVerifier.create(primaryDataLakeServiceAsyncClient.setPropertiesWithResponse(sentProperties))
                    .assertNext(p -> {
                        assertNotNull(p.getHeaders().getValue(X_MS_REQUEST_ID));
                        assertNotNull(p.getHeaders().getValue(X_MS_VERSION));
                    })
                    .verifyComplete();

                // Service properties may take up to 30s to take effect. If they weren't already in place, wait.
                sleepIfRunningAgainstService(30 * 1000);

                StepVerifier.create(primaryDataLakeServiceAsyncClient.getProperties())
                    .assertNext(p -> validatePropsSet(sentProperties, p))
                    .verifyComplete();

                break;
            } catch (Exception ex) {
                // Retry delay
                sleepIfRunningAgainstService(30 * 1000);
            } finally {
                retry++;
            }
        }
    }

    // In java, we don't have support from the validator for checking the bounds on days. The service will catch these.
    // This test is the same as setPropsMin, but without static website enabled to avoid live test pipeline failures.
    @ResourceLock("ServiceProperties")
    @Test
    public void setPropsMinNoStaticWebsite() {
        DataLakeRetentionPolicy retentionPolicy = new DataLakeRetentionPolicy().setDays(5).setEnabled(true);
        DataLakeAnalyticsLogging logging
            = new DataLakeAnalyticsLogging().setRead(true).setVersion("1.0").setRetentionPolicy(retentionPolicy);
        List<DataLakeCorsRule> corsRules
            = Collections.singletonList(new DataLakeCorsRule().setAllowedMethods("GET,PUT,HEAD")
                .setAllowedOrigins("*")
                .setAllowedHeaders("x-ms-version")
                .setExposedHeaders("x-ms-client-request-id")
                .setMaxAgeInSeconds(10));
        DataLakeMetrics hourMetrics = new DataLakeMetrics().setEnabled(true)
            .setVersion("1.0")
            .setRetentionPolicy(retentionPolicy)
            .setIncludeApis(true);
        DataLakeMetrics minuteMetrics = new DataLakeMetrics().setEnabled(true)
            .setVersion("1.0")
            .setRetentionPolicy(retentionPolicy)
            .setIncludeApis(true);

        DataLakeServiceProperties sentProperties = new DataLakeServiceProperties().setLogging(logging)
            .setCors(corsRules)
            .setDefaultServiceVersion("2016-05-31")
            .setMinuteMetrics(minuteMetrics)
            .setHourMetrics(hourMetrics)
            .setDeleteRetentionPolicy(retentionPolicy);

        assertAsyncResponseStatusCode(primaryDataLakeServiceAsyncClient.setPropertiesWithResponse(sentProperties), 202);
    }

    // In java, we don't have support from the validator for checking the bounds on days. The service will catch these.
    @ResourceLock("ServiceProperties")
    @Test
    @PlaybackOnly
    public void setPropsMin() {
        DataLakeRetentionPolicy retentionPolicy = new DataLakeRetentionPolicy().setDays(5).setEnabled(true);
        DataLakeAnalyticsLogging logging
            = new DataLakeAnalyticsLogging().setRead(true).setVersion("1.0").setRetentionPolicy(retentionPolicy);
        List<DataLakeCorsRule> corsRules
            = Collections.singletonList(new DataLakeCorsRule().setAllowedMethods("GET,PUT,HEAD")
                .setAllowedOrigins("*")
                .setAllowedHeaders("x-ms-version")
                .setExposedHeaders("x-ms-client-request-id")
                .setMaxAgeInSeconds(10));
        DataLakeMetrics hourMetrics = new DataLakeMetrics().setEnabled(true)
            .setVersion("1.0")
            .setRetentionPolicy(retentionPolicy)
            .setIncludeApis(true);
        DataLakeMetrics minuteMetrics = new DataLakeMetrics().setEnabled(true)
            .setVersion("1.0")
            .setRetentionPolicy(retentionPolicy)
            .setIncludeApis(true);
        DataLakeStaticWebsite website = new DataLakeStaticWebsite().setEnabled(true)
            .setIndexDocument("myIndex.html")
            .setErrorDocument404Path("custom/error/path.html");

        DataLakeServiceProperties sentProperties = new DataLakeServiceProperties().setLogging(logging)
            .setCors(corsRules)
            .setDefaultServiceVersion("2016-05-31")
            .setMinuteMetrics(minuteMetrics)
            .setHourMetrics(hourMetrics)
            .setDeleteRetentionPolicy(retentionPolicy)
            .setStaticWebsite(website);

        assertAsyncResponseStatusCode(primaryDataLakeServiceAsyncClient.setPropertiesWithResponse(sentProperties), 202);
    }

    @ResourceLock("ServiceProperties")
    @Test
    public void setPropsCorsCheck() {
        Mono<Response<Void>> response = primaryDataLakeServiceAsyncClient.getProperties().flatMap(r -> {
            // Some properties are not set and this test validates that they are not null when sent to the service
            r.setCors(Collections.singletonList(new DataLakeCorsRule().setAllowedOrigins("microsoft.com")
                .setMaxAgeInSeconds(60)
                .setAllowedMethods("GET")
                .setAllowedHeaders("x-ms-version")));
            return primaryDataLakeServiceAsyncClient.setPropertiesWithResponse(r);
        });

        assertAsyncResponseStatusCode(response, 202);
    }

    @RequiredServiceVersion(clazz = DataLakeServiceVersion.class, min = "2019-12-12")
    @ResourceLock("ServiceProperties")
    @Test
    @PlaybackOnly
    public void setPropsStaticWebsite() {
        Mono<DataLakeServiceProperties> serviceProperties = primaryDataLakeServiceAsyncClient.getProperties()
            .flatMap(r -> Mono.just(r.setStaticWebsite(new DataLakeStaticWebsite().setEnabled(true)
                .setErrorDocument404Path("error/404.html")
                .setDefaultIndexDocumentPath("index.html"))));

        Mono<Response<Void>> response1
            = serviceProperties.flatMap(r -> primaryDataLakeServiceAsyncClient.setPropertiesWithResponse(r));

        assertAsyncResponseStatusCode(response1, 202);

        StepVerifier.create(Mono.zip(primaryDataLakeServiceAsyncClient.getProperties(), serviceProperties))
            .assertNext(p -> {
                assertTrue(p.getT1().getStaticWebsite().isEnabled());
                assertEquals(p.getT2().getStaticWebsite().getErrorDocument404Path(),
                    p.getT1().getStaticWebsite().getErrorDocument404Path());
                assertEquals(p.getT2().getStaticWebsite().getDefaultIndexDocumentPath(),
                    p.getT1().getStaticWebsite().getDefaultIndexDocumentPath());
            })
            .verifyComplete();
    }

    @ResourceLock("ServiceProperties")
    @Test
    public void setPropsError() {
        StepVerifier.create(getServiceAsyncClient(getDataLakeCredential(), "https://error.blob.core.windows.net")
            .setProperties(new DataLakeServiceProperties())).verifyError(Exception.class);
    }

    @ResourceLock("ServiceProperties")
    @Test
    public void getPropsMin() {
        assertAsyncResponseStatusCode(primaryDataLakeServiceAsyncClient.getPropertiesWithResponse(), 200);
    }

    @ResourceLock("ServiceProperties")
    @Test
    public void getPropsError() {
        StepVerifier
            .create(
                getServiceAsyncClient(getDataLakeCredential(), "https://error.blob.core.windows.net").getProperties())
            .verifyError(Exception.class);
    }

    @Test
    public void createFileSystemEncryptionScope() {
        FileSystemEncryptionScopeOptions encryptionScope
            = new FileSystemEncryptionScopeOptions().setDefaultEncryptionScope(ENCRYPTION_SCOPE_STRING)
                .setEncryptionScopeOverridePrevented(true);

        DataLakeFileSystemAsyncClient fsClient
            = getServiceClientBuilder(getDataLakeCredential(), primaryDataLakeServiceAsyncClient.getAccountUrl())
                .fileSystemEncryptionScopeOptions(encryptionScope)
                .buildAsyncClient()
                .getFileSystemAsyncClient(generateFileSystemName());

        StepVerifier.create(fsClient.create().then(fsClient.getProperties())).assertNext(p -> {
            assertEquals(ENCRYPTION_SCOPE_STRING, p.getEncryptionScope());
            assertTrue(p.isEncryptionScopeOverridePrevented());
        }).verifyComplete();
    }

    @Test
    public void listFileSystems() {
        StepVerifier
            .create(primaryDataLakeServiceAsyncClient.listFileSystems(new ListFileSystemsOptions().setPrefix(prefix)))
            .thenConsumeWhile(c -> {
                assertTrue(c.getName().startsWith(prefix));
                assertNotNull(c.getProperties().getLastModified());
                assertNotNull(c.getProperties().getETag());
                assertNotNull(c.getProperties().getLeaseStatus());
                assertNotNull(c.getProperties().getLeaseState());
                assertNull(c.getProperties().getLeaseDuration());
                assertNull(c.getProperties().getPublicAccess());
                assertFalse(c.getProperties().hasLegalHold());
                assertFalse(c.getProperties().hasImmutabilityPolicy());
                return true;
            })
            .verifyComplete();
    }

    @Test
    public void listFileSystemsMin() {
        StepVerifier.create(primaryDataLakeServiceAsyncClient.listFileSystems()).thenConsumeWhile(r -> {
            assertNotNull(r);
            return true;
        }).verifyComplete();
    }

    @Test
    public void listFileSystemsMarker() {
        Mono<List<FileSystemItem>> step = Mono
            .defer(() -> primaryDataLakeServiceAsyncClient.createFileSystem(generateFileSystemName()))
            .repeat(10)
            .then(
                Mono.just(primaryDataLakeServiceAsyncClient.listFileSystems().toStream().collect(Collectors.toList())));

        StepVerifier.create(step).assertNext(r -> {
            String firstFileSystemName = r.get(0).getName();
            String secondName = r.get(1).getName();
            assertTrue(firstFileSystemName.compareTo(secondName) < 0);
        }).verifyComplete();
    }

    @Test
    public void listFileSystemsDetails() {
        Map<String, String> metadata = Collections.singletonMap("foo", "bar");
        String fileSystemName = generateFileSystemName();

        StepVerifier
            .create(primaryDataLakeServiceAsyncClient.createFileSystemWithResponse(fileSystemName, metadata, null)
                .thenMany(primaryDataLakeServiceAsyncClient.listFileSystems(
                    new ListFileSystemsOptions().setDetails(new FileSystemListDetails().setRetrieveMetadata(true))
                        .setPrefix(fileSystemName))))
            .assertNext(r -> assertEquals(metadata, r.getMetadata()))
            .verifyComplete();
    }

    @Test
    public void listFileSystemsMaxResults() {
        String fileSystemName = generateFileSystemName();
        String fileSystemPrefix = fileSystemName.substring(0, Math.min(60, fileSystemName.length()));

        List<DataLakeFileSystemAsyncClient> fileSystems = new ArrayList<>();
        try {
            Flux<PagedResponse<FileSystemItem>> response
                = primaryDataLakeServiceAsyncClient.createFileSystem(fileSystemPrefix + 0).flatMap(r -> {
                    fileSystems.add(r);
                    return Mono.just(r);
                }).then(primaryDataLakeServiceAsyncClient.createFileSystem(fileSystemPrefix + 1)).flatMap(r -> {
                    fileSystems.add(r);
                    return Mono.just(r);
                }).then(primaryDataLakeServiceAsyncClient.createFileSystem(fileSystemPrefix + 2)).flatMap(r -> {
                    fileSystems.add(r);
                    return Mono.just(r);
                }).then(primaryDataLakeServiceAsyncClient.createFileSystem(fileSystemPrefix + 3)).flatMap(r -> {
                    fileSystems.add(r);
                    return Mono.just(r);
                }).then(primaryDataLakeServiceAsyncClient.createFileSystem(fileSystemPrefix + 4)).flatMap(r -> {
                    fileSystems.add(r);
                    return Mono.just(r);
                })
                    .thenMany(
                        primaryDataLakeServiceAsyncClient
                            .listFileSystems(
                                new ListFileSystemsOptions().setPrefix(fileSystemPrefix).setMaxResultsPerPage(3))
                            .byPage());

            StepVerifier.create(response)
                .assertNext(r -> assertEquals(3, r.getValue().size()))
                .expectNextCount(1)
                .verifyComplete();
        } finally {
            fileSystems.forEach(r -> r.delete().block());
        }
    }

    @Test
    public void listFileSystemsMaxResultsByPage() {
        String fileSystemName = generateFileSystemName();
        String fileSystemPrefix = fileSystemName.substring(0, Math.min(60, fileSystemName.length()));

        List<DataLakeFileSystemAsyncClient> fileSystems = new ArrayList<>();
        try {
            Flux<PagedResponse<FileSystemItem>> response
                = primaryDataLakeServiceAsyncClient.createFileSystem(fileSystemPrefix + 0).flatMap(r -> {
                    fileSystems.add(r);
                    return Mono.just(r);
                }).then(primaryDataLakeServiceAsyncClient.createFileSystem(fileSystemPrefix + 1)).flatMap(r -> {
                    fileSystems.add(r);
                    return Mono.just(r);
                }).then(primaryDataLakeServiceAsyncClient.createFileSystem(fileSystemPrefix + 2)).flatMap(r -> {
                    fileSystems.add(r);
                    return Mono.just(r);
                }).then(primaryDataLakeServiceAsyncClient.createFileSystem(fileSystemPrefix + 3)).flatMap(r -> {
                    fileSystems.add(r);
                    return Mono.just(r);
                }).then(primaryDataLakeServiceAsyncClient.createFileSystem(fileSystemPrefix + 4)).flatMap(r -> {
                    fileSystems.add(r);
                    return Mono.just(r);
                })
                    .thenMany(primaryDataLakeServiceAsyncClient
                        .listFileSystems(
                            new ListFileSystemsOptions().setPrefix(fileSystemPrefix).setMaxResultsPerPage(3))
                        .byPage(3));

            StepVerifier.create(response).thenConsumeWhile(r -> {
                assertTrue(r.getValue().size() <= 3);
                return true;
            }).verifyComplete();
        } finally {
            fileSystems.forEach(r -> r.delete().block());
        }
    }

    @ResourceLock("ServiceProperties")
    @RequiredServiceVersion(clazz = DataLakeServiceVersion.class, min = "2020-10-02")
    @Test
    public void listSystemFileSystems() {
        //todo isbr remove blocking
        DataLakeAnalyticsLogging logging = new DataLakeAnalyticsLogging().setRead(true)
            .setVersion("1.0")
            .setRetentionPolicy(new DataLakeRetentionPolicy().setDays(5).setEnabled(true));
        DataLakeServiceProperties serviceProps = new DataLakeServiceProperties().setLogging(logging);

        // Ensure $logs container exists. These will be reverted in test cleanup
        primaryDataLakeServiceAsyncClient.setPropertiesWithResponse(serviceProps).block();

        // allow the service properties to take effect
        waitUntilPredicate(1000, 30, () -> {
            DataLakeServiceProperties properties = primaryDataLakeServiceAsyncClient.getProperties().block();

            if (properties == null || properties.getLogging() == null) {
                return false;
            }

            DataLakeAnalyticsLogging analyticsLogging = properties.getLogging();
            return Objects.equals(analyticsLogging.isRead(), logging.isRead())
                && Objects.equals(analyticsLogging.getVersion(), logging.getVersion())
                && Objects.equals(analyticsLogging.getRetentionPolicy().getDays(),
                    logging.getRetentionPolicy().getDays())
                && Objects.equals(analyticsLogging.getRetentionPolicy().isEnabled(),
                    logging.getRetentionPolicy().isEnabled());
        });

        List<FileSystemItem> fileSystems = primaryDataLakeServiceAsyncClient
            .listFileSystems(
                new ListFileSystemsOptions().setDetails(new FileSystemListDetails().setRetrieveSystemFileSystems(true)))
            .toStream()
            .collect(Collectors.toList());

        assertTrue(
            fileSystems.stream().anyMatch(item -> BlobContainerClient.LOG_CONTAINER_NAME.equals(item.getName())));
    }

    @Test
    public void listFileSystemsEncryptionScope() {
        //todo isbr remove blocking
        FileSystemEncryptionScopeOptions encryptionScope
            = new FileSystemEncryptionScopeOptions().setDefaultEncryptionScope(ENCRYPTION_SCOPE_STRING)
                .setEncryptionScopeOverridePrevented(true);

        DataLakeServiceAsyncClient serviceClient
            = getServiceClientBuilder(getDataLakeCredential(), primaryDataLakeServiceAsyncClient.getAccountUrl())
                .fileSystemEncryptionScopeOptions(encryptionScope)
                .buildAsyncClient();
        DataLakeFileSystemAsyncClient fsClient = serviceClient.getFileSystemAsyncClient(generateFileSystemName());

        fsClient.create().block();

        // grab the FileSystemItem that matches the name of the file system with the encryption scope
        FileSystemItemProperties properties = serviceClient.listFileSystems()
            .toStream()
            .filter(item -> Objects.equals(item.getName(), fsClient.getFileSystemName()))
            .findFirst()
            .orElseThrow(
                () -> new RuntimeException("Expected to find file system with name " + fsClient.getFileSystemName()))
            .getProperties();

        assertEquals(ENCRYPTION_SCOPE_STRING, properties.getEncryptionScope());
        assertTrue(properties.isEncryptionScopeOverridePrevented());
    }

    @Test
    public void getUserDelegationKey() {
        OffsetDateTime start = OffsetDateTime.now();
        OffsetDateTime expiry = start.plusDays(1);

        StepVerifier.create(getOAuthServiceAsyncClient().getUserDelegationKeyWithResponse(start, expiry))
            .assertNext(r -> {
                assertEquals(200, r.getStatusCode());
                assertNotNull(r.getValue().getSignedObjectId());
                assertNotNull(r.getValue().getSignedTenantId());
                assertNotNull(r.getValue().getSignedStart());
                assertNotNull(r.getValue().getSignedExpiry());
                assertNotNull(r.getValue().getSignedService());
                assertNotNull(r.getValue().getSignedVersion());
                assertNotNull(r.getValue().getValue());
            })
            .verifyComplete();
    }

    @Test
    public void getUserDelegationKeyMin() {
        assertAsyncResponseStatusCode(
            getOAuthServiceAsyncClient().getUserDelegationKeyWithResponse(null, OffsetDateTime.now().plusDays(1)), 200);
    }

    @ParameterizedTest
    @MethodSource("getUserDelegationKeyErrorSupplier")
    public void getUserDelegationKeyError(OffsetDateTime start, OffsetDateTime expiry,
        Class<? extends Throwable> exception) {
        StepVerifier.create(getOAuthServiceAsyncClient().getUserDelegationKey(start, expiry)).verifyError(exception);
    }

    private static Stream<Arguments> getUserDelegationKeyErrorSupplier() {
        return Stream.of(
            // start | expiry | exception
            Arguments.of(null, null, NullPointerException.class),
            Arguments.of(OffsetDateTime.now(), OffsetDateTime.now().minusDays(1), IllegalArgumentException.class));
    }

    @Test
    public void builderBearerTokenValidation() {
        // Technically no additional checks need to be added to datalake builder since the corresponding blob builder fails
        String endpoint = BlobUrlParts.parse(primaryDataLakeServiceAsyncClient.getAccountUrl())
            .setScheme("http")
            .toUrl()
            .toString();

        assertThrows(IllegalArgumentException.class,
            () -> new DataLakeServiceClientBuilder().credential(new DefaultAzureCredentialBuilder().build())
                .endpoint(endpoint)
                .buildAsyncClient());
    }

    // This tests the policy is in the right place because if it were added per retry, it would be after the credentials
    // and auth would fail because we changed a signed header.
    @Test
    public void perCallPolicy() {
        DataLakeServiceAsyncClient serviceClient
            = getServiceClientBuilder(getDataLakeCredential(), primaryDataLakeServiceAsyncClient.getAccountUrl())
                .addPolicy(getPerCallVersionPolicy())
                .buildAsyncClient();

        StepVerifier.create(serviceClient.createFileSystemWithResponse(generateFileSystemName(), null, null))
            .assertNext(r -> assertEquals("2019-02-02", r.getHeaders().getValue(X_MS_VERSION)))
            .verifyComplete();
    }

    @RequiredServiceVersion(clazz = DataLakeServiceVersion.class, min = "2019-12-12")
    @Test
    public void restoreFileSystem() {
        DataLakeFileSystemAsyncClient cc1
            = primaryDataLakeServiceAsyncClient.getFileSystemAsyncClient(generateFileSystemName());
        String blobName = generatePathName();

        Mono<List<PathItem>> blobContainerItemMono = cc1.create()
            .then(cc1.getFileAsyncClient(blobName).upload(DATA.getDefaultFlux(), new ParallelTransferOptions()))
            .then(cc1.delete())
            .then(primaryDataLakeServiceAsyncClient
                .listFileSystems(new ListFileSystemsOptions().setPrefix(cc1.getFileSystemName())
                    .setDetails(new FileSystemListDetails().setRetrieveDeleted(true)))
                .next())
            .flatMap(blobContainerItem -> runAfterFileSystemDeleteCompletes(primaryDataLakeServiceAsyncClient
                .undeleteFileSystem(blobContainerItem.getName(), blobContainerItem.getVersion())))
            .flatMap(restoredContainerClient -> restoredContainerClient.listPaths().collectList());

        StepVerifier.create(blobContainerItemMono).assertNext(pathItems -> {
            assertEquals(1, pathItems.size());
            assertEquals(blobName, pathItems.get(0).getName());
        }).verifyComplete();
    }

    @RequiredServiceVersion(clazz = DataLakeServiceVersion.class, min = "2019-12-12")
    @Test
    public void restoreFileSystemWithResponse() {
        DataLakeFileSystemAsyncClient cc1
            = primaryDataLakeServiceAsyncClient.getFileSystemAsyncClient(generateFileSystemName());

        Mono<Response<DataLakeFileSystemAsyncClient>> blobContainerItemMono = cc1.create()
            .then(
                cc1.getFileAsyncClient(generatePathName()).upload(DATA.getDefaultFlux(), new ParallelTransferOptions()))
            .then(cc1.delete())
            .then(primaryDataLakeServiceAsyncClient
                .listFileSystems(new ListFileSystemsOptions().setPrefix(cc1.getFileSystemName())
                    .setDetails(new FileSystemListDetails().setRetrieveDeleted(true)))
                .next())
            .flatMap(blobContainerItem -> runAfterFileSystemDeleteCompletes(
                primaryDataLakeServiceAsyncClient.undeleteFileSystemWithResponse(
                    new FileSystemUndeleteOptions(blobContainerItem.getName(), blobContainerItem.getVersion()))));

        StepVerifier.create(blobContainerItemMono).assertNext(response -> {
            assertNotNull(response);
            assertEquals(201, response.getStatusCode());
            assertNotNull(response.getValue());
            assertEquals(cc1.getFileSystemName(), response.getValue().getFileSystemName());
        }).verifyComplete();
    }

    @Test
    public void restoreFileSystemError() {
        StepVerifier
            .create(primaryDataLakeServiceAsyncClient.undeleteFileSystem(generateFileSystemName(), "01D60F8BB59A4652"))
            .verifyError(DataLakeStorageException.class);
    }

    @SuppressWarnings("deprecation")
    @RequiredServiceVersion(clazz = DataLakeServiceVersion.class, min = "2019-12-12")
    @Test
    public void restoreFileSystemIntoExistingFileSystemError() {
        DataLakeFileSystemAsyncClient cc1
            = primaryDataLakeServiceAsyncClient.getFileSystemAsyncClient(generateFileSystemName());

        Mono<Response<DataLakeFileSystemAsyncClient>> blobContainerItemMono = cc1.create()
            .then(cc1.getFileAsyncClient(generatePathName())
                .upload(DATA.getDefaultBinaryData(), new ParallelTransferOptions()))
            .then(cc1.delete())
            .then(Mono.zip(
                primaryDataLakeServiceAsyncClient
                    .listFileSystems(new ListFileSystemsOptions().setPrefix(cc1.getFileSystemName())
                        .setDetails(new FileSystemListDetails().setRetrieveDeleted(true)))
                    .next(),
                primaryDataLakeServiceAsyncClient.createFileSystem(generateFileSystemName())))
            .flatMap(tuple -> runAfterFileSystemDeleteCompletes(
                primaryDataLakeServiceAsyncClient.undeleteFileSystemWithResponse(
                    new FileSystemUndeleteOptions(tuple.getT1().getName(), tuple.getT1().getVersion())
                        .setDestinationFileSystemName(tuple.getT2().getFileSystemName()))));

        StepVerifier.create(blobContainerItemMono).verifyError(DataLakeStorageException.class);
    }

    @Test
    public void setConnectionStringOnServiceClientBuilder() {
        String connectionString = ENVIRONMENT.getPrimaryAccount().getConnectionString();
        DataLakeServiceClientBuilder serviceClientBuilder
            = getServiceClientBuilder(getDataLakeCredential(), primaryDataLakeServiceAsyncClient.getAccountUrl());

        serviceClientBuilder.connectionString(connectionString);

        assertDoesNotThrow(serviceClientBuilder::buildAsyncClient);
    }

    @Test
    public void setConnectionStringWithSasOnServiceClientBuilder() {
        AccountSasService service = new AccountSasService().setBlobAccess(true);
        AccountSasResourceType resourceType
            = new AccountSasResourceType().setContainer(true).setService(true).setObject(true);
        AccountSasPermission permissions = new AccountSasPermission().setReadPermission(true);

        String sas = primaryDataLakeServiceAsyncClient.generateAccountSas(
            new AccountSasSignatureValues(testResourceNamer.now().plusDays(1), permissions, service, resourceType));

        String connectionString = String.format("BlobEndpoint=%s;SharedAccessSignature=%s;",
            ENVIRONMENT.getPrimaryAccount().getBlobEndpoint(), "?" + sas);

        DataLakeServiceClientBuilder serviceClientBuilder
            = getServiceClientBuilder(getDataLakeCredential(), primaryDataLakeServiceAsyncClient.getAccountUrl());

        serviceClientBuilder.connectionString(connectionString);

        assertDoesNotThrow(serviceClientBuilder::buildAsyncClient);
    }

    @Test
    public void defaultAudience() {
        DataLakeServiceAsyncClient aadServiceClient = getOAuthServiceClientBuilder().audience(null) // should default to "https://storage.azure.com/"
            .buildAsyncClient();

        StepVerifier.create(aadServiceClient.getProperties()).assertNext(Assertions::assertNotNull).verifyComplete();
    }

    @Test
    public void storageAccountAudience() {
        DataLakeServiceAsyncClient aadServiceClient = getOAuthServiceClientBuilder()
            .audience(DataLakeAudience
                .createDataLakeServiceAccountAudience(primaryDataLakeServiceAsyncClient.getAccountName()))
            .buildAsyncClient();

        StepVerifier.create(aadServiceClient.getProperties()).assertNext(Assertions::assertNotNull).verifyComplete();
    }

    @RequiredServiceVersion(clazz = DataLakeServiceVersion.class, min = "2024-08-04")
    @LiveOnly
    @Test
    /* This test tests if the bearer challenge is working properly. A bad audience is passed in, the service returns
    the default audience, and the request gets retried with this default audience, making the call function as expected.
     */
    public void audienceErrorBearerChallengeRetry() {
        DataLakeServiceAsyncClient aadServiceClient = getOAuthServiceClientBuilder()
            .audience(DataLakeAudience.createDataLakeServiceAccountAudience("badAudience"))
            .buildAsyncClient();

        StepVerifier.create(aadServiceClient.getProperties()).assertNext(Assertions::assertNotNull).verifyComplete();
    }

    @Test
    public void audienceFromString() {
        String url = String.format("https://%s.blob.core.windows.net/", dataLakeFileSystemAsyncClient.getAccountName());
        DataLakeAudience audience = DataLakeAudience.fromString(url);

        DataLakeServiceAsyncClient aadServiceClient
            = getOAuthServiceClientBuilder().audience(audience).buildAsyncClient();

        StepVerifier.create(aadServiceClient.getProperties()).assertNext(Assertions::assertNotNull).verifyComplete();
    }

    private DataLakeServiceAsyncClient getPriorityServiceAsyncClient(Integer requestPriority) {
        observedRequests = new CopyOnWriteArrayList<>();
        return getServiceClientBuilder(ENVIRONMENT.getDataLakeAccount()).defaultRequestPriority(requestPriority)
            .httpClient(new WireTapHttpClient(getHttpClient(), observedRequests::add))
            .buildAsyncClient();
    }

    private DataLakeFileSystemAsyncClient createFileSystem(DataLakeServiceAsyncClient service) {
        DataLakeFileSystemAsyncClient fileSystem = service.getFileSystemAsyncClient(generateFileSystemName());
        StepVerifier.create(fileSystem.create()).verifyComplete();
        return fileSystem;
    }

    @ParameterizedTest
    @MethodSource("requestPrioritySupplier")
    public void defaultRequestPrioritySingleRequestOperations(Integer requestPriority) {
        DataLakeServiceAsyncClient service = getPriorityServiceAsyncClient(requestPriority);
        DataLakeFileSystemAsyncClient fileSystem = createFileSystem(service);
        DataLakeFileAsyncClient file = fileSystem.getFileAsyncClient(generatePathName());

        // DFS endpoint.
        StepVerifier.create(file.createWithResponse(new DataLakePathCreateOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(file.getAccessControlWithResponse(false, null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        // Blob endpoint.
        StepVerifier.create(file.getPropertiesWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(fileSystem.getPropertiesWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(service.getPropertiesWithResponse())
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        DataLakeLeaseAsyncClient lease = createLeaseAsyncClient(file, testResourceNamer.randomUuid());
        StepVerifier.create(lease.acquireLeaseWithResponse(15, null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(lease.releaseLeaseWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        assertRequestPriorities(observedRequests, requestPriority, 8);
    }

    @ParameterizedTest
    @MethodSource("requestPrioritySupplier")
    public void defaultRequestPriorityMultiRequestOperations(Integer requestPriority) throws IOException {
        DataLakeServiceAsyncClient service = getPriorityServiceAsyncClient(requestPriority);
        DataLakeFileSystemAsyncClient fileSystem = createFileSystem(service);
        DataLakeDirectoryAsyncClient directory = fileSystem.getDirectoryAsyncClient(generatePathName());
        DataLakeFileAsyncClient file = directory.getFileAsyncClient(generatePathName());
        int dataSize = 4 * Constants.KB;
        byte[] data = getRandomByteArray(dataSize);
        byte[] appendData = getRandomByteArray(Constants.KB);

        StepVerifier.create(directory.create()).expectNextCount(1).verifyComplete();

        // Partitioned upload: create, appends, and flush.
        StepVerifier
            .create(file.uploadWithResponse(new FileParallelUploadOptions(BinaryData.fromBytes(data))
                .setParallelTransferOptions(new ParallelTransferOptions().setBlockSizeLong((long) Constants.KB)
                    .setMaxSingleUploadSizeLong((long) Constants.KB)
                    .setMaxConcurrency(1))))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        // Explicit append and flush.
        StepVerifier
            .create(
                file.appendWithResponse(BinaryData.fromBytes(appendData), dataSize, new DataLakeFileAppendOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(file.flushWithResponse(dataSize + appendData.length, new DataLakeFileFlushOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        // Partitioned read with multiple ranged GETs.
        Path readPath = Files.createTempFile(generatePathName(), ".tmp");
        Files.delete(readPath);
        try {
            StepVerifier
                .create(
                    file.readToFileWithResponse(new ReadToFileOptions(readPath.toString()).setRangeGetContentMd5(false)
                        .setParallelTransferOptions(
                            new ParallelTransferOptions().setBlockSizeLong((long) Constants.KB).setMaxConcurrency(1))))
                .assertNext(response -> assertResponsePriority(response, requestPriority))
                .verifyComplete();

            assertArrayEquals(concat(data, appendData), Files.readAllBytes(readPath));
        } finally {
            Files.deleteIfExists(readPath);
        }

        // Paging.
        List<PathItem> paths = new ArrayList<>();
        StepVerifier.create(fileSystem.listPaths(new ListPathsOptions().setRecursive(true).setMaxResults(1)).byPage())
            .thenConsumeWhile(page -> {
                paths.addAll(page.getValue());
                assertResponsePriority(page, requestPriority);
                return true;
            })
            .verifyComplete();

        // Recursive access control in batches, which sends one request per batch.
        StepVerifier.create(directory.createSubdirectory(generatePathName())).expectNextCount(1).verifyComplete();
        StepVerifier.create(directory.createFile(generatePathName())).expectNextCount(1).verifyComplete();
        StepVerifier.create(directory.setAccessControlRecursiveWithResponse(
            new PathSetAccessControlRecursiveOptions(ACCESS_CONTROL_LIST).setBatchSize(1))).assertNext(response -> {
                assertEquals(2, response.getValue().getCounters().getChangedDirectoriesCount());
                assertEquals(2, response.getValue().getCounters().getChangedFilesCount());
                assertEquals(0, response.getValue().getCounters().getFailedChangesCount());
            }).verifyComplete();

        assertEquals(2, paths.size());
        // Upload: create, 4 appends, and flush; append and flush; read: 5 ranged GETs; list: 2 pages; recursive ACL
        // batches.
        assertRequestPriorities(observedRequests, requestPriority, 18);
    }

    @ParameterizedTest
    @MethodSource("requestPrioritySupplier")
    public void defaultRequestPriorityInheritedByDerivedClients(Integer requestPriority) {
        DataLakeServiceAsyncClient service = getPriorityServiceAsyncClient(requestPriority);
        DataLakeFileSystemAsyncClient fileSystem = createFileSystem(service);

        DataLakeDirectoryAsyncClient directory = fileSystem.getDirectoryAsyncClient(generatePathName());
        DataLakeDirectoryAsyncClient subdirectory = directory.getSubdirectoryAsyncClient(generatePathName());
        DataLakeFileAsyncClient file = subdirectory.getFileAsyncClient(generatePathName());
        DataLakeFileAsyncClient rootFile = fileSystem.getFileAsyncClient(generatePathName());

        StepVerifier.create(directory.createWithResponse(new DataLakePathCreateOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(subdirectory.createWithResponse(new DataLakePathCreateOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(file.createWithResponse(new DataLakePathCreateOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(rootFile.createWithResponse(new DataLakePathCreateOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier
            .create(service.getFileSystemAsyncClient(fileSystem.getFileSystemName()).getPropertiesWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        String destinationPath = directory.getDirectoryPath() + "/" + generatePathName();
        StepVerifier
            .create(file.renameWithResponse(null, destinationPath, null, null)
                .flatMap(response -> response.getValue()
                    .getPropertiesWithResponse(null)
                    .doOnNext(properties -> assertResponsePriority(properties, requestPriority))
                    .then(response.getValue().getAccessControlWithResponse(false, null))))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        assertRequestPriorities(observedRequests, requestPriority, 9);
    }
}
