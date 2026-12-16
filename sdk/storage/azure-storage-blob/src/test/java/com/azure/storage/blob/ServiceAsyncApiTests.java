// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.rest.PagedResponse;
import com.azure.core.http.rest.Response;
import com.azure.core.test.TestMode;
import com.azure.core.test.http.NoOpHttpClient;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Context;
import com.azure.core.util.paging.ContinuablePage;
import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.storage.blob.models.BlobAnalyticsLogging;
import com.azure.storage.blob.models.BlobAudience;
import com.azure.storage.blob.models.BlobContainerItem;
import com.azure.storage.blob.models.BlobContainerListDetails;
import com.azure.storage.blob.models.BlobCorsRule;
import com.azure.storage.blob.models.BlobErrorCode;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.BlobMetrics;
import com.azure.storage.blob.models.BlobRetentionPolicy;
import com.azure.storage.blob.models.BlobServiceProperties;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.models.BlockBlobItem;
import com.azure.storage.blob.models.CustomerProvidedKey;
import com.azure.storage.blob.models.GeoReplicationStatus;
import com.azure.storage.blob.models.ListBlobContainersOptions;
import com.azure.storage.blob.models.ListBlobsOptions;
import com.azure.storage.blob.models.ParallelTransferOptions;
import com.azure.storage.blob.models.StaticWebsite;
import com.azure.storage.blob.models.StorageResponseSerializationFormat;
import com.azure.storage.blob.models.TaggedBlobItem;
import com.azure.storage.blob.options.AppendBlobCreateOptions;
import com.azure.storage.blob.options.BlobAcquireLeaseOptions;
import com.azure.storage.blob.options.BlobDownloadToFileOptions;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import com.azure.storage.blob.options.BlobReleaseLeaseOptions;
import com.azure.storage.blob.options.BlockBlobCommitBlockListOptions;
import com.azure.storage.blob.options.BlockBlobSimpleUploadOptions;
import com.azure.storage.blob.options.FindBlobsOptions;
import com.azure.storage.blob.options.PageBlobCreateOptions;
import com.azure.storage.blob.options.UndeleteBlobContainerOptions;
import com.azure.storage.blob.specialized.AppendBlobAsyncClient;
import com.azure.storage.blob.specialized.BlobLeaseAsyncClient;
import com.azure.storage.blob.specialized.BlockBlobAsyncClient;
import com.azure.storage.blob.specialized.PageBlobAsyncClient;
import com.azure.storage.blob.specialized.SpecializedBlobClientBuilder;
import com.azure.storage.common.implementation.Constants;
import com.azure.storage.common.policy.RequestRetryOptions;
import com.azure.storage.common.policy.RetryPolicyType;
import com.azure.storage.common.policy.ServiceTimeoutPolicy;
import com.azure.storage.common.sas.AccountSasPermission;
import com.azure.storage.common.sas.AccountSasResourceType;
import com.azure.storage.common.sas.AccountSasService;
import com.azure.storage.common.sas.AccountSasSignatureValues;
import com.azure.storage.common.test.shared.StorageCommonTestUtils;
import com.azure.storage.common.test.shared.extensions.LiveOnly;
import com.azure.storage.common.test.shared.extensions.PlaybackOnly;
import com.azure.storage.common.test.shared.extensions.RequiredServiceVersion;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ServiceAsyncApiTests extends BlobTestBase {
    private List<HttpRequest> observedRequests;

    private BlobServiceAsyncClient anonymousClient;
    private String tagKey;
    private String tagValue;

    @BeforeEach
    public void setup() {
        // We shouldn't be getting to the network layer anyway
        anonymousClient = new BlobServiceClientBuilder().endpoint(ENVIRONMENT.getPrimaryAccount().getBlobEndpoint())
            .httpClient(getHttpClient())
            .buildAsyncClient();

        tagKey = testResourceNamer.randomName(prefix, 20);
        tagValue = testResourceNamer.randomName(prefix, 20);
    }

    private Mono<Void> setInitialProperties() {
        return setInitialProperties(true);
    }

    private Mono<Void> setInitialProperties(boolean isStaticWebsite) {
        BlobRetentionPolicy disabled = new BlobRetentionPolicy().setEnabled(false);
        BlobServiceProperties properties = new BlobServiceProperties();
        if (isStaticWebsite) {
            properties.setStaticWebsite(new StaticWebsite().setEnabled(false));
        }
        properties.setDeleteRetentionPolicy(disabled)
            .setCors(null)
            .setHourMetrics(new BlobMetrics().setVersion("1.0").setEnabled(false).setRetentionPolicy(disabled))
            .setMinuteMetrics(new BlobMetrics().setVersion("1.0").setEnabled(false).setRetentionPolicy(disabled))
            .setLogging(new BlobAnalyticsLogging().setVersion("1.0").setRetentionPolicy(disabled))
            .setDefaultServiceVersion("2018-03-28");

        return primaryBlobServiceAsyncClient.setProperties(properties);
    }

    @Test
    public void listContainers() {
        StepVerifier
            .create(primaryBlobServiceAsyncClient.listBlobContainers(new ListBlobContainersOptions().setPrefix(prefix)))
            .thenConsumeWhile(c -> {
                assertTrue(c.getName().startsWith(prefix));
                assertNotNull(c.getProperties().getLastModified());
                assertNotNull(c.getProperties().getETag());
                assertNotNull(c.getProperties().getLeaseStatus());
                assertNotNull(c.getProperties().getLeaseState());
                assertNull(c.getProperties().getLeaseDuration());
                assertNull(c.getProperties().getPublicAccess());
                assertFalse(c.getProperties().isHasLegalHold());
                assertFalse(c.getProperties().isHasImmutabilityPolicy());
                assertFalse(c.getProperties().isEncryptionScopeOverridePrevented());
                assertNotNull(c.getProperties().getDefaultEncryptionScope());
                return true;
            })
            .verifyComplete();
    }

    @Test
    public void listContainersMin() {
        StepVerifier.create(primaryBlobServiceAsyncClient.listBlobContainers())
            .thenConsumeWhile(r -> true)
            .verifyComplete();
    }

    @Test
    public void listContainersMarker() {
        Flux<BlobContainerAsyncClient> createContainers = Flux.range(0, 10)
            .flatMap(i -> primaryBlobServiceAsyncClient.createBlobContainer(generateContainerName()));

        ListBlobContainersOptions options = new ListBlobContainersOptions().setMaxResultsPerPage(5);

        Flux<PagedResponse<BlobContainerItem>> pagedFlux
            = primaryBlobServiceAsyncClient.listBlobContainers(options).byPage();

        Mono<String> firstContainerNameMono = pagedFlux.next().flatMap(firstPage -> {
            String marker = firstPage.getContinuationToken();
            String firstContainerName = firstPage.getValue().get(0).getName();

            return primaryBlobServiceAsyncClient.listBlobContainers().byPage(marker).next().map(secondPage -> {
                assertTrue(firstContainerName.compareTo(secondPage.getValue().get(0).getName()) < 0);
                return firstContainerName;
            });
        });

        StepVerifier.create(createContainers.then(firstContainerNameMono)).expectNextCount(1).verifyComplete();
    }

    @Test
    public void listContainersDetails() {
        Map<String, String> metadata = new HashMap<>();
        metadata.put("foo", "bar");
        String containerName = generateContainerName();

        Flux<BlobContainerItem> response
            = primaryBlobServiceAsyncClient.createBlobContainerWithResponse(containerName, metadata, null, null)
                .flatMapMany(r -> {
                    ccAsync = r.getValue();
                    return primaryBlobServiceAsyncClient.listBlobContainers(new ListBlobContainersOptions()
                        .setDetails(new BlobContainerListDetails().setRetrieveMetadata(true))
                        .setPrefix(containerName));
                });

        StepVerifier.create(response).assertNext(r -> assertEquals(metadata, r.getMetadata())).verifyComplete();
    }

    @Test
    public void listContainersMaxResults() {
        int numContainers = 5;
        int pageResults = 3;
        String containerNamePrefix = generateContainerName();

        Mono<List<BlobContainerAsyncClient>> containersMono = Flux.range(0, numContainers)
            .flatMap(i -> primaryBlobServiceAsyncClient.createBlobContainer(containerNamePrefix + i))
            .collectList();

        StepVerifier
            .create(containersMono.flatMapMany(containers -> primaryBlobServiceAsyncClient
                .listBlobContainers(
                    new ListBlobContainersOptions().setPrefix(containerNamePrefix).setMaxResultsPerPage(pageResults))
                .byPage()))
            .assertNext(r -> assertEquals(pageResults, r.getValue().size()))
            .expectNextCount(1)
            .verifyComplete();
    }

    @Test
    public void listContainersMaxResultsByPage() {
        int numContainers = 5;
        int pageResults = 3;
        String containerNamePrefix = generateContainerName();

        Mono<List<BlobContainerAsyncClient>> containersMono = Flux.range(0, numContainers)
            .flatMap(i -> primaryBlobServiceAsyncClient.createBlobContainer(containerNamePrefix + i))
            .collectList();

        StepVerifier.create(containersMono.flatMapMany(containers -> primaryBlobServiceAsyncClient
            .listBlobContainers(new ListBlobContainersOptions().setPrefix(containerNamePrefix))
            .byPage(pageResults))).thenConsumeWhile(r -> {
                assertTrue(r.getValue().size() <= pageResults);
                return true;
            }).verifyComplete();
    }

    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @Test
    public void listDeleted() {
        int numContainers = 5;
        String containerNamePrefix = generateContainerName();

        Mono<List<BlobContainerAsyncClient>> containersMono = Flux.range(0, numContainers)
            .flatMap(i -> primaryBlobServiceAsyncClient.createBlobContainer(containerNamePrefix + i))
            .collectList();

        Flux<BlobContainerItem> response = containersMono.flatMapMany(containers -> Flux.fromIterable(containers)
            .flatMap(BlobContainerAsyncClient::delete)
            .thenMany(primaryBlobServiceAsyncClient
                .listBlobContainers(new ListBlobContainersOptions().setPrefix(containerNamePrefix)
                    .setDetails(new BlobContainerListDetails().setRetrieveDeleted(true)))));

        StepVerifier.create(response).thenConsumeWhile(r -> {
            assertTrue(r.isDeleted());
            return true;
        }).verifyComplete();

        StepVerifier
            .create(primaryBlobServiceAsyncClient
                .listBlobContainers(new ListBlobContainersOptions().setPrefix(containerNamePrefix)
                    .setDetails(new BlobContainerListDetails().setRetrieveDeleted(true)))
                .count())
            .assertNext(r -> assertEquals(numContainers, r))
            .verifyComplete();
    }

    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @Test
    public void listWithAllDetails() {
        int numContainers = 5;
        String containerNamePrefix = generateContainerName();

        Mono<List<BlobContainerAsyncClient>> containersMono = Flux.range(0, numContainers)
            .flatMap(i -> primaryBlobServiceAsyncClient.createBlobContainer(containerNamePrefix + i))
            .collectList();

        Flux<BlobContainerItem> response
            = containersMono.flatMapMany(containers -> Flux.fromIterable(containers)
                .flatMap(BlobContainerAsyncClient::delete)
                .thenMany(primaryBlobServiceAsyncClient.listBlobContainers(new ListBlobContainersOptions()
                    .setPrefix(containerNamePrefix)
                    .setDetails(new BlobContainerListDetails().setRetrieveDeleted(true).setRetrieveMetadata(true)))));

        StepVerifier.create(response).thenConsumeWhile(r -> {
            assertTrue(r.isDeleted());
            return true;
        }).verifyComplete();

        StepVerifier
            .create(primaryBlobServiceAsyncClient
                .listBlobContainers(new ListBlobContainersOptions().setPrefix(containerNamePrefix)
                    .setDetails(new BlobContainerListDetails().setRetrieveDeleted(true).setRetrieveMetadata(true)))
                .count())
            .assertNext(r -> assertEquals(numContainers, r))
            .verifyComplete();
    }

    @Test
    public void listContainersError() {
        StepVerifier
            .create(primaryBlobServiceAsyncClient.listBlobContainers().byPage("garbage continuation token").count())
            .verifyError(BlobStorageException.class);
    }

    @Test
    public void listContainersAnonymous() {
        StepVerifier.create(anonymousClient.listBlobContainers()).verifyError(IllegalStateException.class);
    }

    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2020-10-02")
    @Test
    @ResourceLock("ServiceProperties")
    public void listSystemContainers() {
        BlobRetentionPolicy retentionPolicy = new BlobRetentionPolicy().setDays(5).setEnabled(true);
        BlobAnalyticsLogging logging
            = new BlobAnalyticsLogging().setRead(true).setVersion("1.0").setRetentionPolicy(retentionPolicy);
        BlobServiceProperties serviceProps = new BlobServiceProperties().setLogging(logging);

        long delay = ENVIRONMENT.getTestMode() == TestMode.PLAYBACK ? 0L : 30000L;

        // Ensure $logs container exists. These will be reverted in test cleanup
        Flux<BlobContainerItem> response
            = setInitialProperties().then(primaryBlobServiceAsyncClient.setPropertiesWithResponse(serviceProps))
                .then(Mono.delay(Duration.ofMillis(delay)))
                .thenMany(primaryBlobServiceAsyncClient.listBlobContainers(new ListBlobContainersOptions()
                    .setDetails(new BlobContainerListDetails().setRetrieveSystemContainers(true))));

        StepVerifier.create(response)
            .recordWith(ArrayList::new)
            .thenConsumeWhile(x -> true)
            .consumeRecordedWith(r -> assertTrue(r.stream().anyMatch(c -> c.getName().equals("$logs"))))
            .verifyComplete();
    }

    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @Test
    public void findBlobsMin() {
        StepVerifier.create(primaryBlobServiceAsyncClient.findBlobsByTags("\"key\"='value'"))
            .thenConsumeWhile(r -> true)
            .verifyComplete();
    }

    @SuppressWarnings("deprecation")
    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2020-04-08")
    @Test
    public void findBlobsQuery() {
        long delay = ENVIRONMENT.getTestMode() == TestMode.PLAYBACK ? 0L : 10000L;

        Flux<TaggedBlobItem> response
            = primaryBlobServiceAsyncClient.createBlobContainer(generateContainerName()).flatMapMany(cc -> {
                BlobAsyncClient blobClient = cc.getBlobAsyncClient(generateBlobName());
                return blobClient
                    .uploadWithResponse(
                        new BlobParallelUploadOptions(DATA.getDefaultInputStream(), DATA.getDefaultDataSize())
                            .setTags(Collections.singletonMap("key", "value")))
                    .then(cc.getBlobAsyncClient(generateBlobName())
                        .uploadWithResponse(
                            new BlobParallelUploadOptions(DATA.getDefaultInputStream(), DATA.getDefaultDataSize())
                                .setTags(Collections.singletonMap("bar", "foo"))))
                    .then(cc.getBlobAsyncClient(generateBlobName()).upload(DATA.getDefaultFlux(), null))
                    .then(Mono.delay(Duration.ofMillis(delay)))
                    .thenMany(primaryBlobServiceAsyncClient.findBlobsByTags(
                        String.format("@container='%s' AND \"bar\"='foo'", cc.getBlobContainerName())));
            });

        StepVerifier.create(response).assertNext(r -> {
            assertEquals(1, r.getTags().size());
            assertEquals("foo", r.getTags().get("bar"));
        }).verifyComplete();
    }

    @SuppressWarnings("deprecation")
    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @Test
    public void findBlobsMarker() {
        Mono<BlobContainerAsyncClient> containerMono
            = primaryBlobServiceAsyncClient.createBlobContainer(generateContainerName());
        Map<String, String> tags = Collections.singletonMap(tagKey, tagValue);
        long delay = ENVIRONMENT.getTestMode() == TestMode.PLAYBACK ? 0L : 10000L;

        Flux<BlobContainerAsyncClient> response = containerMono.flatMapMany(cc -> {
            Flux<Response<BlockBlobItem>> upload = Flux.range(0, 10)
                .flatMap(i -> cc.getBlobAsyncClient(generateBlobName())
                    .uploadWithResponse(
                        new BlobParallelUploadOptions(DATA.getDefaultInputStream(), DATA.getDefaultDataSize())
                            .setTags(tags)));
            return upload.then(Mono.just(cc));
        })
            .flatMap(cc -> Mono.delay(Duration.ofMillis(delay))
                .then(primaryBlobServiceAsyncClient.findBlobsByTags(
                    new FindBlobsOptions(String.format("\"%s\"='%s'", tagKey, tagValue)).setMaxResultsPerPage(5), null,
                    Context.NONE).byPage().next())
                .flatMap(firstPage -> {
                    String marker = firstPage.getContinuationToken();
                    String firstBlobName = firstPage.getValue().get(0).getName();
                    return primaryBlobServiceAsyncClient.findBlobsByTags(
                        new FindBlobsOptions(String.format("\"%s\"='%s'", tagKey, tagValue)).setMaxResultsPerPage(5),
                        null, Context.NONE).byPage(marker).next().map(secondPage -> {
                            assertTrue(firstBlobName.compareTo(secondPage.getValue().get(0).getName()) < 0);
                            return cc;
                        });
                }));

        StepVerifier.create(response).expectNextCount(1).verifyComplete();
    }

    @SuppressWarnings("deprecation")
    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @Test
    public void findBlobsMaxResults() {
        int numBlobs = 7;
        int pageResults = 3;
        Map<String, String> tags = Collections.singletonMap(tagKey, tagValue);

        Flux<PagedResponse<TaggedBlobItem>> response
            = primaryBlobServiceAsyncClient.createBlobContainer(generateContainerName()).flatMapMany(cc -> {
                Flux<Response<BlockBlobItem>> upload = Flux.range(0, numBlobs)
                    .flatMap(i -> cc.getBlobAsyncClient(generateBlobName())
                        .uploadWithResponse(
                            new BlobParallelUploadOptions(DATA.getDefaultInputStream(), DATA.getDefaultDataSize())
                                .setTags(tags)));
                return upload.thenMany(primaryBlobServiceAsyncClient
                    .findBlobsByTags(new FindBlobsOptions(String.format("\"%s\"='%s'", tagKey, tagValue))
                        .setMaxResultsPerPage(pageResults), null, Context.NONE)
                    .byPage());
            });

        StepVerifier.create(response).thenConsumeWhile(r -> {
            assertTrue(r.getValue().size() <= pageResults);
            return true;
        }).verifyComplete();
    }

    @SuppressWarnings("deprecation")
    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @Test
    public void findBlobsMaxResultsByPage() {
        int numBlobs = 7;
        int pageResults = 3;
        Map<String, String> tags = Collections.singletonMap(tagKey, tagValue);

        Flux<PagedResponse<TaggedBlobItem>> response
            = primaryBlobServiceAsyncClient.createBlobContainer(generateContainerName()).flatMapMany(cc -> {
                Flux<Response<BlockBlobItem>> upload = Flux.range(0, numBlobs)
                    .flatMap(i -> cc.getBlobAsyncClient(generateBlobName())
                        .uploadWithResponse(
                            new BlobParallelUploadOptions(DATA.getDefaultInputStream(), DATA.getDefaultDataSize())
                                .setTags(tags)));
                return upload.thenMany(primaryBlobServiceAsyncClient
                    .findBlobsByTags(new FindBlobsOptions(String.format("\"%s\"='%s'", tagKey, tagValue)))
                    .byPage(pageResults));
            });

        StepVerifier.create(response).thenConsumeWhile(r -> {
            assertTrue(r.getValue().size() <= pageResults);
            return true;
        }).verifyComplete();
    }

    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @Test
    public void findBlobsByPageAsync() {
        BlobContainerAsyncClient containerAsyncClient
            = primaryBlobServiceAsyncClient.getBlobContainerAsyncClient(generateContainerName());
        Map<String, String> tags = Collections.singletonMap(tagKey, tagValue);
        long delay = ENVIRONMENT.getTestMode() == TestMode.PLAYBACK ? 0L : 10000L;

        Mono<Void> createContainer = containerAsyncClient.create();

        Flux<Response<BlockBlobItem>> upload = Flux.range(0, 15)
            .flatMap(i -> ccAsync.getBlobAsyncClient(generateBlobName())
                .uploadWithResponse(new BlobParallelUploadOptions(DATA.getDefaultInputStream()).setTags(tags)));

        String query = String.format("\"%s\"='%s'", tagKey, tagValue);
        FindBlobsOptions searchOptions = new FindBlobsOptions(query).setMaxResultsPerPage(12);

        Mono<List<TaggedBlobItem>> list = Mono.delay(Duration.ofMillis(delay))
            .then(primaryBlobServiceAsyncClient.findBlobsByTags(searchOptions)
                .byPage(10) // byPage should take precedence
                .take(1, true)
                .concatMapIterable(ContinuablePage::getElements)
                .collectList());

        Mono<List<TaggedBlobItem>> list2 = primaryBlobServiceAsyncClient.findBlobsByTags(searchOptions)
            .byPage() // since no number is specified, it should use the max number specified in options
            .take(1, true)
            .concatMapIterable(ContinuablePage::getElements)
            .collectList();

        StepVerifier.create(createContainer.thenMany(upload).then(list))
            .assertNext(r -> assertEquals(10, r.size()))
            .verifyComplete();

        StepVerifier.create(list2).assertNext(r -> assertEquals(12, r.size())).verifyComplete();
    }

    @Test
    public void findBlobsError() {
        StepVerifier.create(primaryBlobServiceAsyncClient.findBlobsByTags("garbageTag").byPage().count())
            .verifyError(BlobStorageException.class);
    }

    @Test
    public void findBlobsAnonymous() {
        // Invalid query, but the anonymous check will fail before hitting the wire
        StepVerifier.create(anonymousClient.findBlobsByTags("foo=bar")).verifyError(IllegalStateException.class);
    }

    // This test is the same as setGetProperties, but without static website enabled to avoid live test pipeline failures.
    @Test
    @ResourceLock("ServiceProperties")
    public void setGetPropertiesNoStaticWebsite() {
        BlobRetentionPolicy retentionPolicy = new BlobRetentionPolicy().setDays(5).setEnabled(true);
        BlobAnalyticsLogging logging
            = new BlobAnalyticsLogging().setRead(true).setVersion("1.0").setRetentionPolicy(retentionPolicy);
        List<BlobCorsRule> corsRules = new ArrayList<>();
        corsRules.add(new BlobCorsRule().setAllowedMethods("GET,PUT,HEAD")
            .setAllowedOrigins("*")
            .setAllowedHeaders("x-ms-version")
            .setExposedHeaders("x-ms-client-request-id")
            .setMaxAgeInSeconds(10));
        String defaultServiceVersion = "2016-05-31";
        BlobMetrics hourMetrics = new BlobMetrics().setEnabled(true)
            .setVersion("1.0")
            .setRetentionPolicy(retentionPolicy)
            .setIncludeApis(true);
        BlobMetrics minuteMetrics = new BlobMetrics().setEnabled(true)
            .setVersion("1.0")
            .setRetentionPolicy(retentionPolicy)
            .setIncludeApis(true);

        BlobServiceProperties sentProperties = new BlobServiceProperties().setLogging(logging)
            .setCors(corsRules)
            .setDefaultServiceVersion(defaultServiceVersion)
            .setMinuteMetrics(minuteMetrics)
            .setHourMetrics(hourMetrics)
            .setDeleteRetentionPolicy(retentionPolicy);

        StepVerifier.create(
            setInitialProperties(false).then(primaryBlobServiceAsyncClient.setPropertiesWithResponse(sentProperties)))
            .assertNext(r -> {
                assertNotNull(r.getHeaders().getValue(X_MS_REQUEST_ID));
                assertNotNull(r.getHeaders().getValue(X_MS_VERSION));
            })
            .verifyComplete();

        long delay = ENVIRONMENT.getTestMode() == TestMode.PLAYBACK ? 0L : 30000L;

        Mono<BlobServiceProperties> response
            = Mono.delay(Duration.ofMillis(delay)).then(primaryBlobServiceAsyncClient.getProperties());

        StepVerifier.create(response).assertNext(r -> validatePropsSet(sentProperties, r, false)).verifyComplete();
    }

    @Test
    @ResourceLock("ServiceProperties")
    @PlaybackOnly
    public void setGetProperties() {
        BlobRetentionPolicy retentionPolicy = new BlobRetentionPolicy().setDays(5).setEnabled(true);
        BlobAnalyticsLogging logging
            = new BlobAnalyticsLogging().setRead(true).setVersion("1.0").setRetentionPolicy(retentionPolicy);
        List<BlobCorsRule> corsRules = new ArrayList<>();
        corsRules.add(new BlobCorsRule().setAllowedMethods("GET,PUT,HEAD")
            .setAllowedOrigins("*")
            .setAllowedHeaders("x-ms-version")
            .setExposedHeaders("x-ms-client-request-id")
            .setMaxAgeInSeconds(10));
        String defaultServiceVersion = "2016-05-31";
        BlobMetrics hourMetrics = new BlobMetrics().setEnabled(true)
            .setVersion("1.0")
            .setRetentionPolicy(retentionPolicy)
            .setIncludeApis(true);
        BlobMetrics minuteMetrics = new BlobMetrics().setEnabled(true)
            .setVersion("1.0")
            .setRetentionPolicy(retentionPolicy)
            .setIncludeApis(true);
        StaticWebsite website = new StaticWebsite().setEnabled(true)
            .setIndexDocument("myIndex.html")
            .setErrorDocument404Path("custom/error/path.html");

        BlobServiceProperties sentProperties = new BlobServiceProperties().setLogging(logging)
            .setCors(corsRules)
            .setDefaultServiceVersion(defaultServiceVersion)
            .setMinuteMetrics(minuteMetrics)
            .setHourMetrics(hourMetrics)
            .setDeleteRetentionPolicy(retentionPolicy)
            .setStaticWebsite(website);

        StepVerifier
            .create(
                setInitialProperties().then(primaryBlobServiceAsyncClient.setPropertiesWithResponse(sentProperties)))
            .assertNext(r -> {
                assertNotNull(r.getHeaders().getValue(X_MS_REQUEST_ID));
                assertNotNull(r.getHeaders().getValue(X_MS_VERSION));
            })
            .verifyComplete();

        long delay = ENVIRONMENT.getTestMode() == TestMode.PLAYBACK ? 0L : 30000L;

        Mono<BlobServiceProperties> response
            = Mono.delay(Duration.ofMillis(delay)).then(primaryBlobServiceAsyncClient.getProperties());

        StepVerifier.create(response).assertNext(r -> validatePropsSet(sentProperties, r)).verifyComplete();
    }

    // In java, we don't have support from the validator for checking the bounds on days. The service will catch these.
    // This test is the same as setPropsMin, but without static website enabled to avoid live test pipeline failures.
    @Test
    @ResourceLock("ServiceProperties")
    public void setPropsMinNoStaticWebsite() {
        BlobRetentionPolicy retentionPolicy = new BlobRetentionPolicy().setDays(5).setEnabled(true);
        BlobAnalyticsLogging logging
            = new BlobAnalyticsLogging().setRead(true).setVersion("1.0").setRetentionPolicy(retentionPolicy);
        List<BlobCorsRule> corsRules = new ArrayList<>();
        corsRules.add(new BlobCorsRule().setAllowedMethods("GET,PUT,HEAD")
            .setAllowedOrigins("*")
            .setAllowedHeaders("x-ms-version")
            .setExposedHeaders("x-ms-client-request-id")
            .setMaxAgeInSeconds(10));
        String defaultServiceVersion = "2016-05-31";
        BlobMetrics hourMetrics = new BlobMetrics().setEnabled(true)
            .setVersion("1.0")
            .setRetentionPolicy(retentionPolicy)
            .setIncludeApis(true);
        BlobMetrics minuteMetrics = new BlobMetrics().setEnabled(true)
            .setVersion("1.0")
            .setRetentionPolicy(retentionPolicy)
            .setIncludeApis(true);

        BlobServiceProperties sentProperties = new BlobServiceProperties().setLogging(logging)
            .setCors(corsRules)
            .setDefaultServiceVersion(defaultServiceVersion)
            .setMinuteMetrics(minuteMetrics)
            .setHourMetrics(hourMetrics)
            .setDeleteRetentionPolicy(retentionPolicy);
        Mono<Response<Void>> response
            = setInitialProperties(false).then(primaryBlobServiceAsyncClient.setPropertiesWithResponse(sentProperties));

        assertAsyncResponseStatusCode(response, 202);
    }

    // In java, we don't have support from the validator for checking the bounds on days. The service will catch these.
    @Test
    @ResourceLock("ServiceProperties")
    @PlaybackOnly
    public void setPropsMin() {
        BlobRetentionPolicy retentionPolicy = new BlobRetentionPolicy().setDays(5).setEnabled(true);
        BlobAnalyticsLogging logging
            = new BlobAnalyticsLogging().setRead(true).setVersion("1.0").setRetentionPolicy(retentionPolicy);
        List<BlobCorsRule> corsRules = new ArrayList<>();
        corsRules.add(new BlobCorsRule().setAllowedMethods("GET,PUT,HEAD")
            .setAllowedOrigins("*")
            .setAllowedHeaders("x-ms-version")
            .setExposedHeaders("x-ms-client-request-id")
            .setMaxAgeInSeconds(10));
        String defaultServiceVersion = "2016-05-31";
        BlobMetrics hourMetrics = new BlobMetrics().setEnabled(true)
            .setVersion("1.0")
            .setRetentionPolicy(retentionPolicy)
            .setIncludeApis(true);
        BlobMetrics minuteMetrics = new BlobMetrics().setEnabled(true)
            .setVersion("1.0")
            .setRetentionPolicy(retentionPolicy)
            .setIncludeApis(true);
        StaticWebsite website = new StaticWebsite().setEnabled(true)
            .setIndexDocument("myIndex.html")
            .setErrorDocument404Path("custom/error/path.html");

        BlobServiceProperties sentProperties = new BlobServiceProperties().setLogging(logging)
            .setCors(corsRules)
            .setDefaultServiceVersion(defaultServiceVersion)
            .setMinuteMetrics(minuteMetrics)
            .setHourMetrics(hourMetrics)
            .setDeleteRetentionPolicy(retentionPolicy)
            .setStaticWebsite(website);

        Mono<Response<Void>> response
            = setInitialProperties().then(primaryBlobServiceAsyncClient.setPropertiesWithResponse(sentProperties));

        assertAsyncResponseStatusCode(response, 202);
    }

    @Test
    @ResourceLock("ServiceProperties")
    public void setPropsCorsCheck() {
        // Some properties are not set and this test validates that they are not null when sent to the service
        BlobCorsRule rule = new BlobCorsRule().setAllowedOrigins("microsoft.com")
            .setMaxAgeInSeconds(60)
            .setAllowedMethods("GET")
            .setAllowedHeaders("x-ms-version");

        Mono<Response<Void>> response
            = setInitialProperties().then(primaryBlobServiceAsyncClient.getProperties()).flatMap(r -> {
                r.setCors(Collections.singletonList(rule));
                return primaryBlobServiceAsyncClient.setPropertiesWithResponse(r);
            });

        assertAsyncResponseStatusCode(response, 202);
    }

    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @Test
    @ResourceLock("ServiceProperties")
    @PlaybackOnly
    public void setPropsStaticWebsite() {
        String errorDocument404Path = "error/404.html";
        String defaultIndexDocumentPath = "index.html";

        Mono<Response<Void>> response
            = setInitialProperties().then(primaryBlobServiceAsyncClient.getProperties()).flatMap(r -> {
                r.setStaticWebsite(new StaticWebsite().setEnabled(true)
                    .setErrorDocument404Path(errorDocument404Path)
                    .setDefaultIndexDocumentPath(defaultIndexDocumentPath));
                return primaryBlobServiceAsyncClient.setPropertiesWithResponse(r);
            });

        assertAsyncResponseStatusCode(response, 202);

        Mono<BlobServiceProperties> response2 = primaryBlobServiceAsyncClient.getProperties();

        StepVerifier.create(response2).assertNext(r -> {
            assertTrue(r.getStaticWebsite().isEnabled());
            assertEquals(errorDocument404Path, r.getStaticWebsite().getErrorDocument404Path());
            assertEquals(defaultIndexDocumentPath, r.getStaticWebsite().getDefaultIndexDocumentPath());
        }).verifyComplete();
    }

    @Test
    @ResourceLock("ServiceProperties")
    public void setPropsError() {
        StepVerifier
            .create(getServiceAsyncClient(ENVIRONMENT.getPrimaryAccount().getCredential(),
                "https://error.blob.core.windows.net").setProperties(new BlobServiceProperties()))
            .verifyError(Exception.class);
    }

    @Test
    @ResourceLock("ServiceProperties")
    public void setPropsAnonymous() {
        StepVerifier.create(anonymousClient.setProperties(new BlobServiceProperties()))
            .verifyError(IllegalStateException.class);
    }

    @Test
    @ResourceLock("ServiceProperties")
    public void getPropsMin() {
        Mono<Response<BlobServiceProperties>> response
            = setInitialProperties().then(primaryBlobServiceAsyncClient.getPropertiesWithResponse());
        assertAsyncResponseStatusCode(response, 200);
    }

    @Test
    public void getPropsError() {
        StepVerifier.create(getServiceAsyncClient(ENVIRONMENT.getPrimaryAccount().getCredential(),
            "https://error.blob.core.windows.net").getProperties()).verifyError(Exception.class);
    }

    @Test
    public void getPropsAnonymous() {
        StepVerifier.create(anonymousClient.getProperties()).verifyError(IllegalStateException.class);
    }

    @Test
    public void getUserDelegationKey() {
        OffsetDateTime start = testResourceNamer.now();
        OffsetDateTime expiry = start.plusDays(1);

        StepVerifier.create(getOAuthServiceAsyncClient().getUserDelegationKeyWithResponse(start, expiry))
            .assertNext(r -> {
                assertResponseStatusCode(r, 200);
                assertNotNull(r.getValue());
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
        OffsetDateTime expiry = testResourceNamer.now().plusDays(1);

        assertAsyncResponseStatusCode(getOAuthServiceAsyncClient().getUserDelegationKeyWithResponse(null, expiry), 200);
    }

    @ParameterizedTest
    @MethodSource("getUserDelegationKeyErrorSupplier")
    public void getUserDelegationKeyError(OffsetDateTime start, OffsetDateTime expiry,
        Class<? extends Throwable> exception) {
        StepVerifier.create(getOAuthServiceAsyncClient().getUserDelegationKey(start, expiry)).verifyError(exception);
    }

    private static Stream<Arguments> getUserDelegationKeyErrorSupplier() {
        return Stream.of(Arguments.of(null, null, NullPointerException.class),
            Arguments.of(OffsetDateTime.now(), OffsetDateTime.now().minusDays(1), IllegalArgumentException.class));
    }

    @Test
    public void getUserDelegationKeyAnonymous() {
        StepVerifier.create(anonymousClient.getUserDelegationKey(null, testResourceNamer.now().plusDays(1)))
            .verifyError(IllegalStateException.class);
    }

    @Test
    public void getStats() {
        BlobServiceAsyncClient serviceClient = getServiceAsyncClient(ENVIRONMENT.getPrimaryAccount().getCredential(),
            ENVIRONMENT.getPrimaryAccount().getBlobEndpointSecondary());
        StepVerifier.create(serviceClient.getStatisticsWithResponse()).assertNext(r -> {
            assertNotNull(r.getHeaders().getValue(X_MS_VERSION));
            assertNotNull(r.getHeaders().getValue(X_MS_REQUEST_ID));
            assertNotNull(r.getHeaders().getValue(HttpHeaderName.DATE));
            assertNotNull(r.getValue().getGeoReplication());
            // The LastSyncTime will return a DateTimeRfc1123 if the replication status is LIVE
            // but there are two other statuses, unavailable and bootstrap, which will return null.
            if (r.getValue().getGeoReplication().getStatus() == GeoReplicationStatus.LIVE) {
                assertNotNull(r.getValue().getGeoReplication().getLastSyncTime());
            } else {
                assertNull(r.getValue().getGeoReplication().getLastSyncTime());
            }
        }).verifyComplete();
    }

    @Test
    public void getStatsMin() {
        BlobServiceAsyncClient serviceClient = getServiceAsyncClient(ENVIRONMENT.getPrimaryAccount().getCredential(),
            ENVIRONMENT.getPrimaryAccount().getBlobEndpointSecondary());

        assertAsyncResponseStatusCode(serviceClient.getStatisticsWithResponse(), 200);
    }

    @Test
    public void getStatsError() {
        StepVerifier.create(primaryBlobServiceAsyncClient.getStatistics()).verifyError(BlobStorageException.class);
    }

    @Test
    public void getStatsAnonymous() {
        StepVerifier.create(anonymousClient.getStatistics()).verifyError(IllegalStateException.class);
    }

    @Test
    public void getAccountInfo() {
        StepVerifier.create(primaryBlobServiceAsyncClient.getAccountInfoWithResponse()).assertNext(r -> {
            assertNotNull(r.getHeaders().getValue(HttpHeaderName.DATE));
            assertNotNull(r.getHeaders().getValue(X_MS_VERSION));
            assertNotNull(r.getHeaders().getValue(X_MS_REQUEST_ID));
            assertNotNull(r.getValue().getAccountKind());
            assertNotNull(r.getValue().getSkuName());
        }).verifyComplete();
    }

    @Test
    public void getAccountInfoMin() {
        assertAsyncResponseStatusCode(primaryBlobServiceAsyncClient.getAccountInfoWithResponse(), 200);
    }

    // This test validates a fix for a bug that caused NPE to be thrown when the account did not exist.
    @Test
    @ResourceLock("ServiceProperties")
    public void invalidAccountName() throws MalformedURLException {
        URL badURL = new URL("http://fake.blobfake.core.windows.net");
        BlobServiceAsyncClient client
            = getServiceClientBuilder(ENVIRONMENT.getPrimaryAccount().getCredential(), badURL.toString())
                .retryOptions(new RequestRetryOptions(RetryPolicyType.FIXED, 2, 60, 100L, 1000L, null))
                .buildAsyncClient();

        StepVerifier.create(client.getProperties()).expectError();
    }

    @Test
    public void getAccountInfoAnonymous() {
        StepVerifier.create(anonymousClient.getAccountInfo()).verifyError(IllegalStateException.class);
    }

    @Test
    public void getAccountSasAnonymous() {
        OffsetDateTime expiryTime = testResourceNamer.now().plusDays(1);
        AccountSasPermission permissions = new AccountSasPermission().setReadPermission(true);
        AccountSasService services = new AccountSasService().setBlobAccess(true);
        AccountSasResourceType resourceTypes = new AccountSasResourceType().setService(true);

        assertThrows(IllegalStateException.class, () -> anonymousClient
            .generateAccountSas(new AccountSasSignatureValues(expiryTime, permissions, services, resourceTypes)));
    }

    @Test
    public void builderCpkValidation() {
        String endpoint
            = BlobUrlParts.parse(primaryBlobServiceAsyncClient.getAccountUrl()).setScheme("http").toUrl().toString();
        BlobServiceClientBuilder builder = new BlobServiceClientBuilder()
            .customerProvidedKey(new CustomerProvidedKey(Base64.getEncoder().encodeToString(getRandomByteArray(256))))
            .endpoint(endpoint);

        assertThrows(IllegalArgumentException.class, builder::buildAsyncClient);
    }

    @Test
    public void builderBearerTokenValidation() {
        String endpoint
            = BlobUrlParts.parse(primaryBlobServiceAsyncClient.getAccountUrl()).setScheme("http").toUrl().toString();
        BlobServiceClientBuilder builder
            = new BlobServiceClientBuilder().credential(new DefaultAzureCredentialBuilder().build()).endpoint(endpoint);

        assertThrows(IllegalArgumentException.class, builder::buildAsyncClient);
    }

    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @Test
    public void restoreContainerAsync() {
        BlobContainerAsyncClient cc1
            = primaryBlobServiceAsyncClient.getBlobContainerAsyncClient(generateContainerName());
        String blobName = generateBlobName();
        long delay = ENVIRONMENT.getTestMode() == TestMode.PLAYBACK ? 0L : 30000L;

        Mono<BlobContainerItem> blobContainerItemMono = cc1.create()
            .then(cc1.getBlobAsyncClient(blobName).upload(DATA.getDefaultFlux(), new ParallelTransferOptions()))
            .then(cc1.delete())
            .then(Mono.delay(Duration.ofMillis(delay)))
            .then(primaryBlobServiceAsyncClient
                .listBlobContainers(new ListBlobContainersOptions().setPrefix(cc1.getBlobContainerName())
                    .setDetails(new BlobContainerListDetails().setRetrieveDeleted(true)))
                .next());

        Mono<BlobContainerAsyncClient> restoredContainerClientMono
            = blobContainerItemMono.flatMap(blobContainerItem -> primaryBlobServiceAsyncClient
                .undeleteBlobContainer(blobContainerItem.getName(), blobContainerItem.getVersion()));

        StepVerifier
            .create(restoredContainerClientMono
                .flatMap(restoredContainerClient -> restoredContainerClient.listBlobs().collectList()))
            .assertNext(it -> {
                assertEquals(1, it.size());
                assertEquals(blobName, it.get(0).getName());
            })
            .verifyComplete();
    }

    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @PlaybackOnly
    @Test
    public void restoreContainerIntoOtherContainer() {
        BlobContainerAsyncClient cc1
            = primaryBlobServiceAsyncClient.getBlobContainerAsyncClient(generateContainerName());
        String blobName = generateBlobName();
        long delay = ENVIRONMENT.getTestMode() == TestMode.PLAYBACK ? 0L : 30000L;

        Mono<List<BlobItem>> response = cc1.create()
            .then(cc1.getBlobAsyncClient(blobName).upload(DATA.getDefaultFlux(), null))
            .then(cc1.delete())
            .then(primaryBlobServiceAsyncClient
                .listBlobContainers(new ListBlobContainersOptions().setPrefix(cc1.getBlobContainerName())
                    .setDetails(new BlobContainerListDetails().setRetrieveDeleted(true)))
                .next())
            .flatMap(blobContainerItem -> Mono.delay(Duration.ofMillis(delay))
                .then(primaryBlobServiceAsyncClient.undeleteBlobContainerWithResponse(
                    new UndeleteBlobContainerOptions(blobContainerItem.getName(), blobContainerItem.getVersion())))
                .flatMap(r -> r.getValue()
                    .listBlobs(new ListBlobsOptions()
                        .setStorageResponseSerializationFormat(StorageResponseSerializationFormat.XML))
                    .collectList()));

        StepVerifier.create(response).assertNext(r -> {
            assertEquals(1, r.size());
            assertEquals(blobName, r.get(0).getName());
        }).verifyComplete();
    }

    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @Test
    public void restoreContainerAsyncWithResponse() {
        BlobContainerAsyncClient cc1
            = primaryBlobServiceAsyncClient.getBlobContainerAsyncClient(generateContainerName());
        String blobName = generateBlobName();
        long delay = ENVIRONMENT.getTestMode() == TestMode.PLAYBACK ? 0L : 30000L;

        Mono<BlobContainerItem> blobContainerItemMono = cc1.create()
            .then(cc1.getBlobAsyncClient(blobName).upload(DATA.getDefaultFlux(), new ParallelTransferOptions()))
            .then(cc1.delete())
            .then(Mono.delay(Duration.ofMillis(delay)))
            .then(primaryBlobServiceAsyncClient
                .listBlobContainers(new ListBlobContainersOptions().setPrefix(cc1.getBlobContainerName())
                    .setDetails(new BlobContainerListDetails().setRetrieveDeleted(true)))
                .next());

        Mono<Response<BlobContainerAsyncClient>> responseMono = blobContainerItemMono
            .flatMap(blobContainerItem -> primaryBlobServiceAsyncClient.undeleteBlobContainerWithResponse(
                new UndeleteBlobContainerOptions(blobContainerItem.getName(), blobContainerItem.getVersion())));

        StepVerifier.create(responseMono).assertNext(it -> {
            assertNotNull(it);
            assertEquals(201, it.getStatusCode());
            assertNotNull(it.getValue());
            assertEquals(cc1.getBlobContainerName(), it.getValue().getBlobContainerName());
        }).verifyComplete();
    }

    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @Test
    public void restoreContainerError() {
        StepVerifier
            .create(primaryBlobServiceAsyncClient.undeleteBlobContainer(generateContainerName(), "01D60F8BB59A4652"))
            .verifyError(BlobStorageException.class);
    }

    @SuppressWarnings("deprecation")
    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2019-12-12")
    @Test
    public void restoreContainerIntoExistingContainerError() {
        BlobContainerAsyncClient cc1
            = primaryBlobServiceAsyncClient.getBlobContainerAsyncClient(generateContainerName());
        String blobName = generateBlobName();
        long delay = ENVIRONMENT.getTestMode() == TestMode.PLAYBACK ? 0L : 30000L;

        Mono<Response<BlobContainerAsyncClient>> response = cc1.create()
            .then(cc1.getBlobAsyncClient(blobName).upload(DATA.getDefaultFlux(), null))
            .then(cc1.delete())
            .then(primaryBlobServiceAsyncClient
                .listBlobContainers(new ListBlobContainersOptions().setPrefix(cc1.getBlobContainerName())
                    .setDetails(new BlobContainerListDetails().setRetrieveDeleted(true)))
                .next())
            .flatMap(blobContainerItem -> Mono.delay(Duration.ofMillis(delay))
                .then(primaryBlobServiceAsyncClient.createBlobContainer(generateContainerName()))
                .flatMap(cc2 -> primaryBlobServiceAsyncClient.undeleteBlobContainerWithResponse(
                    new UndeleteBlobContainerOptions(blobContainerItem.getName(), blobContainerItem.getVersion())
                        .setDestinationContainerName(cc2.getBlobContainerName()))));

        StepVerifier.create(response).verifyError(BlobStorageException.class);
    }

    @Test
    public void oAuthOnSecondary() {
        BlobServiceClientBuilder secondaryBuilder
            = getServiceClientBuilder(null, ENVIRONMENT.getPrimaryAccount().getBlobEndpointSecondary());
        BlobServiceAsyncClient secondaryClient
            = secondaryBuilder.credential(StorageCommonTestUtils.getTokenCredential(interceptorManager))
                .buildAsyncClient();

        StepVerifier.create(secondaryClient.getProperties()).expectNextCount(1).verifyComplete();
    }

    @ParameterizedTest
    @MethodSource("sasTokenDoesNotShowUpOnInvalidUriSupplier")
    public void sasTokenDoesNotShowUpOnInvalidUri(String service, String container) {
        /* random sas token. this does not actually authenticate anything. */
        String mockSas
            = "?sv=2019-10-10&ss=b&srt=sco&sp=r&se=2019-06-04T12:04:58Z&st=2090-05-04T04:04:58Z&spr=http&sig=doesntmatter";

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> {
            BlobServiceAsyncClient client = new BlobServiceClientBuilder().endpoint(service)
                .sasToken(mockSas)
                .httpClient(new NoOpHttpClient())
                .buildAsyncClient();
            client.getBlobContainerAsyncClient(container).getBlobAsyncClient("blobname");
        });

        assertFalse(e.getMessage().contains(mockSas));

    }

    /* Note: the check is on the blob builder as well but I can't test it this way since we encode all blob names - so
    it will not be invalid. */
    private static Stream<Arguments> sasTokenDoesNotShowUpOnInvalidUriSupplier() {
        return Stream.of(Arguments.of("https://doesntmatter. blob.core.windows.net", "containername"));
    }

    @Test
    // This tests the policy is in the right place because if it were added per retry, it would be after the credentials
    // and auth would fail because we changed a signed header.
    public void perCallPolicy() {
        BlobServiceAsyncClient sc = getServiceClientBuilder(ENVIRONMENT.getPrimaryAccount().getCredential(),
            primaryBlobServiceAsyncClient.getAccountUrl()).addPolicy(getPerCallVersionPolicy()).buildAsyncClient();

        StepVerifier.create(sc.getPropertiesWithResponse())
            .assertNext(r -> assertEquals("2017-11-09", r.getHeaders().getValue(X_MS_VERSION)))
            .verifyComplete();
    }

    @Test
    public void createContainerIfNotExists() {
        String containerName = generateContainerName();
        assertAsyncResponseStatusCode(
            primaryBlobServiceAsyncClient.createBlobContainerIfNotExistsWithResponse(containerName, null), 201);
        assertAsyncResponseStatusCode(
            primaryBlobServiceAsyncClient.createBlobContainerIfNotExistsWithResponse(containerName, null), 409);
    }

    @Test
    public void createContainerIfNotExistsOnContainerBeingDeleted() {
        String containerName = cc.getBlobContainerName();

        StepVerifier
            .create(primaryBlobServiceAsyncClient.deleteBlobContainer(containerName)
                .then(primaryBlobServiceAsyncClient.createBlobContainerIfNotExists(containerName)))
            .verifyErrorSatisfies(
                r -> assertExceptionStatusCodeAndMessage(r, 409, BlobErrorCode.CONTAINER_BEING_DELETED));
    }

    @Test
    public void createContainerOnContainerBeingDeleted() {
        String containerName = cc.getBlobContainerName();

        StepVerifier
            .create(primaryBlobServiceAsyncClient.deleteBlobContainer(containerName)
                .then(primaryBlobServiceAsyncClient.createBlobContainer(containerName)))
            .verifyErrorSatisfies(
                r -> assertExceptionStatusCodeAndMessage(r, 409, BlobErrorCode.CONTAINER_BEING_DELETED));
    }

    // Live only: it waits for the service to finish deleting the container, typically 30 to 60 seconds (see
    // createAfterContainerDeleteCompletes). The recorded test above covers the refusal while the delete is in progress.
    @LiveOnly
    @Test
    public void createContainerIfNotExistsAfterContainerDeleteCompletes() {
        String containerName = cc.getBlobContainerName();

        StepVerifier
            .create(primaryBlobServiceAsyncClient.deleteBlobContainer(containerName)
                .then(createAfterContainerDeleteCompletes(
                    primaryBlobServiceAsyncClient.createBlobContainerIfNotExistsWithResponse(containerName, null))))
            .assertNext(response -> assertResponseStatusCode(response, 201))
            .verifyComplete();

        StepVerifier.create(primaryBlobServiceAsyncClient.getBlobContainerAsyncClient(containerName).exists())
            .expectNext(true)
            .verifyComplete();
    }

    @Test
    public void deleteContainerIfExists() {
        String containerName = generateContainerName();

        StepVerifier
            .create(primaryBlobServiceAsyncClient.createBlobContainer(containerName)
                .then(primaryBlobServiceAsyncClient.deleteBlobContainerIfExistsWithResponse(containerName)))
            .assertNext(r -> {
                assertTrue(r.getValue());
                assertResponseStatusCode(r, 202);
            })
            .verifyComplete();
    }

    @Test
    public void deleteContainerIfExistsMin() {
        String containerName = generateContainerName();

        StepVerifier
            .create(primaryBlobServiceAsyncClient.createBlobContainer(containerName)
                .then(primaryBlobServiceAsyncClient.deleteBlobContainerIfExists(containerName)))
            .expectNext(true)
            .verifyComplete();
    }

    @Test
    public void deleteContainerIfExistsContainerDoesNotExist() {
        StepVerifier.create(primaryBlobServiceAsyncClient.deleteBlobContainerIfExists(generateContainerName()))
            .expectNext(false)
            .verifyComplete();
    }

    // We can't guarantee that the requests will always happen before the container is garbage collected
    @PlaybackOnly
    @Test
    public void deleteContainerIfExistsAlreadyDeleted() {
        String containerName = generateContainerName();

        assertAsyncResponseStatusCode(primaryBlobServiceAsyncClient.createBlobContainer(containerName)
            .then(primaryBlobServiceAsyncClient.deleteBlobContainerIfExistsWithResponse(containerName)), 202);
        // Confirming the behavior of the api when the container is in the deleting state.
        // After delete has been called once but before it has been garbage collected
        assertAsyncResponseStatusCode(
            primaryBlobServiceAsyncClient.deleteBlobContainerIfExistsWithResponse(containerName), 202);
    }

    @LiveOnly
    @Test
    public void serviceTimeoutPolicy() {
        BlobServiceAsyncClient serviceClient
            = new BlobServiceClientBuilder().endpoint(ENVIRONMENT.getPrimaryAccount().getBlobEndpoint())
                .credential(ENVIRONMENT.getPrimaryAccount().getCredential())
                .addPolicy(new ServiceTimeoutPolicy(Duration.ofSeconds(1)))
                .buildAsyncClient();

        // testing with large dataset that is guaranteed to take longer than the specified timeout (1 second)
        byte[] randomData = getRandomByteArray(256 * Constants.MB);
        ByteArrayInputStream input = new ByteArrayInputStream(randomData);

        BlobContainerAsyncClient blobContainerClient
            = serviceClient.getBlobContainerAsyncClient(generateContainerName());
        BlobAsyncClient blobClient = blobContainerClient.getBlobAsyncClient(generateBlobName());

        StepVerifier.create(blobContainerClient.createIfNotExists()
            .then(blobClient.uploadWithResponse(new BlobParallelUploadOptions(input)))).verifyErrorSatisfies(r -> {
                BlobStorageException e = assertInstanceOf(BlobStorageException.class, r);
                assertEquals(BlobErrorCode.OPERATION_TIMED_OUT, e.getErrorCode());
            });
    }

    @Test
    public void defaultAudience() {
        BlobServiceAsyncClient aadService
            = getServiceClientBuilderWithTokenCredential(ccAsync.getBlobContainerUrl()).audience(null)
                .buildAsyncClient();

        StepVerifier.create(aadService.getProperties()).assertNext(Assertions::assertNotNull).verifyComplete();
    }

    @Test
    public void storageAccountAudience() {
        BlobServiceAsyncClient aadService = getServiceClientBuilderWithTokenCredential(ccAsync.getBlobContainerUrl())
            .audience(BlobAudience.createBlobServiceAccountAudience(ccAsync.getAccountName()))
            .buildAsyncClient();

        StepVerifier.create(aadService.getProperties()).assertNext(Assertions::assertNotNull).verifyComplete();
    }

    @RequiredServiceVersion(clazz = BlobServiceVersion.class, min = "2024-08-04")
    @LiveOnly
    @Test
    /* This test tests if the bearer challenge is working properly. A bad audience is passed in, the service returns
    the default audience, and the request gets retried with this default audience, making the call function as expected.
     */
    public void audienceErrorBearerChallengeRetry() {
        BlobServiceAsyncClient aadService = getServiceClientBuilderWithTokenCredential(ccAsync.getBlobContainerUrl())
            .audience(BlobAudience.createBlobServiceAccountAudience("badAudience"))
            .buildAsyncClient();

        StepVerifier.create(aadService.getProperties()).assertNext(Assertions::assertNotNull).verifyComplete();
    }

    @Test
    public void audienceFromString() {
        String url = String.format("https://%s.blob.core.windows.net/", ccAsync.getAccountName());
        BlobAudience audience = BlobAudience.fromString(url);

        BlobServiceAsyncClient aadService
            = getServiceClientBuilderWithTokenCredential(ccAsync.getBlobContainerUrl()).audience(audience)
                .buildAsyncClient();

        StepVerifier.create(aadService.getProperties()).assertNext(Assertions::assertNotNull).verifyComplete();
    }

    private BlobServiceAsyncClient getPriorityServiceAsyncClient(Integer requestPriority) {
        observedRequests = new CopyOnWriteArrayList<>();
        return getServiceClientBuilder(ENVIRONMENT.getPrimaryAccount().getCredential(),
            ENVIRONMENT.getPrimaryAccount().getBlobEndpoint()).defaultRequestPriority(requestPriority)
                .httpClient(new WireTapHttpClient(getHttpClient(), observedRequests::add))
                .buildAsyncClient();
    }

    private BlobContainerAsyncClient createContainer(BlobServiceAsyncClient service) {
        BlobContainerAsyncClient container = service.getBlobContainerAsyncClient(generateContainerName());
        StepVerifier.create(container.create()).verifyComplete();
        return container;
    }

    @ParameterizedTest
    @MethodSource("requestPrioritySupplier")
    public void defaultRequestPrioritySingleRequestOperations(Integer requestPriority) {
        BlobServiceAsyncClient service = getPriorityServiceAsyncClient(requestPriority);
        BlobContainerAsyncClient container = createContainer(service);
        BlobAsyncClient blob = container.getBlobAsyncClient(generateBlobName());

        StepVerifier
            .create(blob.uploadWithResponse(
                new BlobParallelUploadOptions(BinaryData.fromBytes(getRandomByteArray(Constants.KB)))))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(blob.getPropertiesWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(container.getPropertiesWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(service.getAccountInfoWithResponse())
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        BlobLeaseAsyncClient lease = createLeaseAsyncClient(blob, testResourceNamer.randomUuid());
        StepVerifier.create(lease.acquireLeaseWithResponse(new BlobAcquireLeaseOptions(15)))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(lease.releaseLeaseWithResponse(new BlobReleaseLeaseOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        assertRequestPriorities(observedRequests, requestPriority, 7);
    }

    @ParameterizedTest
    @MethodSource("requestPrioritySupplier")
    public void defaultRequestPriorityMultiRequestOperations(Integer requestPriority) throws IOException {
        BlobServiceAsyncClient service = getPriorityServiceAsyncClient(requestPriority);
        BlobContainerAsyncClient container = createContainer(service);
        BlobAsyncClient blob = container.getBlobAsyncClient(generateBlobName());
        BlockBlobAsyncClient blockBlob = blob.getBlockBlobAsyncClient();
        byte[] data = getRandomByteArray(4 * Constants.KB);

        // Staged upload. Block IDs come from the test resource namer so the requests replay in playback.
        List<String> blockIds = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String blockId = getBlockID();
            blockIds.add(blockId);
            StepVerifier
                .create(blockBlob.stageBlock(blockId,
                    BinaryData.fromBytes(Arrays.copyOfRange(data, i * Constants.KB, (i + 1) * Constants.KB))))
                .verifyComplete();
        }
        StepVerifier.create(blockBlob.commitBlockListWithResponse(new BlockBlobCommitBlockListOptions(blockIds)))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        // Partitioned download with multiple ranged GETs.
        Path downloadPath = Files.createTempFile(generateBlobName(), ".tmp");
        Files.delete(downloadPath);
        try {
            StepVerifier
                .create(blob.downloadToFileWithResponse(
                    new BlobDownloadToFileOptions(downloadPath.toString()).setParallelTransferOptions(
                        new com.azure.storage.common.ParallelTransferOptions().setBlockSizeLong((long) Constants.KB)
                            .setMaxConcurrency(1))))
                .assertNext(response -> assertResponsePriority(response, requestPriority))
                .verifyComplete();

            assertArrayEquals(data, Files.readAllBytes(downloadPath));
        } finally {
            Files.deleteIfExists(downloadPath);
        }

        // Paging.
        List<BlobItem> blobs = new ArrayList<>();
        StepVerifier.create(container.listBlobs(new ListBlobsOptions().setMaxResultsPerPage(1)).byPage())
            .thenConsumeWhile(page -> {
                blobs.addAll(page.getValue());
                assertResponsePriority(page, requestPriority);
                return true;
            })
            .verifyComplete();

        assertEquals(1, blobs.size());
        // Container create, 4 Put Block, 1 Put Block List, 4 ranged GETs, and 1 list request.
        assertRequestPriorities(observedRequests, requestPriority, 11);
    }

    @ParameterizedTest
    @MethodSource("requestPrioritySupplier")
    public void defaultRequestPriorityInheritedByDerivedClients(Integer requestPriority) {
        BlobServiceAsyncClient service = getPriorityServiceAsyncClient(requestPriority);
        BlobContainerAsyncClient container = createContainer(service);

        BlobAsyncClient blob = container.getBlobAsyncClient(generateBlobName());
        BlockBlobAsyncClient blockBlob = container.getBlobAsyncClient(generateBlobName()).getBlockBlobAsyncClient();
        AppendBlobAsyncClient appendBlob = container.getBlobAsyncClient(generateBlobName()).getAppendBlobAsyncClient();
        PageBlobAsyncClient pageBlob
            = new SpecializedBlobClientBuilder().containerAsyncClient(container, generateBlobName())
                .buildPageBlobAsyncClient();

        StepVerifier.create(blob.upload(BinaryData.fromBytes(getRandomByteArray(Constants.KB))))
            .expectNextCount(1)
            .verifyComplete();
        StepVerifier
            .create(blockBlob.uploadWithResponse(
                new BlockBlobSimpleUploadOptions(BinaryData.fromBytes(getRandomByteArray(Constants.KB)))))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(appendBlob.createWithResponse(new AppendBlobCreateOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(pageBlob.createWithResponse(new PageBlobCreateOptions(Constants.KB)))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(blob.getContainerAsyncClient().getPropertiesWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier
            .create(blob.createSnapshotWithResponse(null, null)
                .flatMap(response -> response.getValue().getPropertiesWithResponse(null)))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(container.getServiceAsyncClient().getAccountInfoWithResponse())
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        assertRequestPriorities(observedRequests, requestPriority, 9);
    }
}
