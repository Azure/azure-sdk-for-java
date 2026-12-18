// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob;

import com.azure.core.client.traits.HttpTrait;
import com.azure.core.credential.TokenCredential;
import com.azure.core.credential.TokenRequestContext;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.HttpPipelineCallContext;
import com.azure.core.http.HttpPipelineNextPolicy;
import com.azure.core.http.HttpPipelinePosition;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.policy.AddDatePolicy;
import com.azure.core.http.policy.BearerTokenAuthenticationPolicy;
import com.azure.core.http.policy.HttpPipelinePolicy;
import com.azure.core.http.policy.RequestIdPolicy;
import com.azure.core.http.policy.UserAgentPolicy;
import com.azure.core.http.rest.PagedResponse;
import com.azure.core.http.rest.Response;
import com.azure.core.test.TestMode;
import com.azure.core.test.TestProxyTestBase;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.models.CustomMatcher;
import com.azure.core.test.models.TestProxySanitizer;
import com.azure.core.test.models.TestProxySanitizerType;
import com.azure.core.test.utils.MockTokenCredential;
import com.azure.core.util.Configuration;
import com.azure.core.util.CoreUtils;
import com.azure.core.util.FluxUtil;
import com.azure.core.util.logging.ClientLogger;
import com.azure.identity.AzureCliCredentialBuilder;
import com.azure.identity.AzureDeveloperCliCredentialBuilder;
import com.azure.identity.AzurePipelinesCredentialBuilder;
import com.azure.identity.AzurePowerShellCredentialBuilder;
import com.azure.identity.ChainedTokenCredentialBuilder;
import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.identity.EnvironmentCredentialBuilder;
import com.azure.json.JsonSerializable;
import com.azure.json.JsonWriter;
import com.azure.storage.blob.implementation.util.BlobLayoutRange;
import com.azure.storage.blob.implementation.util.ModelHelper;
import com.azure.storage.blob.models.BlobContainerItem;
import com.azure.storage.blob.models.BlobErrorCode;
import com.azure.storage.blob.models.BlobProperties;
import com.azure.storage.blob.models.BlobServiceProperties;
import com.azure.storage.blob.models.BlobSignedIdentifier;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.models.LeaseStateType;
import com.azure.storage.blob.models.ListBlobContainersOptions;
import com.azure.storage.blob.models.PublicAccessType;
import com.azure.storage.blob.options.BlobBreakLeaseOptions;
import com.azure.storage.blob.sas.BlobSasPermission;
import com.azure.storage.blob.specialized.BlobAsyncClientBase;
import com.azure.storage.blob.specialized.BlobClientBase;
import com.azure.storage.blob.specialized.BlobLeaseAsyncClient;
import com.azure.storage.blob.specialized.BlobLeaseClient;
import com.azure.storage.blob.specialized.BlobLeaseClientBuilder;
import com.azure.storage.blob.specialized.SpecializedBlobClientBuilder;
import com.azure.storage.common.StorageSharedKeyCredential;
import com.azure.storage.common.Utility;
import com.azure.storage.common.implementation.Constants;
import com.azure.storage.common.policy.RequestRetryOptions;
import com.azure.storage.common.implementation.contentvalidation.StructuredMessageConstants;
import com.azure.storage.common.test.shared.StorageCommonTestUtils;
import com.azure.storage.common.test.shared.TestAccount;
import com.azure.storage.common.test.shared.TestDataFactory;
import com.azure.storage.common.test.shared.TestEnvironment;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import com.azure.storage.common.test.shared.policy.PerCallVersionPolicy;
import com.azure.xml.XmlWriter;
import org.junit.jupiter.params.provider.Arguments;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;
import reactor.util.retry.Retry;

import javax.xml.stream.XMLStreamException;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Base class for Azure Storage Blob tests.
 */
public class BlobTestBase extends TestProxyTestBase {
    public static final TestEnvironment ENVIRONMENT = TestEnvironment.getInstance();
    protected static final TestDataFactory DATA = TestDataFactory.getInstance();
    protected static final ClientLogger LOGGER = new ClientLogger(BlobTestBase.class);

    Integer entityNo = 0; // Used to generate stable container names for recording tests requiring multiple containers.

    // both sync and async clients point to same container
    protected BlobContainerClient cc;
    protected BlobContainerClient ccPremium;
    protected BlobContainerAsyncClient ccAsync;

    /*
    The values below are used to create data-driven tests for access conditions.
     */
    protected static final OffsetDateTime OLD_DATE = OffsetDateTime.now().minusDays(1);

    protected static final OffsetDateTime NEW_DATE = OffsetDateTime.now().plusDays(1);

    protected static final HttpHeaderName X_MS_COPY_STATUS = HttpHeaderName.fromString("x-ms-copy-status");
    protected static final HttpHeaderName X_MS_REQUEST_ID = HttpHeaderName.fromString("x-ms-request-id");
    protected static final HttpHeaderName LAST_MODIFIED = HttpHeaderName.fromString("last-modified");
    protected static final HttpHeaderName X_MS_VERSION = HttpHeaderName.fromString("x-ms-version");
    protected static final HttpHeaderName REQUEST_PRIORITY = HttpHeaderName.fromString("x-ms-request-priority");
    private static final int DEFAULT_SERVICE_PRIORITY = 3;
    protected static final HttpHeaderName X_MS_VERSION_ID = HttpHeaderName.fromString("x-ms-version-id");
    protected static final HttpHeaderName X_MS_CONTENT_CRC64 = HttpHeaderName.fromString("x-ms-content-crc64");
    protected static final HttpHeaderName X_MS_REQUEST_SERVER_ENCRYPTED
        = HttpHeaderName.fromString("x-ms-request-server-encrypted");
    protected static final HttpHeaderName X_MS_SERVER_ENCRYPTED = HttpHeaderName.fromString("x-ms-server-encrypted");
    protected static final HttpHeaderName X_MS_ENCRYPTION_KEY_SHA256
        = HttpHeaderName.fromString("x-ms-encryption-key-sha256");
    protected static final HttpHeaderName X_MS_BLOB_CONTENT_LENGTH
        = HttpHeaderName.fromString("x-ms-blob-content-length");

    // After a container is deleted, the service answers a create of the same name with 409 ContainerBeingDeleted for at
    // least 30 seconds (30 to 60 measured, depending on the account's container soft delete setting). Live tests wait
    // out the minimum, then retry slowly, so each test sends only a few requests.
    private static final Duration CONTAINER_DELETE_MIN_WAIT = Duration.ofSeconds(30);
    private static final Duration CONTAINER_DELETE_RETRY_INTERVAL = Duration.ofSeconds(10);
    private static final Duration CONTAINER_DELETE_TIMEOUT = Duration.ofMinutes(2);

    protected static final HttpHeaderName X_MS_COPY_ID = HttpHeaderName.fromString("x-ms-copy-id");

    protected static final HttpHeaderName X_MS_ENCRYPTION_SCOPE = HttpHeaderName.fromString("x-ms-encryption-scope");
    protected static final HttpHeaderName X_MS_BLOB_SEALED = HttpHeaderName.fromString("x-ms-blob-sealed");

    /*
    Note that this value is only used to check if we are depending on the received etag. This value will not actually
    be used.
     */
    protected static final String RECEIVED_ETAG = "received";

    protected static final String GARBAGE_ETAG = "garbage";

    /*
    Note that this value is only used to check if we are depending on the received etag. This value will not actually
    be used.
     */
    protected static final String RECEIVED_LEASE_ID = "received";

    protected static final String GARBAGE_LEASE_ID = CoreUtils.randomUuid().toString();

    /*
    The values below are shared fixtures for session authentication tests. They are never sent to the service.
     */
    public static final String TEST_SESSION_KEY = "dGVzdFNlc3Npb25LZXkxMjM0NTY3ODkwMTIzNDU2Nzg5MA==";

    public static final String TEST_SESSION_TOKEN = "test-session-token-abc123";

    public static final String TEST_SESSION_ACCOUNT_NAME = "testaccount";

    protected BlobServiceClient primaryBlobServiceClient;
    protected BlobServiceAsyncClient primaryBlobServiceAsyncClient;
    protected BlobServiceClient alternateBlobServiceClient;
    protected BlobServiceAsyncClient alternateBlobServiceAsyncClient;

    protected BlobServiceClient premiumBlobServiceClient;
    protected BlobServiceAsyncClient premiumBlobServiceAsyncClient;
    protected BlobServiceClient versionedBlobServiceClient;
    protected BlobServiceAsyncClient versionedBlobServiceAsyncClient;
    protected BlobServiceClient softDeleteServiceClient;
    protected BlobServiceAsyncClient softDeleteServiceAsyncClient;

    protected String containerName;

    protected String prefix;

    // used to support cross package tests without taking a dependency on the package
    protected HttpPipeline dataPlanePipeline;
    protected HttpHeaders genericHeaders;

    // used to build pipeline to management plane
    protected static final String RESOURCE_GROUP_NAME = ENVIRONMENT.getResourceGroupName();
    protected static final String SUBSCRIPTION_ID = ENVIRONMENT.getSubscriptionId();

    @Override
    public void beforeTest() {
        super.beforeTest();
        prefix = StorageCommonTestUtils.getCrc32(testContextManager.getTestPlaybackRecordingName());

        // Mock-only tests do not need service clients or a live container.
        if (testContextManager.doNotRecordTest()) {
            return;
        }

        if (getTestMode() != TestMode.LIVE) {
            interceptorManager
                .addSanitizers(Arrays.asList(new TestProxySanitizer("sig=(.*)", "REDACTED", TestProxySanitizerType.URL),
                    new TestProxySanitizer("x-ms-encryption-key", ".+", "REDACTED", TestProxySanitizerType.HEADER),
                    new TestProxySanitizer("x-ms-copy-source", "((?<=http://|https://)([^/?]+)|sig=(.*))", "REDACTED",
                        TestProxySanitizerType.HEADER),
                    new TestProxySanitizer("x-ms-copy-source-authorization", ".+", "REDACTED",
                        TestProxySanitizerType.HEADER),
                    new TestProxySanitizer("x-ms-rename-source", "((?<=http://|https://)([^/?]+)|sig=(.*))", "REDACTED",
                        TestProxySanitizerType.HEADER),
                    new TestProxySanitizer("skoid=([^&]+)", "REDACTED", TestProxySanitizerType.URL),
                    new TestProxySanitizer("<SessionToken>(?<secret>.*?)</SessionToken>", "REDACTED",
                        TestProxySanitizerType.BODY_REGEX).setGroupForReplace("secret"),
                    new TestProxySanitizer("<SessionKey>(?<secret>.*?)</SessionKey>", "REDACTED",
                        TestProxySanitizerType.BODY_REGEX).setGroupForReplace("secret")));
        }

        // Ignore changes to the order of query parameters and wholly ignore the 'sv' (service version) query parameter
        // in SAS tokens.
        interceptorManager.addMatchers(Collections.singletonList(new CustomMatcher().setComparingBodies(false)
            .setHeadersKeyOnlyMatch(Arrays.asList("x-ms-lease-id", "x-ms-proposed-lease-id", "If-Modified-Since",
                "If-Unmodified-Since", "x-ms-expiry-time", "x-ms-source-if-modified-since",
                "x-ms-source-if-unmodified-since", "x-ms-source-lease-id", "x-ms-encryption-key-sha256",
                "x-ms-blob-if-modified-since", "x-ms-blob-if-unmodified-since"))
            .setQueryOrderingIgnored(true)
            .setIgnoredQueryParameters(Collections.singletonList("sv"))));

        primaryBlobServiceClient = getServiceClient(ENVIRONMENT.getPrimaryAccount());
        primaryBlobServiceAsyncClient = getServiceAsyncClient(ENVIRONMENT.getPrimaryAccount());
        alternateBlobServiceClient = getServiceClient(ENVIRONMENT.getSecondaryAccount());
        alternateBlobServiceAsyncClient = getServiceAsyncClient(ENVIRONMENT.getSecondaryAccount());
        premiumBlobServiceClient = getServiceClient(ENVIRONMENT.getPremiumAccount());
        premiumBlobServiceAsyncClient = getServiceAsyncClient(ENVIRONMENT.getPremiumAccount());
        versionedBlobServiceClient = getServiceClient(ENVIRONMENT.getVersionedAccount());
        versionedBlobServiceAsyncClient = getServiceAsyncClient(ENVIRONMENT.getVersionedAccount());
        softDeleteServiceClient = getServiceClient(ENVIRONMENT.getSoftDeleteAccount());
        softDeleteServiceAsyncClient = getServiceAsyncClient(ENVIRONMENT.getSoftDeleteAccount());

        containerName = generateContainerName();
        cc = primaryBlobServiceClient.getBlobContainerClient(containerName);
        ccAsync = primaryBlobServiceAsyncClient.getBlobContainerAsyncClient(containerName);
        cc.createIfNotExists();
        ccAsync.createIfNotExists().block();
    }

    /**
     * Clean up the test queues and messages for the account.
     */
    @Override
    protected void afterTest() {
        super.afterTest();
        if (getTestMode() == TestMode.PLAYBACK || testContextManager.doNotRecordTest()) {
            return;
        }

        BlobServiceClient cleanupClient
            = new BlobServiceClientBuilder().httpClient(StorageCommonTestUtils.getHttpClient(interceptorManager))
                .credential(ENVIRONMENT.getPrimaryAccount().getCredential())
                .endpoint(ENVIRONMENT.getPrimaryAccount().getBlobEndpoint())
                .buildClient();

        ListBlobContainersOptions options = new ListBlobContainersOptions().setPrefix(prefix);
        for (BlobContainerItem container : cleanupClient.listBlobContainers(options, null)) {
            BlobContainerClient containerClient = cleanupClient.getBlobContainerClient(container.getName());

            if (container.getProperties().getLeaseState() == LeaseStateType.LEASED) {
                createLeaseClient(containerClient).breakLeaseWithResponse(
                    new BlobBreakLeaseOptions().setBreakPeriod(Duration.ofSeconds(0)), null, null);
            }
            containerClient.deleteIfExists();
        }
    }

    protected static Mono<ByteBuffer> collectBytesInBuffer(Flux<ByteBuffer> content) {
        return FluxUtil.collectBytesInByteBufferStream(content).map(ByteBuffer::wrap);
    }

    protected String getAuthToken() {
        if (ENVIRONMENT.getTestMode() == TestMode.PLAYBACK) {
            // we just need some string to satisfy SDK for playback mode. Recording framework handles this fine.
            return "recordingBearerToken";
        }
        return StorageCommonTestUtils.getTokenCredential(interceptorManager)
            .getTokenSync(
                new TokenRequestContext().setScopes(Collections.singletonList("https://storage.azure.com/.default")))
            .getToken();
    }

    protected String generateContainerName() {
        return generateResourceName(entityNo++);
    }

    protected String generateBlobName() {
        return generateResourceName(entityNo++);
    }

    protected String generateResourceName(int entityNo) {
        return testResourceNamer.randomName(prefix + entityNo, 63);
    }

    protected String getBlockID() {
        return Base64.getEncoder().encodeToString(testResourceNamer.randomUuid().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Builds a {@link BlobSasPermission} with the broadest set of blob SAS permission flags supported for the current
     * {@link Constants#SAS_SERVICE_VERSION}. Used by directory SAS and SAS query-parameter tests so permission strings
     * stay consistent and version-gated in one place.
     *
     * @return permissions appropriate for the configured SAS service version
     */
    protected static BlobSasPermission getAllBlobSasPermissions() {
        BlobSasPermission allPermissions = new BlobSasPermission().setReadPermission(true)
            .setWritePermission(true)
            .setCreatePermission(true)
            .setDeletePermission(true)
            .setAddPermission(true)
            .setListPermission(true);

        if (Constants.SAS_SERVICE_VERSION.compareTo("2019-12-12") >= 0) {
            allPermissions.setMovePermission(true)
                .setExecutePermission(true)
                .setDeleteVersionPermission(true)
                .setTagsPermission(true);
        }
        if (Constants.SAS_SERVICE_VERSION.compareTo("2020-02-10") >= 0) {
            allPermissions.setPermanentDeletePermission(true);
        }
        if (Constants.SAS_SERVICE_VERSION.compareTo("2020-06-12") >= 0) {
            allPermissions.setImmutabilityPolicyPermission(true);
        }
        return allPermissions;
    }

    /**
     * This will retrieve the etag to be used in testing match conditions. The result will typically be assigned to
     * the ifMatch condition when testing success and the ifNoneMatch condition when testing failure.
     *
     * @param bc The URL to the blob to get the etag on.
     * @param match
     *      The ETag value for this test. If {@code receivedEtag} is passed, that will signal that the test is expecting
     *      the blob's actual etag for this test, so it is retrieved.
     * @return The appropriate etag value to run the current test.
     */
    protected String setupBlobMatchCondition(BlobClientBase bc, String match) {
        if (Objects.equals(match, RECEIVED_ETAG)) {
            return bc.getProperties().getETag();
        } else {
            return match;
        }
    }

    protected static List<String> convertNulls(String... conditions) {
        return Arrays.stream(conditions)
            .map(condition -> "null".equals(condition) ? null : condition)
            .collect(Collectors.toList());
    }

    protected static String convertNull(String condition) {
        return "null".equals(condition) ? null : condition;
    }

    protected Mono<String> setupBlobMatchCondition(BlobAsyncClientBase bac, String match) {
        if (Objects.equals(match, RECEIVED_ETAG)) {
            return bac.getProperties().map(BlobProperties::getETag);
        } else {
            return Mono.justOrEmpty(match).defaultIfEmpty("null");
        }
    }

    /**
     * This helper method will acquire a lease on a blob to prepare for testing lease Id. We want to test
     * against a valid lease in both the success and failure cases to guarantee that the results actually indicate
     * proper setting of the header. If we pass null, though, we don't want to acquire a lease, as that will interfere
     * with other AC tests.
     *
     * @param bc The blob on which to acquire a lease.
     * @param leaseID The signalID. Values should only ever be {@code receivedLeaseID}, {@code garbageLeaseID},
     * or {@code null}.
     * @return The actual lease Id of the blob if recievedLeaseID is passed, otherwise whatever was passed will be
     * returned.
     */
    protected String setupBlobLeaseCondition(BlobClientBase bc, String leaseID) {
        String responseLeaseId = null;
        if (Objects.equals(leaseID, RECEIVED_LEASE_ID) || Objects.equals(leaseID, GARBAGE_LEASE_ID)) {
            responseLeaseId = createLeaseClient(bc).acquireLease(-1);
        }
        if (Objects.equals(leaseID, RECEIVED_LEASE_ID)) {
            return responseLeaseId;
        } else {
            return leaseID;
        }
    }

    protected Mono<String> setupBlobLeaseCondition(BlobAsyncClientBase bac, String leaseID) {
        Mono<String> responseLeaseId = null;
        if (Objects.equals(leaseID, RECEIVED_LEASE_ID) || Objects.equals(leaseID, GARBAGE_LEASE_ID)) {
            responseLeaseId = new BlobLeaseClientBuilder().blobAsyncClient(bac).buildAsyncClient().acquireLease(-1);
        }

        if (responseLeaseId == null) {
            return Mono.justOrEmpty(leaseID).defaultIfEmpty("null");
        }

        return responseLeaseId.map(returnedLeaseId -> Objects.equals(RECEIVED_LEASE_ID, leaseID)
            ? returnedLeaseId
            : (leaseID == null ? "null" : leaseID));
    }

    protected String setupContainerLeaseCondition(BlobContainerClient cu, String leaseID) {
        if (Objects.equals(leaseID, RECEIVED_LEASE_ID)) {
            return createLeaseClient(cu).acquireLease(-1);
        } else {
            return leaseID;
        }
    }

    protected Mono<String> setupContainerLeaseConditionAsync(BlobContainerAsyncClient cu, String leaseID) {
        if (Objects.equals(leaseID, RECEIVED_LEASE_ID)) {
            return createLeaseAsyncClient(cu).acquireLease(-1);
        } else {
            return Mono.justOrEmpty(leaseID).defaultIfEmpty("null");
        }
    }

    protected BlobServiceClient getOAuthServiceClient() {
        return getOAuthServiceClient(new SessionContext());
    }

    protected BlobServiceClient getOAuthServiceClient(SessionContext sessionContext) {
        return getOAuthServiceClient(sessionContext, (HttpPipelinePolicy[]) null);
    }

    protected BlobServiceClient getOAuthServiceClient(SessionContext sessionContext, HttpPipelinePolicy... policies) {
        return getOAuthServiceClientBuilder(sessionContext, null, policies).buildClient();
    }

    protected BlobServiceClient getOAuthServiceClient(SessionContext sessionContext, HttpClient httpClient) {
        return getOAuthServiceClientBuilder(sessionContext, httpClient).buildClient();
    }

    protected BlobServiceAsyncClient getOAuthServiceAsyncClient() {
        return getOAuthServiceAsyncClient(new SessionContext());
    }

    protected BlobServiceAsyncClient getOAuthServiceAsyncClient(SessionContext sessionContext) {
        return getOAuthServiceAsyncClient(sessionContext, (HttpPipelinePolicy[]) null);
    }

    protected BlobServiceAsyncClient getOAuthServiceAsyncClient(SessionContext sessionContext,
        HttpPipelinePolicy... policies) {
        return getOAuthServiceClientBuilder(sessionContext, null, policies).buildAsyncClient();
    }

    protected BlobServiceAsyncClient getOAuthServiceAsyncClient(SessionContext sessionContext, HttpClient httpClient) {
        return getOAuthServiceClientBuilder(sessionContext, httpClient).buildAsyncClient();
    }

    /**
     * Builds an OAuth service client builder. When {@code httpClient} is supplied it replaces the transport that
     * {@code instrument} installed, which lets a test observe requests as they go on the wire.
     *
     * @param sessionContext The session options to configure.
     * @param httpClient The transport to send requests with, or null to keep the instrumented one.
     * @param policies Additional policies to add to the pipeline.
     * @return The configured builder.
     */
    private BlobServiceClientBuilder getOAuthServiceClientBuilder(SessionContext sessionContext, HttpClient httpClient,
        HttpPipelinePolicy... policies) {
        BlobServiceClientBuilder builder = new BlobServiceClientBuilder().sessionContext(sessionContext)
            .endpoint(ENVIRONMENT.getPrimaryAccount().getBlobEndpoint());

        instrument(builder);

        if (httpClient != null) {
            builder.httpClient(httpClient);
        }

        builder.addPolicy(createSessionResponseLoggingPolicy());
        builder.addPolicy(createLayoutResponseLoggingPolicy());

        if (policies != null) {
            for (HttpPipelinePolicy policy : policies) {
                if (policy != null) {
                    builder.addPolicy(policy);
                }
            }
        }

        return builder.credential(StorageCommonTestUtils.getTokenCredential(interceptorManager));
    }

    /**
     * Creates a policy that logs the request IDs of CreateSession responses so a failing live run can be correlated
     * with service-side logs.
     *
     * @return The policy.
     */
    protected HttpPipelinePolicy createSessionResponseLoggingPolicy() {
        String testName = testContextManager.getTestName();
        return (context, next) -> {
            HttpRequest request = context.getHttpRequest();
            String query = request.getUrl().getQuery();
            if (request.getHttpMethod() != HttpMethod.POST || query == null || !query.contains("comp=session")) {
                return next.process();
            }

            String clientRequestId = request.getHeaders().getValue(HttpHeaderName.X_MS_CLIENT_REQUEST_ID);
            return next.process()
                .doOnNext(response -> LOGGER.atInfo()
                    .addKeyValue("test", testName)
                    .addKeyValue("statusCode", response.getStatusCode())
                    .addKeyValue("x-ms-client-request-id", clientRequestId)
                    .addKeyValue("x-ms-request-id", response.getHeaderValue(X_MS_REQUEST_ID))
                    .addKeyValue("x-ms-error-code", response.getHeaderValue("x-ms-error-code"))
                    .log("CreateSession response"));
        };
    }

    /**
     * Creates a policy that logs the status and request IDs of GetLayout responses so a failing live run can be
     * correlated with service-side logs.
     *
     * @return The policy.
     */
    protected HttpPipelinePolicy createLayoutResponseLoggingPolicy() {
        String testName = testContextManager.getTestName();
        return (context, next) -> {
            HttpRequest request = context.getHttpRequest();
            String query = request.getUrl().getQuery();
            if (request.getHttpMethod() != HttpMethod.GET || query == null || !query.contains("comp=layout")) {
                return next.process();
            }

            String clientRequestId = request.getHeaders().getValue(HttpHeaderName.X_MS_CLIENT_REQUEST_ID);
            String range = request.getHeaders().getValue(HttpHeaderName.fromString("x-ms-range"));
            return next.process()
                .doOnNext(response -> LOGGER.atInfo()
                    .addKeyValue("test", testName)
                    .addKeyValue("statusCode", response.getStatusCode())
                    .addKeyValue("x-ms-range", range)
                    .addKeyValue("hasMarker", query.contains("marker="))
                    .addKeyValue("x-ms-client-request-id", clientRequestId)
                    .addKeyValue("x-ms-request-id", response.getHeaderValue(X_MS_REQUEST_ID))
                    .addKeyValue("x-ms-error-code", response.getHeaderValue("x-ms-error-code"))
                    .log("GetLayout response"));
        };
    }

    /**
     * Creates a session expiration time in the future.
     *
     * @return A valid session expiration time.
     */
    public static OffsetDateTime createValidSessionExpiration() {
        return OffsetDateTime.now().plusHours(1);
    }

    /**
     * Creates a session expiration time in the past.
     *
     * @return An expired session expiration time.
     */
    public static OffsetDateTime createExpiredSessionExpiration() {
        return OffsetDateTime.now().minusMinutes(5);
    }

    protected BlobServiceClient getServiceClient(String endpoint) {
        return getServiceClient(null, endpoint, (HttpPipelinePolicy) null);
    }

    protected BlobServiceClient getServiceClient(TestAccount account) {
        return getServiceClient(account.getCredential(), account.getBlobEndpoint());
    }

    protected BlobServiceClient getServiceClient(StorageSharedKeyCredential credential, String endpoint) {
        return getServiceClient(credential, endpoint, (HttpPipelinePolicy) null);
    }

    protected BlobServiceClient getServiceClient(StorageSharedKeyCredential credential, String endpoint,
        HttpPipelinePolicy... policies) {
        return getServiceClientBuilder(credential, endpoint, policies).buildClient();
    }

    protected BlobServiceClient getServiceClient(String sasToken, String endpoint) {
        return getServiceClientBuilder(null, endpoint, (HttpPipelinePolicy) null).sasToken(sasToken).buildClient();
    }

    protected BlobServiceAsyncClient getServiceAsyncClient(TestAccount account) {
        return getServiceClientBuilder(account.getCredential(), account.getBlobEndpoint()).buildAsyncClient();
    }

    protected BlobServiceAsyncClient getServiceAsyncClient(String sasToken, String endpoint) {
        return getServiceClientBuilder(null, endpoint, (HttpPipelinePolicy) null).sasToken(sasToken).buildAsyncClient();
    }

    protected BlobServiceAsyncClient getServiceAsyncClient(String endpoint) {
        return getServiceAsyncClient(null, endpoint, (HttpPipelinePolicy) null);
    }

    protected BlobServiceAsyncClient getServiceAsyncClient(StorageSharedKeyCredential credential, String endpoint,
        HttpPipelinePolicy... policies) {
        return getServiceClientBuilder(credential, endpoint, policies).buildAsyncClient();
    }

    protected BlobServiceClientBuilder getServiceClientBuilder(StorageSharedKeyCredential credential, String endpoint,
        HttpPipelinePolicy... policies) {
        BlobServiceClientBuilder builder = new BlobServiceClientBuilder().endpoint(endpoint);

        for (HttpPipelinePolicy policy : policies) {
            if (policy != null) {
                builder.addPolicy(policy);
            }
        }

        builder.addPolicy(createLayoutResponseLoggingPolicy());
        instrument(builder);

        if (credential != null) {
            builder.credential(credential);
        }

        return builder;
    }

    protected BlobServiceClientBuilder getServiceClientBuilderWithTokenCredential(String endpoint,
        HttpPipelinePolicy... policies) {
        BlobServiceClientBuilder builder = new BlobServiceClientBuilder().endpoint(endpoint);

        for (HttpPipelinePolicy policy : policies) {
            builder.addPolicy(policy);
        }

        builder.credential(StorageCommonTestUtils.getTokenCredential(interceptorManager));

        instrument(builder);
        return builder;
    }

    protected static BlobLeaseClient createLeaseClient(BlobClientBase blobClient) {
        return createLeaseClient(blobClient, null);
    }

    protected static BlobLeaseClient createLeaseClient(BlobClientBase blobClient, String leaseId) {
        return new BlobLeaseClientBuilder().blobClient(blobClient).leaseId(leaseId).buildClient();
    }

    protected static BlobLeaseAsyncClient createLeaseAsyncClient(BlobAsyncClientBase blobAsyncClient) {
        return createLeaseAsyncClient(blobAsyncClient, null);
    }

    protected static BlobLeaseAsyncClient createLeaseAsyncClient(BlobAsyncClientBase blobAsyncClient, String leaseId) {
        return new BlobLeaseClientBuilder().blobAsyncClient(blobAsyncClient).leaseId(leaseId).buildAsyncClient();
    }

    protected static BlobLeaseClient createLeaseClient(BlobContainerClient containerClient) {
        return createLeaseClient(containerClient, null);
    }

    protected static BlobLeaseClient createLeaseClient(BlobContainerClient containerClient, String leaseId) {
        return new BlobLeaseClientBuilder().containerClient(containerClient).leaseId(leaseId).buildClient();
    }

    protected static BlobLeaseAsyncClient createLeaseAsyncClient(BlobContainerAsyncClient containerAsyncClient) {
        return createLeaseAsyncClient(containerAsyncClient, null);
    }

    protected static BlobLeaseAsyncClient createLeaseAsyncClient(BlobContainerAsyncClient containerAsyncClient,
        String leaseId) {
        return new BlobLeaseClientBuilder().containerAsyncClient(containerAsyncClient)
            .leaseId(leaseId)
            .buildAsyncClient();
    }

    /**
     * Some tests require extra configuration for retries when writing.
     * <p>
     * It is possible that tests which upload a reasonable amount of data with tight resource limits may cause the
     * service to silently close a connection without returning a response due to high read latency (the resource
     * constraints cause a latency between sending the headers and writing the body often due to waiting for buffer pool
     * buffers). Without configuring a retry timeout, the operation will hang indefinitely. This is always something
     * that must be configured by the customer.
     * <p>
     * Typically this needs to be configured in retries so that we can retry the individual block writes rather than
     * the overall operation.
     * <p>
     * According to the following link, writes can take up to 10 minutes per MB before the service times out. In this
     * case, most of our instrumentation (e.g. CI pipelines) will timeout and fail anyway, so we don't want to wait that
     * long. The value is going to be the best guess and should be played with to allow test passes to succeed
     * <p>
     * <a href="https://docs.microsoft.com/rest/api/storageservices/setting-timeouts-for-blob-service-operations">
     * Timeouts</a>
     *
     * @param perRequestDataSize The amount of data expected to go out in each request. Will be used to calculate a
     * timeout value--about 20s/MB. Won't be less than 1 minute.
     */
    protected BlobServiceAsyncClient getPrimaryServiceClientForWrites(long perRequestDataSize) {
        int retryTimeout = Math.toIntExact((perRequestDataSize / (long) Constants.MB) * 20L);
        retryTimeout = Math.max(60, retryTimeout);
        return getServiceClientBuilder(ENVIRONMENT.getPrimaryAccount().getCredential(),
            ENVIRONMENT.getPrimaryAccount().getBlobEndpoint())
                .retryOptions(new RequestRetryOptions(null, null, retryTimeout, null, null, null))
                .buildAsyncClient();
    }

    protected BlobContainerClient getContainerClient(String sasToken, String endpoint) {
        return getContainerClientBuilder(endpoint).sasToken(sasToken).buildClient();
    }

    protected BlobContainerAsyncClient getContainerAsyncClient(String sasToken, String endpoint) {
        return getContainerClientBuilder(endpoint).sasToken(sasToken).buildAsyncClient();
    }

    protected BlobContainerClientBuilder getContainerClientBuilder(String endpoint) {
        BlobContainerClientBuilder builder = new BlobContainerClientBuilder().endpoint(endpoint);
        instrument(builder);
        return builder;
    }

    protected BlobContainerClientBuilder getContainerClientBuilderWithTokenCredential(String endpoint,
        HttpPipelinePolicy... policies) {
        BlobContainerClientBuilder builder = new BlobContainerClientBuilder().endpoint(endpoint);

        for (HttpPipelinePolicy policy : policies) {
            builder.addPolicy(policy);
        }

        builder.credential(StorageCommonTestUtils.getTokenCredential(interceptorManager));

        instrument(builder);
        return builder;
    }

    protected BlobAsyncClient getBlobAsyncClient(StorageSharedKeyCredential credential, String endpoint,
        String blobName) {
        BlobClientBuilder builder = new BlobClientBuilder().endpoint(endpoint).blobName(blobName);

        instrument(builder);

        return builder.credential(credential).buildAsyncClient();
    }

    protected BlobAsyncClient getBlobAsyncClient(String sasToken, String endpoint, String blobName, String snapshotId) {
        BlobClientBuilder builder = new BlobClientBuilder().endpoint(endpoint).blobName(blobName).snapshot(snapshotId);

        instrument(builder);

        return builder.sasToken(sasToken).buildAsyncClient();
    }

    protected BlobClient getBlobClient(String sasToken, String endpoint, String blobName) {
        return getBlobClient(sasToken, endpoint, blobName, null);
    }

    protected BlobClient getBlobClient(String sasToken, String endpoint, String blobName, String snapshotId) {
        BlobClientBuilder builder = new BlobClientBuilder().endpoint(endpoint).blobName(blobName).snapshot(snapshotId);

        instrument(builder);

        return builder.sasToken(sasToken).buildClient();
    }

    protected BlobClient getBlobClient(StorageSharedKeyCredential credential, String endpoint,
        HttpPipelinePolicy... policies) {
        BlobClientBuilder builder = new BlobClientBuilder().endpoint(endpoint);

        for (HttpPipelinePolicy policy : policies) {
            builder.addPolicy(policy);
        }

        instrument(builder);

        return builder.credential(credential).buildClient();
    }

    protected BlobClientBuilder getBlobClientBuilderWithTokenCredential(String endpoint,
        HttpPipelinePolicy... policies) {
        BlobClientBuilder builder = new BlobClientBuilder().endpoint(endpoint);

        for (HttpPipelinePolicy policy : policies) {
            builder.addPolicy(policy);
        }

        builder.credential(StorageCommonTestUtils.getTokenCredential(interceptorManager));

        instrument(builder);
        return builder;
    }

    protected BlobAsyncClient getBlobAsyncClient(StorageSharedKeyCredential credential, String endpoint,
        HttpPipelinePolicy... policies) {
        BlobClientBuilder builder = new BlobClientBuilder().endpoint(endpoint);

        for (HttpPipelinePolicy policy : policies) {
            builder.addPolicy(policy);
        }
        instrument(builder);
        return builder.credential(credential).buildAsyncClient();
    }

    protected BlobClient getBlobClient(StorageSharedKeyCredential credential, String endpoint, String blobName) {
        BlobClientBuilder builder = new BlobClientBuilder().endpoint(endpoint).blobName(blobName);

        instrument(builder);

        return builder.credential(credential).buildClient();
    }

    protected BlobClient getBlobClient(String endpoint, String sasToken) {
        BlobClientBuilder builder = new BlobClientBuilder().endpoint(endpoint);
        instrument(builder);

        if (!CoreUtils.isNullOrEmpty(sasToken)) {
            builder.sasToken(sasToken);
        }
        return builder.buildClient();
    }

    protected BlobAsyncClient getBlobAsyncClient(String endpoint, String sasToken) {
        BlobClientBuilder builder = new BlobClientBuilder().endpoint(endpoint);
        instrument(builder);

        if (!CoreUtils.isNullOrEmpty(sasToken)) {
            builder.sasToken(sasToken);
        }
        return builder.buildAsyncClient();
    }

    protected BlobClientBuilder getBlobClientBuilder(String endpoint) {
        BlobClientBuilder builder = new BlobClientBuilder().endpoint(endpoint);

        builder.connectionString(ENVIRONMENT.getPrimaryAccount().getConnectionString());
        return instrument(builder);
    }

    protected SpecializedBlobClientBuilder getSpecializedBuilder(StorageSharedKeyCredential credential, String endpoint,
        HttpPipelinePolicy... policies) {
        SpecializedBlobClientBuilder builder = new SpecializedBlobClientBuilder().endpoint(endpoint);

        for (HttpPipelinePolicy policy : policies) {
            builder.addPolicy(policy);
        }

        builder.credential(credential);
        return instrument(builder);
    }

    protected SpecializedBlobClientBuilder getSpecializedBuilder(String endpoint) {
        SpecializedBlobClientBuilder builder = new SpecializedBlobClientBuilder().endpoint(endpoint);

        builder.connectionString(ENVIRONMENT.getPrimaryAccount().getConnectionString());
        return instrument(builder);
    }

    protected SpecializedBlobClientBuilder getSpecializedBuilderWithTokenCredential(String endpoint,
        HttpPipelinePolicy... policies) {
        SpecializedBlobClientBuilder builder = new SpecializedBlobClientBuilder().endpoint(endpoint);

        for (HttpPipelinePolicy policy : policies) {
            builder.addPolicy(policy);
        }

        builder.credential(StorageCommonTestUtils.getTokenCredential(interceptorManager));

        instrument(builder);
        return builder;
    }

    protected HttpResponse getStubDownloadResponse(HttpResponse response, int code, Flux<ByteBuffer> body,
        HttpHeaders headers) {
        return new HttpResponse(response.getRequest()) {

            @Override
            public int getStatusCode() {
                return code;
            }

            @Override
            public String getHeaderValue(String s) {
                return headers.getValue(s);
            }

            @Override
            public HttpHeaders getHeaders() {
                return headers;
            }

            @Override
            public Flux<ByteBuffer> getBody() {
                return body;
            }

            @Override
            public Mono<byte[]> getBodyAsByteArray() {
                return Mono.just(new byte[0]);
            }

            @Override
            public Mono<String> getBodyAsString() {
                return Mono.just("");
            }

            @Override
            public Mono<String> getBodyAsString(Charset charset) {
                return Mono.just("");
            }
        };
    }

    /**
     * Validates the presence of headers that are present on a large number of responses. These headers are generally
     * random and can really only be checked as not null.
     * @param headers The object (may be headers object or response object) that has properties which expose these common headers.
     * @return Whether the header values are appropriate.
     */
    protected static boolean validateBasicHeaders(HttpHeaders headers) {
        return headers.getValue(HttpHeaderName.ETAG) != null
            // Quotes should be scrubbed from etag header values
            && !headers.getValue(HttpHeaderName.ETAG).contains("\"")
            && headers.getValue(LAST_MODIFIED) != null
            && headers.getValue(X_MS_REQUEST_ID) != null
            && headers.getValue(X_MS_VERSION) != null
            && headers.getValue(HttpHeaderName.DATE) != null;
    }

    protected static boolean validateBlobProperties(Response<BlobProperties> response, String cacheControl,
        String contentDisposition, String contentEncoding, String contentLanguage, byte[] contentMD5,
        String contentType) {
        return Objects.equals(response.getValue().getCacheControl(), cacheControl)
            && Objects.equals(response.getValue().getContentDisposition(), contentDisposition)
            && Objects.equals(response.getValue().getContentEncoding(), contentEncoding)
            && Objects.equals(response.getValue().getContentLanguage(), contentLanguage)
            && Arrays.equals(response.getValue().getContentMd5(), contentMD5)
            && Objects.equals(response.getValue().getContentType(), contentType);
    }

    /**
     * Insecurely and quickly generates a random AES256 key for the purpose of unit tests. No one should ever make a
     * real key this way.
     */
    protected byte[] getRandomKey() {
        return StorageCommonTestUtils.getRandomByteArray(32, testResourceNamer); // 256-bit key
    }

    protected void liveTestScenarioWithRetry(Runnable runnable) {
        if (!interceptorManager.isLiveMode()) {
            runnable.run();
            return;
        }

        int retry = 0;

        // Try up to 5 times (4 retries + 1 final attempt)
        while (retry < 4) {
            try {
                runnable.run();
                return; // success
            } catch (Exception ex) {
                retry++;
                sleepIfRunningAgainstService(5000);
            }
        }
        // Final attempt (5th try)
        runnable.run();
    }

    protected HttpPipelinePolicy getPerCallVersionPolicy() {
        return new PerCallVersionPolicy("2017-11-09");
    }

    // add this to BlobTestHelper class
    protected static void assertExceptionStatusCodeAndMessage(Throwable throwable, int expectedStatusCode,
        BlobErrorCode errMessage) {
        BlobStorageException exception = assertInstanceOf(BlobStorageException.class, throwable);
        assertEquals(expectedStatusCode, exception.getStatusCode());
        assertEquals(errMessage, exception.getErrorCode());
    }

    // add to TestHelper class
    protected static <T> Response<T> assertResponseStatusCode(Response<T> response, int expectedStatusCode) {
        assertEquals(expectedStatusCode, response.getStatusCode());
        return response;
    }

    protected static <T> void assertAsyncResponseStatusCode(Mono<Response<T>> response, int expectedStatusCode) {
        StepVerifier.create(response)
            .assertNext(r -> assertEquals(expectedStatusCode, r.getStatusCode()))
            .verifyComplete();
    }

    /**
     * Creates a container whose name was just deleted, once the service has finished the delete. Waits
     * {@link #CONTAINER_DELETE_MIN_WAIT} without sending anything, then retries every
     * {@link #CONTAINER_DELETE_RETRY_INTERVAL} while the service answers 409 ContainerBeingDeleted, up to
     * {@link #CONTAINER_DELETE_TIMEOUT}. For {@code @LiveOnly} tests: it really waits.
     *
     * @param create Creates the container when subscribed to.
     * @param <T> The result of the create.
     * @return A {@link Mono} of the first create that the service does not refuse as ContainerBeingDeleted.
     */
    protected static <T> Mono<T> createAfterContainerDeleteCompletes(Mono<T> create) {
        long maxRetries = CONTAINER_DELETE_TIMEOUT.minus(CONTAINER_DELETE_MIN_WAIT).toMillis()
            / CONTAINER_DELETE_RETRY_INTERVAL.toMillis();

        return Mono.delay(CONTAINER_DELETE_MIN_WAIT)
            .then(create.retryWhen(Retry.fixedDelay(maxRetries, CONTAINER_DELETE_RETRY_INTERVAL)
                .filter(t -> ModelHelper.isConflictWithErrorCode(t, BlobErrorCode.CONTAINER_BEING_DELETED))
                .onRetryExhaustedThrow((spec, signal) -> signal.failure())));
    }

    /**
     * Synchronous form of {@link #createAfterContainerDeleteCompletes(Mono)}. The create runs on
     * {@link Schedulers#boundedElastic()} because synchronous clients block, which Reactor's timer threads forbid.
     *
     * @param create Creates the container; may throw {@link BlobStorageException}.
     * @param <T> The result of the create.
     * @return The result of the first create that the service does not refuse as ContainerBeingDeleted.
     */
    protected static <T> T createAfterContainerDeleteCompletes(Supplier<T> create) {
        return createAfterContainerDeleteCompletes(Mono.fromSupplier(create).subscribeOn(Schedulers.boundedElastic()))
            .block();
    }

    protected static Stream<Arguments> allConditionsSupplier() {
        return Stream.of(Arguments.of(null, null, null, null, null, null),
            Arguments.of(OLD_DATE, null, null, null, null, null), Arguments.of(null, NEW_DATE, null, null, null, null),
            Arguments.of(null, null, RECEIVED_ETAG, null, null, null),
            Arguments.of(null, null, null, GARBAGE_ETAG, null, null),
            Arguments.of(null, null, null, null, RECEIVED_LEASE_ID, null),
            Arguments.of(null, null, null, null, null, "\"foo\" = 'bar'"));
    }

    protected static Stream<Arguments> allConditionsFailSupplier() {
        return Stream.of(Arguments.of(NEW_DATE, null, null, null, null, null),
            Arguments.of(null, OLD_DATE, null, null, null, null),
            Arguments.of(null, null, GARBAGE_ETAG, null, null, null),
            Arguments.of(null, null, null, RECEIVED_ETAG, null, null),
            Arguments.of(null, null, null, null, GARBAGE_LEASE_ID, null),
            Arguments.of(null, null, null, null, null, "\"notfoo\" = 'notbar'"));
    }

    protected static Stream<Arguments> fileACFailSupplier() {
        return Stream.of(Arguments.of(NEW_DATE, null, null, null, null), Arguments.of(null, OLD_DATE, null, null, null),
            Arguments.of(null, null, GARBAGE_ETAG, null, null), Arguments.of(null, null, null, RECEIVED_ETAG, null),
            Arguments.of(null, null, null, null, GARBAGE_LEASE_ID));
    }

    protected HttpClient getHttpClient() {
        return StorageCommonTestUtils.getHttpClient(interceptorManager);
    }

    public static HttpClient getHttpClient(Supplier<HttpClient> playbackClientSupplier) {
        return StorageCommonTestUtils.getHttpClient(playbackClientSupplier);
    }

    protected <T extends HttpTrait<T>, E extends Enum<E>> T instrument(T builder) {
        return StorageCommonTestUtils.instrument(builder, BlobServiceClientBuilder.getDefaultHttpLogOptions(),
            interceptorManager);
    }

    protected byte[] convertInputStreamToByteArray(InputStream inputStream) {
        return StorageCommonTestUtils.convertInputStreamToByteArray(inputStream);
    }

    protected boolean compareFiles(File file1, File file2, long offset, long count) throws IOException {
        return StorageCommonTestUtils.compareFiles(file1, file2, offset, count);
    }

    protected byte[] getRandomByteArray(int size) {
        return StorageCommonTestUtils.getRandomByteArray(size, testResourceNamer);
    }

    public ByteBuffer getRandomData(int size) {
        return StorageCommonTestUtils.getRandomData(size, testResourceNamer);
    }

    protected File getRandomFile(int size) throws IOException {
        return StorageCommonTestUtils.getRandomFile(size, testResourceNamer);
    }

    /**
     * Pseudorandom {@link Random} seeded from {@code testResourceNamer.randomUuid()} so values replay in playback
     * mode (unlike {@link java.util.concurrent.ThreadLocalRandom}).
     */
    protected Random newRandomFromNamer() {
        long seed = UUID.fromString(testResourceNamer.randomUuid()).getMostSignificantBits() & Long.MAX_VALUE;
        return new Random(seed);
    }

    /**
     * Pseudorandom int in {@code [origin, bound)} from the namer. Consumes one recorded UUID.
     */
    protected int randomIntFromNamer(int origin, int bound) {
        int span = bound - origin;
        if (span <= 0) {
            throw new IllegalArgumentException("bound must be greater than origin");
        }
        return origin + newRandomFromNamer().nextInt(span);
    }

    /**
     * Pseudorandom long in {@code [origin, bound)} from the namer. Consumes one recorded UUID.
     */
    protected long randomLongFromNamer(long origin, long bound) {
        long span = bound - origin;
        if (span <= 0) {
            throw new IllegalArgumentException("bound must be greater than origin");
        }
        return origin + Math.floorMod(newRandomFromNamer().nextLong(), span);
    }

    /*https://learn.microsoft.com/en-us/rest/api/storageservices/define-stored-access-policy#creating-or-modifying-a-stored-access-policy
    Second note, it can take up to 30 seconds to set/create an access policy and this was causing flakeyness in the live test pipeline
    */
    protected void setAccessPolicySleep(BlobContainerClient cc, PublicAccessType access,
        List<BlobSignedIdentifier> identifiers) {
        cc.setAccessPolicy(access, identifiers);
        sleepIfRunningAgainstService(30 * 1000);
    }

    protected Mono<?> setAccessPolicySleepAsync(BlobContainerAsyncClient cc, PublicAccessType access,
        List<BlobSignedIdentifier> identifiers) {
        Mono<?> setPolicyMono = cc.setAccessPolicy(access, identifiers);
        if (!interceptorManager.isPlaybackMode()) {
            setPolicyMono = setPolicyMono.then(Mono.delay(Duration.ofSeconds(30)));
        }

        return setPolicyMono;
    }

    protected String createFileAndDirectoryWithoutFileShareDependency(byte[] data, String shareName)
        throws IOException {
        String accountName = ENVIRONMENT.getPrimaryAccount().getName();
        //authenticate
        BearerTokenAuthenticationPolicy credentialPolicyDataPlane = new BearerTokenAuthenticationPolicy(
            getTokenCredential(ENVIRONMENT.getTestMode()), Constants.STORAGE_SCOPE);

        //setup headers that will be used in every request
        genericHeaders = new HttpHeaders().set(X_MS_VERSION, "2025-07-05")
            .set(HttpHeaderName.ACCEPT, "application/xml")
            .set(HttpHeaderName.HOST, accountName + ".file.core.windows.net")
            .set(HttpHeaderName.CONTENT_LENGTH, "0")
            .set(HttpHeaderName.fromString("x-ms-file-request-intent"), "backup");

        //add policies that will be used in every request
        List<HttpPipelinePolicy> policies = new ArrayList<>();
        policies.add(credentialPolicyDataPlane);
        policies.add(new AddDatePolicy());
        policies.add(new UserAgentPolicy());
        policies.add(new RequestIdPolicy());

        // create data plane pipeline
        dataPlanePipeline = new HttpPipelineBuilder().policies(policies.toArray(new HttpPipelinePolicy[0])).build();

        // create share through data plane pipeline
        String shareUrl = String.format("https://%s.file.core.windows.net/%s?restype=share", accountName, shareName);

        HttpResponse shareCreateResponse
            = dataPlanePipeline.send(new HttpRequest(HttpMethod.PUT, new URL(shareUrl), genericHeaders)).block();
        assertNotNull(shareCreateResponse);
        assertEquals(201, shareCreateResponse.getStatusCode());

        // create directory
        String directoryName = generateBlobName();
        String directoryUrl = String.format("https://%s.file.core.windows.net/%s/%s?restype=directory", accountName,
            shareName, directoryName);

        HttpResponse directoryCreateResponse
            = dataPlanePipeline.send(new HttpRequest(HttpMethod.PUT, new URL(directoryUrl), genericHeaders)).block();
        assertNotNull(directoryCreateResponse);
        assertEquals(201, directoryCreateResponse.getStatusCode());

        // create file
        String fileName = generateBlobName();
        String fileUrl = String.format("https://%s.file.core.windows.net/%s/%s/%s", accountName, shareName,
            directoryName, fileName);
        HttpHeaders fileHeaders = new HttpHeaders().setAllHttpHeaders(genericHeaders)
            .set(HttpHeaderName.fromString("x-ms-type"), "file")
            .set(HttpHeaderName.fromString("x-ms-content-length"), String.valueOf(Constants.KB));

        HttpResponse fileCreateResponse
            = dataPlanePipeline.send(new HttpRequest(HttpMethod.PUT, new URL(fileUrl), fileHeaders)).block();
        assertNotNull(fileCreateResponse);
        assertEquals(201, fileCreateResponse.getStatusCode());

        // upload data to file
        HttpHeaders uploadHeaders = new HttpHeaders().setAllHttpHeaders(genericHeaders)
            .set(HttpHeaderName.fromString("x-ms-write"), "update")
            .set(HttpHeaderName.fromString("x-ms-range"), "bytes=0-" + (Constants.KB - 1))
            .set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(Constants.KB))
            .set(HttpHeaderName.CONTENT_TYPE, "application/octet-stream");

        HttpResponse fileUploadResponse = dataPlanePipeline.send(new HttpRequest(HttpMethod.PUT,
            new URL(fileUrl + "?comp=range"), uploadHeaders, Flux.just(ByteBuffer.wrap(data)))).block();
        assertNotNull(fileUploadResponse);
        assertEquals(201, fileUploadResponse.getStatusCode());

        return fileUrl;
    }

    protected void deleteFileShareWithoutDependency(String shareName) throws IOException {
        String shareUrl = String.format("https://%s.file.core.windows.net/%s?restype=share",
            ENVIRONMENT.getPrimaryAccount().getName(), shareName);

        HttpResponse shareDeleteResponse
            = dataPlanePipeline.send(new HttpRequest(HttpMethod.DELETE, new URL(shareUrl), genericHeaders)).block();
        assertNotNull(shareDeleteResponse);
        assertEquals(202, shareDeleteResponse.getStatusCode());
    }

    public static final class Body implements JsonSerializable<Body> {
        private String id;
        private String name;
        private String type;
        private Properties properties;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public Properties getProperties() {
            return properties;
        }

        public void setProperties(Properties properties) {
            this.properties = properties;
        }

        public JsonWriter toJson(JsonWriter jsonWriter) throws IOException {
            jsonWriter.writeStartObject()
                .writeStringField("id", this.id)
                .writeStringField("name", this.name)
                .writeStringField("type", this.type);
            if (properties != null) {
                jsonWriter.writeJsonField("properties", this.properties);
            }
            return jsonWriter.writeEndObject();
        }
    }

    public static final class Properties implements JsonSerializable<Properties> {
        private ImmutableStorageWithVersioning immutableStorageWithVersioning;

        public void setImmutableStorageWithVersioning(ImmutableStorageWithVersioning immutableStorageWithVersioning) {
            this.immutableStorageWithVersioning = immutableStorageWithVersioning;
        }

        public JsonWriter toJson(JsonWriter jsonWriter) throws IOException {
            jsonWriter.writeStartObject()
                .writeJsonField("immutableStorageWithVersioning", this.immutableStorageWithVersioning);

            return jsonWriter.writeEndObject();
        }
    }

    public static final class ImmutableStorageWithVersioning
        implements JsonSerializable<ImmutableStorageWithVersioning> {
        private boolean enabled;

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public JsonWriter toJson(JsonWriter jsonWriter) throws IOException {
            jsonWriter.writeStartObject().writeBooleanField("enabled", this.enabled);

            return jsonWriter.writeEndObject();
        }
    }

    //todo isbr: change the copy of this method in StorageCommonTestUtils to take in TestMode instead of interception manager
    protected static TokenCredential getTokenCredential(TestMode testMode) {
        if (testMode == TestMode.RECORD) {
            return new DefaultAzureCredentialBuilder().build();
        } else if (testMode == TestMode.LIVE) {
            Configuration config = Configuration.getGlobalConfiguration();

            ChainedTokenCredentialBuilder builder
                = new ChainedTokenCredentialBuilder().addLast(new EnvironmentCredentialBuilder().build())
                    .addLast(new AzureCliCredentialBuilder().build())
                    .addLast(new AzureDeveloperCliCredentialBuilder().build());

            String serviceConnectionId = config.get("AZURESUBSCRIPTION_SERVICE_CONNECTION_ID");
            String clientId = config.get("AZURESUBSCRIPTION_CLIENT_ID");
            String tenantId = config.get("AZURESUBSCRIPTION_TENANT_ID");
            String systemAccessToken = config.get("SYSTEM_ACCESSTOKEN");

            if (!CoreUtils.isNullOrEmpty(serviceConnectionId)
                && !CoreUtils.isNullOrEmpty(clientId)
                && !CoreUtils.isNullOrEmpty(tenantId)
                && !CoreUtils.isNullOrEmpty(systemAccessToken)) {

                builder.addLast(new AzurePipelinesCredentialBuilder().systemAccessToken(systemAccessToken)
                    .clientId(clientId)
                    .tenantId(tenantId)
                    .serviceConnectionId(serviceConnectionId)
                    .build());
            }

            builder.addLast(new AzurePowerShellCredentialBuilder().build());

            return builder.build();
        } else { //playback or not set
            return new MockTokenCredential();
        }
    }

    // todo (isbr): https://github.com/Azure/azure-sdk-for-java/pull/45202#pullrequestreview-2915149773
    protected static final class PagingTimeoutTestClient implements HttpClient {
        private final Queue<String> responses = new java.util.LinkedList<>();

        private enum PageType {
            LIST_BLOBS, FIND_BLOBS, LIST_CONTAINERS
        }

        public PagingTimeoutTestClient() {
        }

        public PagingTimeoutTestClient addListBlobsResponses(int totalResourcesExpected, int maxResourcesPerPage,
            boolean isHierarchical) {
            return addPagedResponses(totalResourcesExpected, maxResourcesPerPage, PageType.LIST_BLOBS, isHierarchical);
        }

        public PagingTimeoutTestClient addFindBlobsResponses(int totalResourcesExpected, int maxResourcesPerPage) {
            return addPagedResponses(totalResourcesExpected, maxResourcesPerPage, PageType.FIND_BLOBS, false);
        }

        public PagingTimeoutTestClient addListContainersResponses(int totalResourcesExpected, int maxResourcesPerPage) {
            return addPagedResponses(totalResourcesExpected, maxResourcesPerPage, PageType.LIST_CONTAINERS, false);
        }

        private PagingTimeoutTestClient addPagedResponses(int totalResourcesExpected, int maxResourcesPerPage,
            PageType pageType, boolean isHierarchical) {
            int totalPagesExpected = (int) Math.ceil((double) totalResourcesExpected / maxResourcesPerPage);
            int resourcesAdded = 0;
            for (int pageNum = 0; pageNum < totalPagesExpected; pageNum++) {
                int numberOfElementsOnThisPage = Math.min(maxResourcesPerPage, totalResourcesExpected - resourcesAdded);
                resourcesAdded += numberOfElementsOnThisPage;

                try {
                    responses.add(buildXmlPage(pageNum, maxResourcesPerPage, totalPagesExpected,
                        numberOfElementsOnThisPage, pageType, isHierarchical));
                } catch (Exception e) {
                    throw new RuntimeException("Failed to generate XML for paged response", e);
                }
            }
            return this;
        }

        private String buildXmlPage(int pageNum, int maxResourcesPerPage, int totalPagesExpected,
            int numberOfElementsOnThisPage, PageType pageType, boolean isHierarchicalForBlobs) throws Exception {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            XmlWriter xmlWriter = XmlWriter.toStream(output);

            String elementType;
            Callable<Void> additionalElements = null;

            switch (pageType) {
                case LIST_BLOBS:
                    elementType = "Blob";
                    startXml(pageNum, xmlWriter, () -> {
                        xmlWriter.writeStringAttribute("ContainerName", "foo");
                        return null;
                    });
                    xmlWriter.writeStringElement("MaxResults", String.valueOf(maxResourcesPerPage));
                    if (isHierarchicalForBlobs) {
                        xmlWriter.writeStringElement("Delimiter", "/");
                    }
                    break;

                case FIND_BLOBS:
                    elementType = "Blob";
                    additionalElements = () -> {
                        xmlWriter.writeStringElement("ContainerName", "foo");

                        // Write Tags
                        xmlWriter.writeStartElement("Tags");
                        xmlWriter.writeStartElement("TagSet");
                        xmlWriter.writeStartElement("Tag");
                        xmlWriter.writeStringElement("Key", "dummyKey");
                        xmlWriter.writeStringElement("Value", "dummyValue");
                        xmlWriter.writeEndElement(); // End Tag
                        xmlWriter.writeEndElement(); // End TagSet
                        xmlWriter.writeEndElement(); // End Tags
                        return null;
                    };
                    startXml(pageNum, xmlWriter, null);
                    xmlWriter.writeStringElement("Where", "\"dummyKey\"='dummyValue'");
                    xmlWriter.writeStringElement("MaxResults", String.valueOf(maxResourcesPerPage));
                    break;

                case LIST_CONTAINERS:
                    elementType = "Container";
                    startXml(pageNum, xmlWriter, null);
                    xmlWriter.writeStringElement("MaxResults", String.valueOf(maxResourcesPerPage));
                    break;

                default:
                    throw new IllegalArgumentException("Unknown PageType: " + pageType);
            }

            writeGenericListElement(xmlWriter, elementType, numberOfElementsOnThisPage, additionalElements);
            endXml(pageNum, xmlWriter, totalPagesExpected); // This calls flush

            return output.toString();
        }

        private void startXml(int pageNum, XmlWriter xmlWriter, Callable<Void> additionalAttributes) throws Exception {
            xmlWriter.writeStartDocument();
            xmlWriter.writeStartElement("EnumerationResults");
            xmlWriter.writeStringAttribute("ServiceEndpoint", "https://account.blob.core.windows.net/");

            if (additionalAttributes != null) {
                additionalAttributes.call();
            }

            // Write marker if not first page
            if (pageNum != 0) {
                xmlWriter.writeStringElement("Marker", "MARKER--");
            }
        }

        private void endXml(int pageNum, XmlWriter xmlWriter, int totalPagesExpected) throws XMLStreamException {
            // Write NextMarker
            if (pageNum == totalPagesExpected - 1) {
                xmlWriter.writeStringElement("NextMarker", null);
            } else {
                xmlWriter.writeStringElement("NextMarker", "MARKER--");
            }

            xmlWriter.writeEndElement(); // End EnumerationResults
            xmlWriter.flush();
        }

        private void writeGenericListElement(XmlWriter xmlWriter, String elementType, int numberOfElementsOnThisPage,
            Callable<Void> additionalElements) throws Exception {
            // Start elementType + s
            xmlWriter.writeStartElement(elementType + "s");

            // Write  entries
            for (int i = 0; i < numberOfElementsOnThisPage; i++) {
                xmlWriter.writeStartElement(elementType); // Start elementType
                xmlWriter.writeStringElement("Name", elementType.toLowerCase());

                if (additionalElements != null) {
                    additionalElements.call();
                }

                xmlWriter.writeEndElement(); // End elementType
            }

            xmlWriter.writeEndElement(); // End elementType + s
        }

        @Override
        public Mono<HttpResponse> send(HttpRequest request) {
            HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/xml");
            HttpResponse response
                = new MockHttpResponse(request, 200, headers, responses.poll().getBytes(StandardCharsets.UTF_8));

            int requestDelaySeconds = 4;
            return Mono.delay(Duration.ofSeconds(requestDelaySeconds)).then(Mono.just(response));
        }
    }

    protected static void validatePropsSet(BlobServiceProperties sent, BlobServiceProperties received) {
        validatePropsSet(sent, received, true);
    }

    protected static void validatePropsSet(BlobServiceProperties sent, BlobServiceProperties received,
        boolean isStaticWebsite) {
        assertEquals(sent.getLogging().isRead(), received.getLogging().isRead());
        assertEquals(sent.getLogging().isWrite(), received.getLogging().isWrite());
        assertEquals(sent.getLogging().isDelete(), received.getLogging().isDelete());
        assertEquals(sent.getLogging().getVersion(), received.getLogging().getVersion());
        assertEquals(sent.getLogging().getRetentionPolicy().isEnabled(),
            received.getLogging().getRetentionPolicy().isEnabled());
        assertEquals(sent.getLogging().getRetentionPolicy().getDays(),
            received.getLogging().getRetentionPolicy().getDays());
        assertEquals(sent.getCors().size(), received.getCors().size());
        assertEquals(sent.getCors().get(0).getAllowedMethods(), received.getCors().get(0).getAllowedMethods());
        assertEquals(sent.getCors().get(0).getAllowedHeaders(), received.getCors().get(0).getAllowedHeaders());
        assertEquals(sent.getCors().get(0).getAllowedOrigins(), received.getCors().get(0).getAllowedOrigins());
        assertEquals(sent.getCors().get(0).getExposedHeaders(), received.getCors().get(0).getExposedHeaders());
        assertEquals(sent.getCors().get(0).getMaxAgeInSeconds(), received.getCors().get(0).getMaxAgeInSeconds());
        assertEquals(sent.getDefaultServiceVersion(), received.getDefaultServiceVersion());
        assertEquals(sent.getHourMetrics().isEnabled(), received.getHourMetrics().isEnabled());
        assertEquals(sent.getHourMetrics().isIncludeApis(), received.getHourMetrics().isIncludeApis());
        assertEquals(sent.getHourMetrics().getRetentionPolicy().isEnabled(),
            received.getHourMetrics().getRetentionPolicy().isEnabled());
        assertEquals(sent.getHourMetrics().getRetentionPolicy().getDays(),
            received.getHourMetrics().getRetentionPolicy().getDays());
        assertEquals(sent.getHourMetrics().getVersion(), received.getHourMetrics().getVersion());
        assertEquals(sent.getMinuteMetrics().isEnabled(), received.getMinuteMetrics().isEnabled());
        assertEquals(sent.getMinuteMetrics().isIncludeApis(), received.getMinuteMetrics().isIncludeApis());
        assertEquals(sent.getMinuteMetrics().getRetentionPolicy().isEnabled(),
            received.getMinuteMetrics().getRetentionPolicy().isEnabled());
        assertEquals(sent.getMinuteMetrics().getRetentionPolicy().getDays(),
            received.getMinuteMetrics().getRetentionPolicy().getDays());
        assertEquals(sent.getMinuteMetrics().getVersion(), received.getMinuteMetrics().getVersion());
        assertEquals(sent.getDeleteRetentionPolicy().isEnabled(), received.getDeleteRetentionPolicy().isEnabled());
        assertEquals(sent.getDeleteRetentionPolicy().getDays(), received.getDeleteRetentionPolicy().getDays());
        if (isStaticWebsite) {
            assertEquals(sent.getStaticWebsite().isEnabled(), received.getStaticWebsite().isEnabled());
            assertEquals(sent.getStaticWebsite().getIndexDocument(), received.getStaticWebsite().getIndexDocument());
            assertEquals(sent.getStaticWebsite().getErrorDocument404Path(),
                received.getStaticWebsite().getErrorDocument404Path());
        }
    }

    public static HttpPipelinePolicy getAddHeadersAndQueryPolicy(Map<String, String> requestHeaders,
        Map<String, String> requestQueryParams) {
        // Create policy to add headers and query params to request
        return (context, next) -> {
            // Add request headers
            for (Map.Entry<String, String> entry : requestHeaders.entrySet()) {
                context.getHttpRequest().setHeader(HttpHeaderName.fromString(entry.getKey()), entry.getValue());
            }

            // Add query parameters
            String extraQuery = requestQueryParams.entrySet()
                .stream()
                .map(e -> Utility.urlEncode(e.getKey()) + "=" + Utility.urlEncode(e.getValue()))
                .collect(Collectors.joining("&"));

            String currentUrl = context.getHttpRequest().getUrl().toString();
            context.getHttpRequest().setUrl(currentUrl + "&" + extraQuery);

            return next.process();
        };
    }

    protected static boolean hasOnlyStructuredMessageHeaders(List<HttpHeaders> recordedRequestHeaders) {
        return hasStructuredMessageDownloadRequestHeaders(recordedRequestHeaders, true);
    }

    protected static boolean hasStructuredMessageDownloadRequestHeaders(HttpHeaders recordedRequestHeaders) {
        if (recordedRequestHeaders == null || recordedRequestHeaders.getSize() == 0) {
            return false;
        }
        return hasStructuredMessageDownloadRequestHeaders(Collections.singletonList(recordedRequestHeaders), false);
    }

    protected static boolean hasStructuredMessageDownloadResponseHeaders(HttpHeaders headers) {
        return validateBasicHeaders(headers)
            && StructuredMessageConstants.STRUCTURED_BODY_TYPE_VALUE
                .equalsIgnoreCase(headers.getValue(Constants.HeaderConstants.STRUCTURED_BODY_TYPE_HEADER_NAME))
            && hasValidStructuredContentLengthHeader(headers);
    }

    protected static HttpPipelinePolicy getRequestAndResponseHeaderSniffer(String targetUrlPrefix,
        HttpHeaders recordedRequestHeaders, HttpHeaders recordedResponseHeaders) {
        return getRequestAndResponseHeaderSniffer(targetUrlPrefix, headers -> {
            synchronized (recordedRequestHeaders) {
                recordedRequestHeaders.setAllHttpHeaders(headers);
            }
        }, recordedResponseHeaders);
    }

    protected static HttpPipelinePolicy getRequestAndResponseHeaderSniffer(String targetUrlPrefix,
        List<HttpHeaders> recordedRequestHeaders, HttpHeaders recordedResponseHeaders) {
        return getRequestAndResponseHeaderSniffer(targetUrlPrefix, recordedRequestHeaders::add,
            recordedResponseHeaders);
    }

    private static HttpPipelinePolicy getRequestAndResponseHeaderSniffer(String targetUrlPrefix,
        Consumer<HttpHeaders> requestRecorder, HttpHeaders recordedResponseHeaders) {
        return new HttpPipelinePolicy() {
            @Override
            public HttpPipelinePosition getPipelinePosition() {
                return HttpPipelinePosition.PER_RETRY;
            }

            @Override
            public Mono<HttpResponse> process(HttpPipelineCallContext context, HttpPipelineNextPolicy next) {
                requestRecorder.accept(context.getHttpRequest().getHeaders());
                return next.process().map(response -> {
                    if (response.getRequest().getHttpMethod() == HttpMethod.GET
                        && response.getRequest().getUrl().toString().startsWith(targetUrlPrefix)) {
                        synchronized (recordedResponseHeaders) {
                            recordedResponseHeaders.setAllHttpHeaders(response.getHeaders());
                        }
                    }
                    return response;
                });
            }
        };
    }

    /**
     * Creates a wire tap that records each GET of {@code blobName} sent on the wire, keyed by download range, as
     * {@code <Session|Bearer>[+StructuredMessage]}. A session rejected with 401 is resent with a bearer token, so a
     * fallback appears as an additional Bearer attempt for the same range.
     *
     * @param blobName The name of the blob whose downloads are recorded.
     * @param attemptsByRange The map that receives the recorded attempts.
     * @return The recording HTTP client.
     */
    protected WireTapHttpClient getBlobDownloadAttemptRecorder(String blobName,
        Map<String, List<String>> attemptsByRange) {
        return new WireTapHttpClient(getHttpClient(), request -> {
            String auth = request.getHeaders().getValue(HttpHeaderName.AUTHORIZATION);
            String path = request.getUrl().getPath();
            String query = request.getUrl().getQuery();
            if (auth == null
                || request.getHttpMethod() != HttpMethod.GET
                || path == null
                || !path.endsWith("/" + blobName)
                || (query != null && query.contains("comp="))) {
                return;
            }
            String range = request.getHeaders().getValue(HttpHeaderName.fromString("x-ms-range"));
            if (range == null) {
                range = request.getHeaders().getValue(HttpHeaderName.RANGE);
            }
            String attempt = (auth.startsWith("Session ") ? "Session" : "Bearer")
                + (request.getHeaders().getValue(Constants.HeaderConstants.STRUCTURED_BODY_TYPE_HEADER_NAME) == null
                    ? ""
                    : "+StructuredMessage");
            synchronized (attemptsByRange) {
                attemptsByRange.computeIfAbsent(range == null ? "<no range>" : range, ignored -> new ArrayList<>())
                    .add(attempt);
            }
        });
    }

    /**
     * Asserts that the download was split into multiple ranges and that every recorded attempt matches
     * {@code expectedAttempt}, so a rejected session that fell back to bearer auth fails the check.
     *
     * @param attemptsByRange Attempts recorded by {@link #getBlobDownloadAttemptRecorder(String, Map)}.
     * @param expectedAttempt The attempt every request must match, such as {@code Session+StructuredMessage}.
     */
    protected static void assertEveryDownloadAttempt(Map<String, List<String>> attemptsByRange,
        String expectedAttempt) {
        synchronized (attemptsByRange) {
            assertTrue(attemptsByRange.size() > 1, "Expected multiple chunked download ranges; saw " + attemptsByRange);
            assertTrue(attemptsByRange.values().stream().flatMap(List::stream).allMatch(expectedAttempt::equals),
                "Expected every download attempt to be " + expectedAttempt + "; saw " + attemptsByRange);
        }
    }

    protected static boolean hasStructuredMessageDownloadRequestHeaders(List<HttpHeaders> recordedRequestHeaders,
        boolean requireStructuredContentLength) {
        if (recordedRequestHeaders == null || recordedRequestHeaders.isEmpty()) {
            return false;
        }
        // Only consider requests where any of the structured-message or CRC64-related headers is present.
        List<HttpHeaders> headersWithContentValidation = recordedRequestHeaders.stream().filter(headers -> {
            String bodyType = headers.getValue(Constants.HeaderConstants.STRUCTURED_BODY_TYPE_HEADER_NAME);
            String contentLength = headers.getValue(Constants.HeaderConstants.STRUCTURED_CONTENT_LENGTH_HEADER_NAME);
            String contentCrc64 = headers.getValue(Constants.HeaderConstants.CONTENT_CRC64_HEADER_NAME);
            return bodyType != null || contentLength != null || contentCrc64 != null;
        }).collect(Collectors.toList());
        // If no requests had any content-validation headers at all, we cannot claim structured-message was applied.
        if (headersWithContentValidation.isEmpty()) {
            return false;
        }
        // All requests that used any content-validation header must be consistent structured-message requests.
        return headersWithContentValidation.stream().allMatch(headers -> {
            String bodyType = headers.getValue(Constants.HeaderConstants.STRUCTURED_BODY_TYPE_HEADER_NAME);
            String contentLength = headers.getValue(Constants.HeaderConstants.STRUCTURED_CONTENT_LENGTH_HEADER_NAME);
            String contentCrc64 = headers.getValue(Constants.HeaderConstants.CONTENT_CRC64_HEADER_NAME);
            if (!StructuredMessageConstants.STRUCTURED_BODY_TYPE_VALUE.equals(bodyType) || contentCrc64 != null) {
                return false;
            }
            if (!requireStructuredContentLength) {
                return true;
            }
            // Require non-blank content length that parses as non-negative long (same format as policy uses).
            // Rejects empty string, whitespace, or non-numeric values so we never return true when
            // structured message was not actually applied.
            if (contentLength == null || contentLength.trim().isEmpty()) {
                return false;
            }
            try {
                return Long.parseLong(contentLength.trim()) >= 0;
            } catch (NumberFormatException e) {
                return false;
            }
        });
    }

    protected static boolean hasOnlyCrc64Headers(List<HttpHeaders> recordedRequestHeaders) {
        if (recordedRequestHeaders == null || recordedRequestHeaders.isEmpty()) {
            return false;
        }
        // Only consider requests where any of the structured-message or CRC64-related headers is present.
        List<HttpHeaders> headersWithContentValidation = recordedRequestHeaders.stream().filter(headers -> {
            String bodyType = headers.getValue(Constants.HeaderConstants.STRUCTURED_BODY_TYPE_HEADER_NAME);
            String contentLength = headers.getValue(Constants.HeaderConstants.STRUCTURED_CONTENT_LENGTH_HEADER_NAME);
            String contentCrc64 = headers.getValue(Constants.HeaderConstants.CONTENT_CRC64_HEADER_NAME);
            return bodyType != null || contentLength != null || contentCrc64 != null;
        }).collect(Collectors.toList());
        // If no requests had any content-validation headers at all, we cannot claim CRC64 was applied.
        if (headersWithContentValidation.isEmpty()) {
            return false;
        }
        // All requests that used any content-validation header must be consistent CRC64-only requests.
        return headersWithContentValidation.stream().allMatch(headers -> {
            String contentCrc64 = headers.getValue(Constants.HeaderConstants.CONTENT_CRC64_HEADER_NAME);
            String bodyType = headers.getValue(Constants.HeaderConstants.STRUCTURED_BODY_TYPE_HEADER_NAME);
            String contentLength = headers.getValue(Constants.HeaderConstants.STRUCTURED_CONTENT_LENGTH_HEADER_NAME);
            // Require CRC64 header to be present and non-blank (policy sets Base64-encoded 8 bytes).
            // Reject empty/whitespace so we never return true when CRC64 was not actually applied.
            if (contentCrc64 == null || contentCrc64.trim().isEmpty() || bodyType != null || contentLength != null) {
                return false;
            }
            return true;
        });
    }

    protected static boolean hasNoContentValidationHeaders(List<HttpHeaders> recordedRequestHeaders) {
        if (recordedRequestHeaders == null || recordedRequestHeaders.isEmpty()) {
            return false;
        }
        return recordedRequestHeaders.stream().allMatch(headers -> {
            String bodyType = headers.getValue(Constants.HeaderConstants.STRUCTURED_BODY_TYPE_HEADER_NAME);
            String contentLength = headers.getValue(Constants.HeaderConstants.STRUCTURED_CONTENT_LENGTH_HEADER_NAME);
            String contentCrc64 = headers.getValue(Constants.HeaderConstants.CONTENT_CRC64_HEADER_NAME);
            // All three must be absent (null). If any header is present, even with empty value, we return false.
            return bodyType == null && contentLength == null && contentCrc64 == null;
        });
    }

    /**
     * Creates a BlobClient that records all outgoing request headers into the supplied list.
     * Each test should use its own list so tests can run concurrently.
     */
    protected BlobClient createBlobClientWithRequestSniffer(List<HttpHeaders> recordedRequestHeaders) {
        HttpPipelinePolicy sniffPolicy = (context, next) -> {
            recordedRequestHeaders.add(context.getHttpRequest().getHeaders());
            return next.process();
        };
        BlobServiceClient serviceClient = getServiceClient(ENVIRONMENT.getPrimaryAccount().getCredential(),
            ENVIRONMENT.getPrimaryAccount().getBlobEndpoint(), sniffPolicy);
        return serviceClient.getBlobContainerClient(containerName).getBlobClient(generateBlobName());
    }

    /**
     * Creates a BlobAsyncClient that records all outgoing request headers into the supplied list.
     */
    protected BlobAsyncClient createBlobAsyncClientWithRequestSniffer(List<HttpHeaders> recordedRequestHeaders) {
        HttpPipelinePolicy sniffPolicy = (context, next) -> {
            recordedRequestHeaders.add(context.getHttpRequest().getHeaders());
            return next.process();
        };
        BlobServiceAsyncClient serviceClient = getServiceAsyncClient(ENVIRONMENT.getPrimaryAccount().getCredential(),
            ENVIRONMENT.getPrimaryAccount().getBlobEndpoint(), sniffPolicy);
        return serviceClient.getBlobContainerAsyncClient(containerName).getBlobAsyncClient(generateBlobName());
    }

    /**
     * Creates a BlobClient that records every outgoing request (method, URL, and a snapshot of its headers taken
     * after the content-validation encoding policy has run) and passes the request through to the service. Extra
     * policies (e.g. fault injection) run closer to the wire than the recorder. Used by content-validation tests
     * that must assert which requests carried validation headers and with what values.
     */
    protected BlobClient createBlobClientWithFullRequestSniffer(
        List<ContentValidationTestUtils.RecordedRequest> recorded, HttpPipelinePolicy... extraPolicies) {
        return getServiceClient(ENVIRONMENT.getPrimaryAccount().getCredential(),
            ENVIRONMENT.getPrimaryAccount().getBlobEndpoint(), fullSnifferPolicies(recorded, extraPolicies))
                .getBlobContainerClient(containerName)
                .getBlobClient(generateBlobName());
    }

    /**
     * Async counterpart of {@link #createBlobClientWithFullRequestSniffer(List, HttpPipelinePolicy...)}.
     */
    protected BlobAsyncClient createBlobAsyncClientWithFullRequestSniffer(
        List<ContentValidationTestUtils.RecordedRequest> recorded, HttpPipelinePolicy... extraPolicies) {
        return getServiceAsyncClient(ENVIRONMENT.getPrimaryAccount().getCredential(),
            ENVIRONMENT.getPrimaryAccount().getBlobEndpoint(), fullSnifferPolicies(recorded, extraPolicies))
                .getBlobContainerAsyncClient(containerName)
                .getBlobAsyncClient(generateBlobName());
    }

    private static HttpPipelinePolicy[] fullSnifferPolicies(List<ContentValidationTestUtils.RecordedRequest> recorded,
        HttpPipelinePolicy... extraPolicies) {
        HttpPipelinePolicy sniffPolicy = (context, next) -> {
            HttpRequest request = context.getHttpRequest();
            recorded.add(new ContentValidationTestUtils.RecordedRequest(request.getHttpMethod(),
                request.getUrl().toString(), new HttpHeaders().setAllHttpHeaders(request.getHeaders())));
            return next.process();
        };
        HttpPipelinePolicy[] policies = new HttpPipelinePolicy[extraPolicies.length + 1];
        policies[0] = sniffPolicy;
        System.arraycopy(extraPolicies, 0, policies, 1, extraPolicies.length);
        return policies;
    }

    /**
     * Every tuple keeps payloadBytes <= blockSizeBytes, so the parallel download path issues a single GET (no
     * follow-on range requests for additional blocks), which replays under the test proxy.
     * <p>
     * Sizes are deliberately non-power-of-two (e.g. 7 * KB + 3) and use mixed block ceilings (64 KiB through
     * multi-MiB) to catch alignment and decoder edge cases at structural boundaries (message header, segment
     * footer, message footer); the 4 MiB boundary row exercises the exact service-side default segment length.
     */
    protected static Stream<Arguments> fuzzyParallelDownloadReplayableCases() {
        return Stream.of(Arguments.of(1, 64L * Constants.KB, 1),
            Arguments.of(7 * Constants.KB + 3, 64L * Constants.KB, 1),
            Arguments.of(7 * Constants.KB + 3, 128L * Constants.KB, 4),
            Arguments.of(41 * Constants.KB + 17, 256L * Constants.KB, 1),
            Arguments.of(41 * Constants.KB + 17, 256L * Constants.KB, 8),
            Arguments.of(199 * Constants.KB + 5, 512L * Constants.KB, 2),
            Arguments.of(512 * Constants.KB - 31, 1L * Constants.MB, 8),
            Arguments.of(896 * Constants.KB + 101, 1L * Constants.MB, 6),
            Arguments.of(2 * Constants.MB - 1, 4L * Constants.MB, 4),
            Arguments.of(2 * Constants.MB + 33, 4L * Constants.MB, 1),
            Arguments.of(4 * Constants.MB - 1, 4L * Constants.MB, 2),
            Arguments.of(4 * Constants.MB, 4L * Constants.MB, 1),
            Arguments.of(4 * Constants.MB, 7L * Constants.MB + 919, 3));
    }

    /**
     * Every tuple keeps payloadBytes <= segmentBytes, so the parallel upload path issues a single Put Blob (no
     * Put Block IDs), which replays under the test proxy unlike staging-heavy cases.
     * <p>
     * Sizes are deliberately non-power-of-two (e.g. 7 * KB + 3) and use mixed segment ceilings (64 KiB
     * through multi-MiB) to catch alignment and buffer edge cases; rows include the exact 4 MiB service boundary
     * and several concurrency values (1–8) to exercise parallel request fan-out without live-only staging.
     */
    protected static Stream<Arguments> fuzzyParallelUploadPutBlobReplayableCases() {
        return Stream.of(Arguments.of(7 * Constants.KB + 3, 64L * Constants.KB, 1),
            Arguments.of(7 * Constants.KB + 3, 128L * Constants.KB, 4),
            Arguments.of(41 * Constants.KB + 17, 256L * Constants.KB, 1),
            Arguments.of(41 * Constants.KB + 17, 256L * Constants.KB, 8),
            Arguments.of(199 * Constants.KB + 5, 512L * Constants.KB, 2),
            Arguments.of(512 * Constants.KB - 31, 1L * Constants.MB, 8),
            Arguments.of(896 * Constants.KB + 101, 1L * Constants.MB, 6),
            Arguments.of(4 * Constants.MB, 4L * Constants.MB, 1),
            Arguments.of(4 * Constants.MB, 7L * Constants.MB + 919, 3));
    }

    /**
     * payloadBytes > blockSizeBytes but totals stay in the hundreds of KiB, so downloads issue many small ranged
     * GETs even though the blob itself is small. Live-only because chunked range GETs across many tiny requests
     * produce per-block proxy churn similar to the upload-side staging cases.
     * <p>
     * One row pairs a ~200 KiB payload with a 64 KiB block size and moderate concurrency; the other uses a
     * ~512 KiB payload with a 1 KiB block size to force many tiny range GETs (stress decoder framing and
     * scheduling) without the cost of the large multi-part grids.
     */
    protected static Stream<Arguments> fuzzyParallelDownloadSmallMultiPartCases() {
        return Stream.of(Arguments.of(200 * Constants.KB, 64L * Constants.KB, 3),
            Arguments.of(512 * Constants.KB - 31, 1L * Constants.KB, 1));
    }

    /**
     * payloadBytes > segmentBytes, so uploads still go through Put Block staging even though totals are only
     * hundreds of KiB—too small for the proxy when block IDs vary per run.
     * <p>
     * One row pairs a ~200 KiB payload with a 64 KiB segment and moderate concurrency; the other uses a
     * ~512 KiB payload with a 1 KiB segment to force many tiny blocks (stress scheduling and per-block CRC64
     * framing) without the cost of the large multi-part grids.
     */
    protected static Stream<Arguments> fuzzyParallelUploadSmallPayloadStagingCases() {
        return Stream.of(Arguments.of(200 * Constants.KB, 64L * Constants.KB, 3),
            Arguments.of(512 * Constants.KB - 31, 1L * Constants.KB, 1));
    }

    /**
     * payloadBytes > blockSizeBytes and payloadBytes <= 4 * Constants.MB - 1 (the ceiling field), so the blob
     * stays strictly under the 4 MiB single-shot CRC64-header path while downloads remain chunked across
     * multiple range GETs.
     * <p>
     * Values mix MiB/KiB block sizes with offsets (e.g. + 19, - 903) so part counts and last-block lengths are
     * not powers of two; the last rows hug ceiling with awkward divisors in blockSizeBytes to stress remainder
     * handling near the sub-4 MiB limit.
     */
    protected static Stream<Arguments> fuzzyParallelDownloadSubFourMiBCases() {
        final int ceiling = (4 * Constants.MB) - 1;
        return Stream.of(Arguments.of(1 * Constants.MB + 1, 1L * Constants.MB, 1),
            Arguments.of(1 * Constants.MB + 1, 2L * Constants.KB, 8),
            Arguments.of((5 * Constants.MB) / 4 + 19, 256L * Constants.KB, 4),
            Arguments.of(2 * Constants.MB - 903, 1L * Constants.MB, 2),
            Arguments.of(2 * Constants.MB + 33, 1L * Constants.KB, 1),
            Arguments.of(2 * Constants.MB + 33, 1L * Constants.MB, 8),
            Arguments.of((11 * Constants.MB) / 4 - 17, 512L * Constants.KB, 6),
            Arguments.of(3 * Constants.MB - 777, 2L * Constants.MB, 8),
            Arguments.of(3 * Constants.MB - 1, 1L * Constants.MB, 1), Arguments.of(ceiling - 511, 1L * Constants.MB, 4),
            Arguments.of(ceiling - 511, 1L * Constants.MB + 511, 2),
            Arguments.of(ceiling, (long) (ceiling / 7 + 17), 3), Arguments.of(ceiling, (long) (ceiling / 2 + 1), 8));
    }

    /**
     * payloadBytes > segmentBytes and payloadBytes <= 4 * Constants.MB - 1 (the ceiling field), so the blob
     * stays strictly under the 4 MiB transactional CRC64-header path while uploads remain
     * chunked—live-only because of Put Block identity churn.
     * <p>
     * Values mix MiB/KiB segment sizes with offsets (e.g. + 19, - 903) so part counts and last-block
     * lengths are not powers of two; the last rows hug ceiling with awkward divisors in segmentBytes to
     * stress remainder handling near the sub-4 MiB limit.
     */
    protected static Stream<Arguments> fuzzyParallelUploadSub4MiBCases() {
        final int ceiling = (4 * Constants.MB) - 1;
        return Stream.of(Arguments.of(1 * Constants.MB + 1, 1L * Constants.MB, 1),
            Arguments.of(1 * Constants.MB + 1, 2L * Constants.KB, 8),
            Arguments.of((5 * Constants.MB) / 4 + 19, 256L * Constants.KB, 4),
            Arguments.of(2 * Constants.MB - 903, 1L * Constants.MB, 2),
            Arguments.of(2 * Constants.MB + 33, 1L * Constants.KB, 1),
            Arguments.of(2 * Constants.MB + 33, 1L * Constants.MB, 8),
            Arguments.of((11 * Constants.MB) / 4 - 17, 512L * Constants.KB, 6),
            Arguments.of(3 * Constants.MB - 777, 2L * Constants.MB, 8),
            Arguments.of(3 * Constants.MB - 1, 1L * Constants.MB, 1), Arguments.of(ceiling - 511, 1L * Constants.MB, 4),
            Arguments.of(ceiling - 511, 1L * Constants.MB + 511, 2),
            Arguments.of(ceiling, (long) (ceiling / 7 + 17), 3), Arguments.of(ceiling, (long) (ceiling / 2 + 1), 8));
    }

    /**
     * Centers on 4 * Constants.MB - 1, exactly 4 * Constants.MB, and just above 4 MiB, with block sizes spanning
     * KiB through multi-MiB - exercising the SDK/service boundary where single-shot vs chunked range GET and
     * CRC64 header vs structured-message rules flip, while keeping deterministic single-GET coverage in the
     * replayable supplier above.
     * <p>
     * Includes near-boundary payloads (e.g. -8192, +31, +8191 from 4 MiB) so neither total size nor last segment
     * length aligns to typical buffer multiples.
     */
    protected static Stream<Arguments> fuzzyParallelDownloadFourMiBBoundaryCases() {
        final int minus = (4 * Constants.MB) - 1;
        final int plus = (4 * Constants.MB) + 1;
        return Stream.of(Arguments.of(minus, 1L * Constants.MB, 1), Arguments.of(minus, 512L * Constants.KB, 6),
            Arguments.of(minus, 2L * Constants.MB, 8), Arguments.of((4 * Constants.MB) - 8192, 1L * Constants.KB, 4),
            Arguments.of(4 * Constants.MB, (long) (4 * Constants.MB / 2), 8),
            Arguments.of(4 * Constants.MB, 256L * Constants.KB, 2), Arguments.of(plus, 1L * Constants.MB, 1),
            Arguments.of(plus, 2L * Constants.MB, 8), Arguments.of(plus, 1L * Constants.KB, 7),
            Arguments.of((4 * Constants.MB) + 31, 511L * Constants.KB + 409, 4),
            Arguments.of((4 * Constants.MB) + 8191, 3L * Constants.MB - 413, 6));
    }

    /**
     * Centers on 4 * Constants.MB - 1, exactly 4 * Constants.MB, and just above 4 MiB, with segment
     * sizes spanning KiB through multi-MiB—exercising the SDK/service boundary where single-shot vs block staging and
     * CRC64 header vs structured-message rules flip, while keeping deterministic Put Blob coverage in the replayable
     * supplier above.
     * <p>
     * Includes near-boundary payloads (e.g. -8192, +31, +8191 from 4 MiB) so neither total size nor last segment
     * length aligns to typical buffer multiples.
     */
    protected static Stream<Arguments> fuzzyParallelUploadFourMiBBoundaryStagingCases() {
        final int minus = (4 * Constants.MB) - 1;
        final int plus = (4 * Constants.MB) + 1;
        return Stream.of(Arguments.of(minus, 1L * Constants.MB, 1), Arguments.of(minus, 512L * Constants.KB, 6),
            Arguments.of(minus, 2L * Constants.MB, 8), Arguments.of((4 * Constants.MB) - 8192, 1L * Constants.KB, 4),
            Arguments.of(4 * Constants.MB, (long) (4 * Constants.MB / 2), 8),
            Arguments.of(4 * Constants.MB, 256L * Constants.KB, 2), Arguments.of(plus, 1L * Constants.MB, 1),
            Arguments.of(plus, 2L * Constants.MB, 8), Arguments.of(plus, 1L * Constants.KB, 7),
            Arguments.of((4 * Constants.MB) + 31, 511L * Constants.KB + 409, 4),
            Arguments.of((4 * Constants.MB) + 8191, 3L * Constants.MB - 413, 6));
    }

    /**
     * payloadBytes > blockSizeBytes, so downloads always go through multiple ranged GETs (parallel download
     * fan-out) with totals roughly 6-80 MiB. Large enough to exercise the structured-message decoder over
     * multiple HTTP responses, but cheaper than {@link #fuzzyParallelDownloadLargeMultiPartCases}.
     * <p>
     * Block sizes step through common service limits (1-8 MiB, half-MiB tail values); concurrency 1-8 pairs
     * with imbalanced payloads (e.g. 701, 333) to flush merge/retry edge cases.
     */
    protected static Stream<Arguments> fuzzyParallelDownloadMediumMultiPartCases() {
        return Stream.of(Arguments.of(6 * Constants.MB + 701, Constants.MB, 1),
            Arguments.of(6 * Constants.MB + 701, 3L * Constants.MB + 271, 4),
            Arguments.of(9 * Constants.MB + 333, 2L * Constants.MB, 1),
            Arguments.of(9 * Constants.MB + 333, 3L * Constants.MB + 199, 8),
            Arguments.of(12 * Constants.MB + 901, 4L * Constants.MB + 901, 2),
            Arguments.of(14 * Constants.MB, 500L * Constants.KB + 13, 6),
            Arguments.of(18 * Constants.MB - 4021, 5L * Constants.MB - 701, 3),
            Arguments.of(24 * Constants.MB, 8L * Constants.MB, 8),
            Arguments.of(28 * Constants.MB + 56789, 7L * Constants.MB + 13, 2),
            Arguments.of(31 * Constants.MB, 1024L * Constants.KB + 17, 4),
            Arguments.of(40 * Constants.MB + 12345, 7L * Constants.MB + 13, 3),
            Arguments.of(48 * Constants.MB - 777, 5L * Constants.MB + 809L * Constants.KB, 6),
            Arguments.of(56 * Constants.MB + 19, 9L * Constants.MB + 4096, 8),
            Arguments.of(72 * Constants.MB, 4L * Constants.MB + 65536, 8),
            Arguments.of(80 * Constants.MB + 321, 13L * Constants.MB - 3073, 1));
    }

    /**
     * All rows keep payloadBytes > segmentBytes with totals roughly 6–80 MiB—large enough for meaningful parallel
     * block fan-out and structured-message segments, but cheaper than {@link #fuzzyParallelUploadLargeMultiPartCases}.
     * <p>
     * Block sizes step through common service limits (1–8 MiB, half-MiB tail values); concurrency 1–8 pairs with
     * imbalanced payloads (e.g. 701, 333) to flush merge/retry edge cases.
     */
    protected static Stream<Arguments> fuzzyParallelUploadMediumMultiPartCases() {
        return Stream.of(Arguments.of(6 * Constants.MB + 701, Constants.MB, 1),
            Arguments.of(6 * Constants.MB + 701, 3L * Constants.MB + 271, 4),
            Arguments.of(9 * Constants.MB + 333, 2L * Constants.MB, 1),
            Arguments.of(9 * Constants.MB + 333, 3L * Constants.MB + 199, 8),
            Arguments.of(12 * Constants.MB + 901, 4L * Constants.MB + 901, 2),
            Arguments.of(14 * Constants.MB, 500L * Constants.KB + 13, 6),
            Arguments.of(18 * Constants.MB - 4021, 5L * Constants.MB - 701, 3),
            Arguments.of(24 * Constants.MB, 8L * Constants.MB, 8),
            Arguments.of(28 * Constants.MB + 56789, 7L * Constants.MB + 13, 2),
            Arguments.of(31 * Constants.MB, 1024L * Constants.KB + 17, 4),
            Arguments.of(40 * Constants.MB + 12345, 7L * Constants.MB + 13, 3),
            Arguments.of(48 * Constants.MB - 777, 5L * Constants.MB + 809L * Constants.KB, 6),
            Arguments.of(56 * Constants.MB + 19, 9L * Constants.MB + 4096, 8),
            Arguments.of(72 * Constants.MB, 4L * Constants.MB + 65536, 8),
            Arguments.of(80 * Constants.MB + 321, 13L * Constants.MB - 3073, 1));
    }

    /**
     * Stresses high block counts and long-running parallel downloads (~96-320 MiB payloads) with service-realistic
     * block sizes (8-61 MiB class) and heavy concurrency.
     * <p>
     * The final rows use named near-256/288/320 MiB totals with irregular byte tails to keep total bytes and block
     * remainders off common multiples while still bounding runtime for Live-only CI.
     */
    protected static Stream<Arguments> fuzzyParallelDownloadLargeMultiPartCases() {
        final int payload257MiBPlus = (int) (257L * Constants.MB + 18881);
        final int payload288MiBPlus = (int) (288L * Constants.MB + 7777);
        final int payload320MiBPlus = (int) (320L * Constants.MB + 1999);
        return Stream.of(Arguments.of(96 * Constants.MB + 17, 8L * Constants.MB + 511, 2),
            Arguments.of(112 * Constants.MB, 15L * Constants.MB + 4096, 8),
            Arguments.of(128 * Constants.MB + 45673, 17L * Constants.MB - 11264 + 173, 4),
            Arguments.of(160 * Constants.MB + 12345, 12L * Constants.MB + 8192, 8),
            Arguments.of(192 * Constants.MB + 9876, 31L * Constants.MB - 513, 8),
            Arguments.of(224 * Constants.MB, 23L * Constants.MB + 524288, 8),
            Arguments.of(payload257MiBPlus, 61L * Constants.MB + 23L * Constants.KB, 6),
            Arguments.of(payload288MiBPlus, 36L * Constants.MB + 513, 8),
            Arguments.of(payload320MiBPlus, 16L * Constants.MB + 511, 8));
    }

    /**
     * Stresses high block counts and long-running parallel uploads (~96–320 MiB payloads) with service-realistic segment
     * sizes (8–61 MiB class) and heavy concurrency.
     * <p>
     * The final rows use named near-256/288/320 MiB totals with irregular byte tails to keep total bytes and
     * block remainders off common multiples while still bounding runtime for Live-only CI.
     */
    protected static Stream<Arguments> fuzzyParallelUploadLargeMultiPartCases() {
        final int payload257MiBPlus = (int) (257L * Constants.MB + 18881);
        final int payload288MiBPlus = (int) (288L * Constants.MB + 7777);
        final int payload320MiBPlus = (int) (320L * Constants.MB + 1999);
        return Stream.of(Arguments.of(96 * Constants.MB + 17, 8L * Constants.MB + 511, 2),
            Arguments.of(112 * Constants.MB, 15L * Constants.MB + 4096, 8),
            Arguments.of(128 * Constants.MB + 45673, 17L * Constants.MB - 11264 + 173, 4),
            Arguments.of(160 * Constants.MB + 12345, 12L * Constants.MB + 8192, 8),
            Arguments.of(192 * Constants.MB + 9876, 31L * Constants.MB - 513, 8),
            Arguments.of(224 * Constants.MB, 23L * Constants.MB + 524288, 8),
            Arguments.of(payload257MiBPlus, 61L * Constants.MB + 23L * Constants.KB, 6),
            Arguments.of(payload288MiBPlus, 36L * Constants.MB + 513, 8),
            Arguments.of(payload320MiBPlus, 16L * Constants.MB + 511, 8));
    }

    /**
     * Single ~1 GiB download with high concurrency and an awkward (non-aligned) tail to exercise the structured
     * message decoder under a sustained, fan-out-heavy parallel download. Live-only and file-backed so payload
     * never materializes twice in heap.
     */
    protected static Stream<Arguments> fuzzyParallelDownloadOneGiBCases() {
        return Stream.of(Arguments.of((int) (1L * Constants.GB + 1377), 16L * Constants.MB + 511, 8));
    }

    private static boolean hasValidStructuredContentLengthHeader(HttpHeaders headers) {
        String structuredContentLength = headers.getValue("x-ms-structured-content-length");
        if (CoreUtils.isNullOrEmpty(structuredContentLength)
            || CoreUtils.isNullOrEmpty(structuredContentLength.trim())) {
            return false;
        }
        try {
            return Long.parseLong(structuredContentLength.trim()) >= 0;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    protected static String describeRanges(List<BlobLayoutRange> ranges) {
        if (ranges == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < ranges.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            BlobLayoutRange r = ranges.get(i);
            sb.append("{offset=")
                .append(r.getRange().getOffset())
                .append(", length=")
                .append(r.getRange().getLength())
                .append(", endpoint=")
                .append(r.getEndpoint())
                .append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    protected static void assertLayoutCoversWindow(List<BlobLayoutRange> ranges, long windowStart,
        long windowEndInclusive, String accountHost) {
        String desc = describeRanges(ranges);
        assertNotNull(ranges, "ranges must not be null; " + desc);
        assertFalse(ranges.isEmpty(), "ranges must not be empty; " + desc);

        long firstOffset = ranges.get(0).getRange().getOffset();
        assertTrue(firstOffset <= windowStart,
            "First range offset " + firstOffset + " must be <= windowStart " + windowStart + "; " + desc);

        long nextOffset = firstOffset;
        boolean unbounded = false;

        for (int i = 0; i < ranges.size(); i++) {
            BlobLayoutRange r = ranges.get(i);
            long offset = r.getRange().getOffset();
            Long length = r.getRange().getLength();

            assertEquals(nextOffset, offset,
                "Range " + i + " must start at " + nextOffset + " but offset was " + offset + "; " + desc);

            URI endpoint = r.getEndpoint();
            assertNotNull(endpoint, "endpoint at range " + i + " must not be null; " + desc);
            String host = endpoint.getHost();
            assertNotNull(host, "host parsed from endpoint '" + endpoint + "' must not be null; " + desc);
            assertFalse(host.isEmpty(), "host parsed from endpoint '" + endpoint + "' must not be empty; " + desc);
            assertFalse(accountHost.equalsIgnoreCase(host),
                "backend host '" + host + "' must not equal account host '" + accountHost + "'; " + desc);

            if (length == null) {
                // Null length means this range is unbounded; coverage through the end of the blob is satisfied.
                unbounded = true;
                break;
            }
            nextOffset = offset + length;
        }

        if (!unbounded) {
            // nextOffset is the exclusive end of coverage; last covered byte = nextOffset - 1.
            assertTrue(nextOffset > windowEndInclusive, "Coverage ends at byte " + (nextOffset - 1)
                + " but windowEndInclusive is " + windowEndInclusive + "; " + desc);
        }
    }

    protected static List<BlobLayoutRange> collectLayoutRanges(Iterable<PagedResponse<BlobLayoutRange>> pages) {
        List<BlobLayoutRange> result = new ArrayList<>();
        for (PagedResponse<BlobLayoutRange> page : pages) {
            result.addAll(page.getValue());
        }
        return result;
    }

    protected static Stream<Arguments> requestPrioritySupplier() {
        return Stream.of(Arguments.of((Integer) null), Arguments.of(-1), Arguments.of(0), Arguments.of(5),
            Arguments.of(7), Arguments.of(8));
    }

    protected static void assertRequestPriorities(List<HttpRequest> requests, Integer requestPriority,
        int minimumRequests) {
        assertTrue(requests.size() >= minimumRequests,
            "Expected at least " + minimumRequests + " requests but observed " + requests.size());
        String expected = requestPriority == null ? null : requestPriority.toString();
        for (HttpRequest request : requests) {
            assertEquals(expected, request.getHeaders().getValue(REQUEST_PRIORITY),
                "Unexpected " + REQUEST_PRIORITY + " on " + request.getHttpMethod() + " " + request.getUrl());
        }
    }

    protected static void assertResponsePriority(Response<?> response, Integer requestPriority) {
        String effectivePriority
            = String.valueOf(requestPriority != null && requestPriority >= 0 && requestPriority <= 7
                ? requestPriority
                : DEFAULT_SERVICE_PRIORITY);
        assertEquals(effectivePriority, response.getHeaders().getValue(REQUEST_PRIORITY),
            "Unexpected effective priority on " + response.getRequest().getHttpMethod() + " "
                + response.getRequest().getUrl());
    }

}
