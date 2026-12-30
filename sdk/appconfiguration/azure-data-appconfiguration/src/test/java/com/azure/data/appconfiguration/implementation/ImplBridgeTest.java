// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.data.appconfiguration.implementation;

import com.azure.core.exception.HttpResponseException;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.rest.PagedResponse;
import com.azure.core.http.rest.Response;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.util.Context;
import com.azure.data.appconfiguration.ConfigurationServiceVersion;
import com.azure.data.appconfiguration.implementation.models.KeyValue;
import com.azure.data.appconfiguration.implementation.models.OperationDetails;
import com.azure.data.appconfiguration.implementation.models.OperationState;
import com.azure.data.appconfiguration.models.ConfigurationSetting;
import com.azure.data.appconfiguration.models.ConfigurationSettingsFilter;
import com.azure.data.appconfiguration.models.ConfigurationSnapshot;
import com.azure.data.appconfiguration.models.ConfigurationSnapshotStatus;
import com.azure.data.appconfiguration.models.FeatureFlagConfigurationSetting;
import com.azure.data.appconfiguration.models.SecretReferenceConfigurationSetting;
import com.azure.data.appconfiguration.models.SettingLabel;
import com.azure.data.appconfiguration.models.SnapshotComposition;
import com.azure.json.JsonProviders;
import com.azure.json.JsonReader;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ImplBridgeTest {
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final String ENDPOINT = "https://example.azconfig.io";
    private static final String NEXT_LINK = ENDPOINT + "/kv?after=next&api-version=2023-11-01";
    private static final String MODIFIED = "2026-01-02T03:04:05Z";
    private static final String KEY_VALUE = "{\"key\":\"test\",\"label\":null,\"value\":\"value\","
        + "\"content_type\":\"text/plain\",\"last_modified\":\"" + MODIFIED
        + "\",\"locked\":true,\"etag\":\"etag\",\"tags\":{\"team\":\"sdk\",\"empty\":null},"
        + "\"description\":\"description\",\"future\":{\"nested\":[1,2]}}";
    private static final String SNAPSHOT = "{\"name\":\"snapshot\",\"status\":\"ready\","
        + "\"filters\":[{\"key\":\"test*\",\"label\":null}],\"composition_type\":\"key_label\"," + "\"created\":\""
        + MODIFIED + "\",\"expires\":null,\"retention_period\":3600,"
        + "\"size\":42,\"items_count\":2,\"etag\":\"snapshot-etag\",\"tags\":{\"team\":\"sdk\"},"
        + "\"description\":\"description\",\"future\":{\"nested\":true}}";

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void readsKeyValueWireFields(boolean async) {
        ConfigurationClientImpl service = service(200, KEY_VALUE, request -> {
            assertTrue(request.getUrl().getQuery().contains("api-version=2023-11-01"));
            assertEquals("match", request.getHeaders().getValue(HttpHeaderName.IF_MATCH));
        });
        Response<KeyValue> response = async
            ? ImplBridge
                .getKeyValueWithResponseAsync(service, "test", null, null, null, "match", null, null, Context.NONE)
                .block(TIMEOUT)
            : ImplBridge.getKeyValueWithResponse(service, "test", null, null, null, "match", null, null, Context.NONE);
        assertEquals(200, response.getStatusCode());
        assertEquals("response-etag", response.getHeaders().getValue(HttpHeaderName.ETAG));
        assertSetting(ConfigurationSettingDeserializationHelper.toConfigurationSetting(response.getValue()));
        assertTrue(response.getValue().getTags().containsKey("empty"));
        assertNull(response.getValue().getTags().get("empty"));
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void writesKeyValueWireFields(boolean async) {
        KeyValue entity = new KeyValue().setKey("test")
            .setContentType("text/plain")
            .setValue("value")
            .setLastModified(OffsetDateTime.parse(MODIFIED))
            .setTags(Collections.singletonMap("team", "sdk"))
            .setDescription("description");
        ConfigurationClientImpl service = service(200, KEY_VALUE, request -> {
            Map<String, Object> body = requestBody(request);
            assertEquals("text/plain", body.get("content_type"));
            assertEquals(MODIFIED, body.get("last_modified"));
            assertEquals("value", body.get("value"));
            assertEquals(Collections.singletonMap("team", "sdk"), body.get("tags"));
            assertEquals("description", body.get("description"));
            assertFalse(body.containsKey("key"));
            assertFalse(body.containsKey("contentType"));
            assertFalse(body.containsKey("lastModified"));
        });
        Response<KeyValue> response = async
            ? ImplBridge.putKeyValueWithResponseAsync(service, "test", null, null, null, entity, Context.NONE)
                .block(TIMEOUT)
            : ImplBridge.putKeyValueWithResponse(service, "test", null, null, null, entity, Context.NONE);
        assertSetting(ConfigurationSettingDeserializationHelper.toConfigurationSetting(response.getValue()));
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void readsSettingsAndRevisionsPages(boolean async) {
        ConfigurationClientImpl service
            = service(200, "{\"items\":[" + KEY_VALUE + "],\"@nextLink\":\"" + NEXT_LINK + "\"}", request -> {
            });
        PagedResponse<KeyValue> page = async
            ? ImplBridge
                .getKeyValuesSinglePageAsync(service, null, null, null, null, null, null, null, null, null,
                    Context.NONE)
                .block(TIMEOUT)
            : ImplBridge.getKeyValuesSinglePage(service, null, null, null, null, null, null, null, null, null,
                Context.NONE);
        assertPage(page);
        page = async
            ? ImplBridge.getKeyValuesNextSinglePageAsync(service, NEXT_LINK, null, null, null, Context.NONE)
                .block(TIMEOUT)
            : ImplBridge.getKeyValuesNextSinglePage(service, NEXT_LINK, null, null, null, Context.NONE);
        assertPage(page);
        page = async
            ? ImplBridge.getRevisionsSinglePageAsync(service, null, null, null, null, null, null, Context.NONE)
                .block(TIMEOUT)
            : ImplBridge.getRevisionsSinglePage(service, null, null, null, null, null, null, Context.NONE);
        assertPage(page);
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void preservesSettingSubtypes(boolean async) {
        String[] contentTypes = {
            ConfigurationSettingDeserializationHelper.FEATURE_FLAG_CONTENT_TYPE,
            ConfigurationSettingDeserializationHelper.SECRET_REFERENCE_CONTENT_TYPE };
        String[] values = {
            "{\\\"id\\\":\\\"flag\\\",\\\"enabled\\\":true," + "\\\"conditions\\\":{\\\"client_filters\\\":[]}}",
            "{\\\"uri\\\":\\\"https://example.vault.azure.net/secrets/test\\\"}" };
        for (int i = 0; i < contentTypes.length; i++) {
            String json = KEY_VALUE.replace("text/plain", contentTypes[i])
                .replace("\"value\":\"value\"", "\"value\":\"" + values[i] + "\"");
            ConfigurationClientImpl service = service(200, json, request -> {
            });
            Response<KeyValue> response = async
                ? ImplBridge
                    .getKeyValueWithResponseAsync(service, "test", null, null, null, null, null, null, Context.NONE)
                    .block(TIMEOUT)
                : ImplBridge.getKeyValueWithResponse(service, "test", null, null, null, null, null, null, Context.NONE);
            ConfigurationSetting setting
                = ConfigurationSettingDeserializationHelper.toConfigurationSetting(response.getValue());
            if (i == 0) {
                assertTrue(assertInstanceOf(FeatureFlagConfigurationSetting.class, setting).isEnabled());
            } else {
                assertEquals("https://example.vault.azure.net/secrets/test",
                    assertInstanceOf(SecretReferenceConfigurationSetting.class, setting).getSecretId());
            }
            assertEquals(contentTypes[i], setting.getContentType());
            assertEquals(OffsetDateTime.parse(MODIFIED), setting.getLastModified());
            assertTrue(setting.isReadOnly());
            assertEquals("etag", setting.getETag());
            assertEquals("sdk", setting.getTags().get("team"));
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void preservesEmptyAndNullSettings(boolean async) {
        for (int status : new int[] { 200, 204 }) {
            for (String body : new String[] { null, "", "null" }) {
                ConfigurationClientImpl service = service(status, body, request -> {
                });
                Response<KeyValue> response = async
                    ? ImplBridge.deleteKeyValueWithResponseAsync(service, "test", null, null, Context.NONE)
                        .block(TIMEOUT)
                    : ImplBridge.deleteKeyValueWithResponse(service, "test", null, null, Context.NONE);
                assertNull(response.getValue());
                assertEquals(status, response.getStatusCode());
            }
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void readsAndWritesSnapshots(boolean async) {
        ConfigurationSnapshot snapshot
            = new ConfigurationSnapshot(Collections.singletonList(new ConfigurationSettingsFilter("test*")))
                .setSnapshotComposition(SnapshotComposition.KEY_LABEL)
                .setRetentionPeriod(Duration.ofHours(1))
                .setTags(Collections.singletonMap("team", "sdk"))
                .setDescription("description");
        ConfigurationClientImpl createService = service(201, SNAPSHOT, request -> {
            Map<String, Object> body = requestBody(request);
            assertEquals("key_label", body.get("composition_type"));
            assertEquals(3600, body.get("retention_period"));
            assertEquals(Collections.singletonMap("team", "sdk"), body.get("tags"));
            assertEquals("description", body.get("description"));
            assertFalse(body.containsKey("retentionPeriod"));
            assertFalse(body.containsKey("name"));
        });
        Response<ConfigurationSnapshot> created;
        if (async) {
            created = ImplBridge.createSnapshotWithResponseAsync(createService, "snapshot", snapshot, Context.NONE)
                .block(TIMEOUT);
        } else {
            created = ImplBridge.createSnapshotWithResponse(createService, "snapshot", snapshot, Context.NONE);
        }
        assertSnapshot(created.getValue());
        ConfigurationClientImpl readService = service(200, SNAPSHOT, request -> {
        });
        Response<ConfigurationSnapshot> read = async
            ? ImplBridge.getSnapshotWithResponseAsync(readService, "snapshot", null, null, null, Context.NONE)
                .block(TIMEOUT)
            : ImplBridge.getSnapshotWithResponse(readService, "snapshot", null, null, null, Context.NONE);
        assertSnapshot(read.getValue());
        ConfigurationClientImpl updateService = service(200, SNAPSHOT, request -> {
            assertEquals(Collections.singletonMap("status", "archived"), requestBody(request));
            assertEquals("application/merge-patch+json", request.getHeaders().getValue(HttpHeaderName.CONTENT_TYPE));
        });
        Response<ConfigurationSnapshot> updated = async
            ? ImplBridge
                .updateSnapshotWithResponseAsync(updateService, "snapshot", ConfigurationSnapshotStatus.ARCHIVED, null,
                    Context.NONE)
                .block(TIMEOUT)
            : ImplBridge.updateSnapshotWithResponse(updateService, "snapshot", ConfigurationSnapshotStatus.ARCHIVED,
                null, Context.NONE);
        assertSnapshot(updated.getValue());
        ConfigurationClientImpl listService = service(200, "{\"items\":[" + SNAPSHOT + "]}", request -> {
        });
        PagedResponse<ConfigurationSnapshot> page = async
            ? ImplBridge.getSnapshotsSinglePageAsync(listService, null, null, null, null, Context.NONE).block(TIMEOUT)
            : ImplBridge.getSnapshotsSinglePage(listService, null, null, null, null, Context.NONE);
        assertSnapshot(page.getValue().get(0));
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void readsLabelsAndOperationDetails(boolean async) {
        ConfigurationClientImpl labels
            = service(200, "{\"items\":[{\"name\":\"production\",\"future\":{\"nested\":true}}]}", request -> {
            });
        SettingLabel label = async
            ? ImplBridge.getLabelsAsync(labels, null, null, null, null).blockFirst(TIMEOUT)
            : ImplBridge.getLabels(labels, null, null, null, null, Context.NONE).iterator().next();
        assertEquals("production", label.getName());
        ConfigurationClientImpl operations = service(200, "{\"id\":\"operation\",\"status\":\"Failed\","
            + "\"error\":{\"code\":\"Failure\",\"message\":\"failed\"},\"future\":[{}]}", request -> {
            });
        Response<OperationDetails> response = async
            ? ImplBridge.getOperationDetailsWithResponseAsync(operations, "snapshot", Context.NONE).block(TIMEOUT)
            : ImplBridge.getOperationDetailsWithResponse(operations, "snapshot", Context.NONE);
        assertEquals("operation", response.getValue().getId());
        assertEquals(OperationState.FAILED, response.getValue().getStatus());
        assertEquals("Failure", response.getValue().getError().getCode());
        assertEquals("failed", response.getValue().getError().getMessage());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void propagatesInvalidJsonAndServiceErrors(boolean async) {
        ConfigurationClientImpl invalid = service(200, "{\"key\":", request -> {
        });
        assertThrows(UncheckedIOException.class, () -> {
            if (async) {
                ImplBridge
                    .getKeyValueWithResponseAsync(invalid, "test", null, null, null, null, null, null, Context.NONE)
                    .block(TIMEOUT);
            } else {
                ImplBridge.getKeyValueWithResponse(invalid, "test", null, null, null, null, null, null, Context.NONE);
            }
        });
        ConfigurationClientImpl missing = service(404, "{\"title\":\"not found\"}", request -> {
        });
        HttpResponseException error = assertThrows(HttpResponseException.class, () -> {
            if (async) {
                ImplBridge
                    .getKeyValueWithResponseAsync(missing, "test", null, null, null, null, null, null, Context.NONE)
                    .block(TIMEOUT);
            } else {
                ImplBridge.getKeyValueWithResponse(missing, "test", null, null, null, null, null, null, Context.NONE);
            }
        });
        assertEquals(HttpResponseException.class, error.getClass());
        assertEquals(404, error.getResponse().getStatusCode());
    }

    private static ConfigurationClientImpl service(int status, String body, Consumer<HttpRequest> assertion) {
        HttpClient client = request -> {
            assertion.accept(request);
            return Mono.just(new MockHttpResponse(request, status,
                new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/json")
                    .set(HttpHeaderName.ETAG, "response-etag")
                    .set(HttpHeaderName.fromString("Operation-Location"), ENDPOINT + "/operations/operation"),
                body == null ? null : body.getBytes(StandardCharsets.UTF_8)));
        };
        return new ConfigurationClientImpl(new HttpPipelineBuilder().httpClient(client).build(), ENDPOINT,
            ConfigurationServiceVersion.V2023_11_01);
    }

    private static Map<String, Object> requestBody(HttpRequest request) {
        try (JsonReader reader = JsonProviders.createReader(request.getBodyAsBinaryData().toBytes())) {
            return reader.readMap(JsonReader::readUntyped);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void assertPage(PagedResponse<KeyValue> page) {
        assertEquals(NEXT_LINK, page.getContinuationToken());
        assertEquals("response-etag", page.getHeaders().getValue(HttpHeaderName.ETAG));
        assertEquals(1, page.getValue().size());
        assertSetting(ConfigurationSettingDeserializationHelper.toConfigurationSetting(page.getValue().get(0)));
    }

    private static void assertSetting(ConfigurationSetting setting) {
        assertEquals("test", setting.getKey());
        assertEquals("value", setting.getValue());
        assertNull(setting.getLabel());
        assertEquals("text/plain", setting.getContentType());
        assertEquals(OffsetDateTime.parse(MODIFIED), setting.getLastModified());
        assertEquals("etag", setting.getETag());
        assertTrue(setting.isReadOnly());
        assertEquals("sdk", setting.getTags().get("team"));
        assertEquals("description", setting.getDescription());
    }

    private static void assertSnapshot(ConfigurationSnapshot snapshot) {
        assertEquals("snapshot", snapshot.getName());
        assertEquals(ConfigurationSnapshotStatus.READY, snapshot.getStatus());
        assertEquals("test*", snapshot.getFilters().get(0).getKey());
        assertEquals(SnapshotComposition.KEY_LABEL, snapshot.getSnapshotComposition());
        assertEquals(Duration.ofHours(1), snapshot.getRetentionPeriod());
        assertEquals(OffsetDateTime.parse(MODIFIED), snapshot.getCreatedAt());
        assertNull(snapshot.getExpiresAt());
        assertEquals(42L, snapshot.getSizeInBytes());
        assertEquals(2L, snapshot.getItemCount());
        assertEquals("snapshot-etag", snapshot.getETag());
        assertEquals(Collections.singletonMap("team", "sdk"), snapshot.getTags());
        assertEquals("description", snapshot.getDescription());
    }
}
