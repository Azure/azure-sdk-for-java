// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.data.tables;

import com.azure.core.credential.TokenCredential;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipelineCallContext;
import com.azure.core.http.HttpPipelineNextPolicy;
import com.azure.core.http.HttpPipelinePosition;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.policy.HttpPipelinePolicy;
import com.azure.core.test.InterceptorManager;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.models.TestProxyRequestMatcher;
import com.azure.core.test.models.TestProxySanitizer;
import com.azure.core.test.models.TestProxySanitizerType;
import com.azure.core.test.models.TestProxyRequestMatcher.TestProxyRequestMatcherType;
import com.azure.core.test.utils.MockTokenCredential;
import com.azure.core.util.Configuration;
import com.azure.core.util.CoreUtils;
import com.azure.core.util.DateTimeRfc1123;
import com.azure.data.tables.models.TableErrorCode;
import com.azure.data.tables.models.TableServiceError;
import com.azure.data.tables.models.TableServiceException;
import com.azure.data.tables.models.TableServiceProperties;
import com.azure.identity.AzurePowerShellCredentialBuilder;
import com.azure.identity.DefaultAzureCredentialBuilder;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Common test utilities.
 */
public final class TestUtils {
    private static final Duration STORAGE_TABLE_DATA_PLANE_READINESS_TIMEOUT = Duration.ofMinutes(2);
    private static final Duration STORAGE_TABLE_DATA_PLANE_POLL_INTERVAL = Duration.ofSeconds(5);

    /**
     * Private constructor so this class cannot be instantiated.
     */
    private TestUtils() {
    }

    private static final String URL_REGEX = "(?<=http:\\/\\/|https:\\/\\/)([^\\/?]+)";

    /**
     * Gets the connection string for running tests.
     *
     * @param isPlaybackMode {@code true} if the code is not running against a live service. false otherwise.
     *
     * @return The corresponding connection string.
     */
    public static String getConnectionString(boolean isPlaybackMode) {
        return isPlaybackMode
            ? "DefaultEndpointsProtocol=https;AccountName=dummyAccount;AccountKey=xyzDummy;EndpointSuffix=core.windows.net"
            : Configuration.getGlobalConfiguration().get("TABLES_CONNECTION_STRING");
    }

    /**
     * Retrieve the appropriate TokenCredential based on the test mode.
     *
     * @param interceptorManager the interceptor manager
     * @return The appropriate token credential
     */
    public static TokenCredential getTestTokenCredential(InterceptorManager interceptorManager) {
        if (interceptorManager.isLiveMode()) {
            return new AzurePowerShellCredentialBuilder().build();
        } else if (interceptorManager.isRecordMode()) {
            return new DefaultAzureCredentialBuilder().build();
        } else {
            return new MockTokenCredential();
        }
    }

    static void waitForStorageTableEntityAccess(Function<Duration, ? extends Mono<?>> probe) {
        waitForStorageTableEntityAccess(probe, STORAGE_TABLE_DATA_PLANE_READINESS_TIMEOUT,
            STORAGE_TABLE_DATA_PLANE_POLL_INTERVAL);
    }

    static void waitForStorageTableEntityAccess(Function<Duration, ? extends Mono<?>> probe, Duration timeout,
        Duration pollInterval) {
        final long deadline = System.nanoTime() + timeout.toNanos();
        TableServiceException lastAuthorizationException = null;

        while (true) {
            long remaining = deadline - System.nanoTime();
            if (remaining < TimeUnit.MILLISECONDS.toNanos(1)) {
                throw new IllegalStateException("Timed out waiting for Storage Table entity access.",
                    lastAuthorizationException);
            }

            try {
                Duration attemptTimeout = Duration.ofNanos(remaining);
                probe.apply(attemptTimeout).block(attemptTimeout);
                return;
            } catch (TableServiceException exception) {
                int statusCode = exception.getResponse().getStatusCode();
                TableServiceError error = exception.getValue();
                if (statusCode == 404
                    && error != null
                    && (TableErrorCode.RESOURCE_NOT_FOUND.equals(error.getErrorCode())
                        || TableErrorCode.ENTITY_NOT_FOUND.equals(error.getErrorCode()))) {
                    return;
                }

                if (statusCode != 403
                    || error == null
                    || !TableErrorCode.AUTHORIZATION_PERMISSION_MISMATCH.equals(error.getErrorCode())) {
                    throw exception;
                }

                lastAuthorizationException = exception;
            }

            remaining = deadline - System.nanoTime();
            if (remaining < TimeUnit.MILLISECONDS.toNanos(1)) {
                throw new IllegalStateException("Timed out waiting for Storage Table entity access.",
                    lastAuthorizationException);
            }

            try {
                TimeUnit.NANOSECONDS.sleep(Math.min(pollInterval.toNanos(), remaining));
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting for Storage Table entity access.",
                    exception);
            }
        }
    }

    /**
     * Gets the endpoint for running tests.
     *
     * @param isPlaybackMode {@code true} if the code is not running against a live service. false otherwise.
     *
     * @return The corresponding endpoint.
     */
    public static String getEndpoint(boolean isPlaybackMode) {
        return isPlaybackMode
            ? "https://dummyAccount.table.core.windows.net/"
            : Configuration.getGlobalConfiguration().get("TABLES_ENDPOINT");
    }

    public static HttpRequest request(String url) throws MalformedURLException {
        return new HttpRequest(HttpMethod.HEAD, new URL(url), new HttpHeaders().put("Content-Length", "0"),
            Flux.empty());
    }

    public static final class FreshDateTestClient implements HttpClient {
        private DateTimeRfc1123 firstDate;

        @Override
        public Mono<HttpResponse> send(HttpRequest request) {
            if (firstDate == null) {
                firstDate = convertToDateObject(request.getHeaders().getValue("Date"));

                return Mono.error(new IOException("IOException!"));
            }

            assert !firstDate.equals(convertToDateObject(request.getHeaders().getValue("Date")));

            return Mono.just(new MockHttpResponse(request, 200));
        }

        private static DateTimeRfc1123 convertToDateObject(String dateHeader) {
            if (CoreUtils.isNullOrEmpty(dateHeader)) {
                throw new RuntimeException("Failed to set 'Date' header.");
            }

            return new DateTimeRfc1123(dateHeader);
        }
    }

    static class PerCallPolicy implements HttpPipelinePolicy {
        @Override
        public Mono<HttpResponse> process(HttpPipelineCallContext context, HttpPipelineNextPolicy next) {
            context.getHttpRequest().setHeader("Custom-Header", "Some Value");
            return next.process();
        }

        @Override
        public HttpPipelinePosition getPipelinePosition() {
            return HttpPipelinePosition.PER_CALL;
        }
    }

    static class PerRetryPolicy implements HttpPipelinePolicy {
        @Override
        public Mono<HttpResponse> process(HttpPipelineCallContext context, HttpPipelineNextPolicy next) {
            context.getHttpRequest().setHeader("Custom-Header", "Some Value");
            return next.process();
        }
    }

    static void assertPropertiesEquals(TableServiceProperties expected, TableServiceProperties actual) {
        if (expected.getLogging() != null && actual.getLogging() != null) {
            assertEquals(expected.getLogging().isReadLogged(), actual.getLogging().isReadLogged());
            assertEquals(expected.getLogging().isDeleteLogged(), actual.getLogging().isDeleteLogged());
            assertEquals(expected.getLogging().isWriteLogged(), actual.getLogging().isWriteLogged());
            assertEquals(expected.getLogging().getAnalyticsVersion(), actual.getLogging().getAnalyticsVersion());

            if (expected.getLogging().getRetentionPolicy() != null
                && actual.getLogging().getRetentionPolicy() != null) {

                assertEquals(expected.getLogging().getRetentionPolicy().getDaysToRetain(),
                    actual.getLogging().getRetentionPolicy().getDaysToRetain());
                assertEquals(expected.getLogging().getRetentionPolicy().isEnabled(),
                    actual.getLogging().getRetentionPolicy().isEnabled());
            } else {
                assertNull(expected.getLogging().getRetentionPolicy());
                assertNull(actual.getLogging().getRetentionPolicy());
            }
        } else {
            assertNull(expected.getLogging());
            assertNull(actual.getLogging());
        }

        if (expected.getCorsRules() != null && actual.getCorsRules() != null) {
            assertEquals(expected.getCorsRules().size(), actual.getCorsRules().size());

            for (int i = 0; i < expected.getCorsRules().size(); i++) {
                assertEquals(expected.getCorsRules().get(i).getAllowedMethods(),
                    actual.getCorsRules().get(i).getAllowedMethods());
                assertEquals(expected.getCorsRules().get(i).getAllowedHeaders(),
                    actual.getCorsRules().get(i).getAllowedHeaders());
                assertEquals(expected.getCorsRules().get(i).getAllowedOrigins(),
                    actual.getCorsRules().get(i).getAllowedOrigins());
                assertEquals(expected.getCorsRules().get(i).getExposedHeaders(),
                    actual.getCorsRules().get(i).getExposedHeaders());
                assertEquals(expected.getCorsRules().get(i).getMaxAgeInSeconds(),
                    actual.getCorsRules().get(i).getMaxAgeInSeconds());
            }
        } else {
            assertNull(expected.getCorsRules());
            assertNull(actual.getCorsRules());
        }

        if (expected.getHourMetrics() != null && actual.getHourMetrics() != null) {
            assertEquals(expected.getHourMetrics().isEnabled(), actual.getHourMetrics().isEnabled());
            assertEquals(expected.getHourMetrics().isIncludeApis(), actual.getHourMetrics().isIncludeApis());
            assertEquals(expected.getHourMetrics().getVersion(), actual.getHourMetrics().getVersion());

            if (expected.getHourMetrics().getTableServiceRetentionPolicy() != null
                && actual.getHourMetrics().getTableServiceRetentionPolicy() != null) {

                assertEquals(expected.getHourMetrics().getTableServiceRetentionPolicy().isEnabled(),
                    actual.getHourMetrics().getTableServiceRetentionPolicy().isEnabled());
                assertEquals(expected.getHourMetrics().getTableServiceRetentionPolicy().getDaysToRetain(),
                    actual.getHourMetrics().getTableServiceRetentionPolicy().getDaysToRetain());
            } else {
                assertNull(expected.getHourMetrics().getTableServiceRetentionPolicy());
                assertNull(actual.getHourMetrics().getTableServiceRetentionPolicy());
            }
        } else {
            assertNull(expected.getHourMetrics());
            assertNull(actual.getHourMetrics());
        }

        if (expected.getMinuteMetrics() != null && actual.getMinuteMetrics() != null) {
            assertEquals(expected.getMinuteMetrics().isEnabled(), actual.getMinuteMetrics().isEnabled());
            assertEquals(expected.getMinuteMetrics().isIncludeApis(), actual.getMinuteMetrics().isIncludeApis());
            assertEquals(expected.getMinuteMetrics().getVersion(), actual.getMinuteMetrics().getVersion());

            if (expected.getMinuteMetrics().getTableServiceRetentionPolicy() != null
                && actual.getMinuteMetrics().getTableServiceRetentionPolicy() != null) {

                assertEquals(expected.getMinuteMetrics().getTableServiceRetentionPolicy().isEnabled(),
                    actual.getMinuteMetrics().getTableServiceRetentionPolicy().isEnabled());
                assertEquals(expected.getMinuteMetrics().getTableServiceRetentionPolicy().getDaysToRetain(),
                    actual.getMinuteMetrics().getTableServiceRetentionPolicy().getDaysToRetain());
            } else {
                assertNull(expected.getMinuteMetrics().getTableServiceRetentionPolicy());
                assertNull(actual.getMinuteMetrics().getTableServiceRetentionPolicy());
            }
        } else {
            assertNull(expected.getMinuteMetrics());
            assertNull(actual.getMinuteMetrics());
        }
    }

    static boolean isCosmosTest() {
        Configuration globalConfiguration = Configuration.getGlobalConfiguration();

        return (globalConfiguration.get("TABLES_CONNECTION_STRING") != null
            && globalConfiguration.get("TABLES_CONNECTION_STRING").contains("cosmos.azure.com"))
            || (globalConfiguration.get("TABLES_ENDPOINT") != null
                && globalConfiguration.get("TABLES_ENDPOINT").contains("cosmos.azure.com"));
    }

    public static void addTestProxyTestSanitizersAndMatchers(InterceptorManager interceptorManager) {

        if (interceptorManager.isLiveMode()) {
            return;
        }

        List<TestProxySanitizer> customSanitizers = new ArrayList<>();
        customSanitizers.add(new TestProxySanitizer("content-type", ".* boundary=(?<bound>.*)", "REDACTED",
            TestProxySanitizerType.HEADER).setGroupForReplace("bound"));
        customSanitizers.add(new TestProxySanitizer(".*\\\\?(?<query>.*)", "REDACTED", TestProxySanitizerType.URL)
            .setGroupForReplace("query"));
        customSanitizers.add(new TestProxySanitizer("Location", URL_REGEX, "REDACTED", TestProxySanitizerType.HEADER));
        customSanitizers
            .add(new TestProxySanitizer("DataServiceId", URL_REGEX, "REDACTED", TestProxySanitizerType.HEADER));
        customSanitizers.add(new TestProxySanitizer(URL_REGEX, "REDACTED", TestProxySanitizerType.BODY_REGEX));
        interceptorManager.addSanitizers(customSanitizers);

        if (interceptorManager.isPlaybackMode()) {
            List<TestProxyRequestMatcher> customMatcher = new ArrayList<>();
            customMatcher.add(new TestProxyRequestMatcher(TestProxyRequestMatcherType.BODILESS));
            interceptorManager.addMatchers(customMatcher);
        }
    }
}
