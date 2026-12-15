// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.util;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.util.logging.ClientLogger;
import com.azure.storage.blob.implementation.models.BlobLayoutEndpoints;
import com.azure.storage.blob.implementation.models.BlobLayoutEndpointsEndpointItem;
import com.azure.storage.blob.implementation.models.BlobLayoutInternal;
import com.azure.storage.blob.implementation.models.BlobLayoutRanges;
import com.azure.storage.blob.implementation.models.BlobLayoutRangesRangeItem;
import com.azure.storage.common.LayoutAwareRouting;
import com.azure.storage.common.policy.DataLocalityPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.net.URI;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

public class ModelHelperTests {
    @ParameterizedTest
    @CsvSource(
        value = {
            "NULL,8192",
            "'',8192",
            "not-a-number,8192",
            "-1,8192",
            "+16777216,8192",
            "\u0661,8192",
            "0,8192",
            "1,1",
            "' 42 ',42",
            "16777216,16777216",
            "16777217,8192",
            "9223372036854775807,8192",
            "9223372036854775808,8192" },
        nullValues = "NULL")
    public void listingResponseBodyInitialCapacityUsesOnlyPositiveBoundedContentLength(String contentLength,
        int expected) {
        assertEquals(expected, ModelHelper.listingResponseBodyInitialCapacity(contentLength));
    }

    @ParameterizedTest
    @ValueSource(strings = { "1", "6", "7", "100", "0", "not-a-number", "16777217" })
    public void collectListingResponseBodyCollectsEntireStreamRegardlessOfContentLength(String contentLength) {
        Flux<ByteBuffer> body = Flux.just(ByteBuffer.wrap(new byte[] { 1, 2, 3 }), ByteBuffer.wrap(new byte[0]),
            ByteBuffer.wrap(new byte[] { 4, 5, 6, 7 }));
        HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.CONTENT_LENGTH, contentLength);

        StepVerifier.create(ModelHelper.collectListingResponseBody(body, headers))
            .assertNext(bytes -> assertArrayEquals(new byte[] { 1, 2, 3, 4, 5, 6, 7 }, bytes))
            .verifyComplete();
    }

    @Test
    public void collectListingResponseBodyCollectsEmptyStreamWithoutContentLength() {
        StepVerifier.create(ModelHelper.collectListingResponseBody(Flux.empty(), new HttpHeaders()))
            .assertNext(bytes -> assertEquals(0, bytes.length))
            .verifyComplete();
    }

    @Test
    public void resolveLayoutAwareRoutingUsesDefaultAndPreservesExplicitModes() {
        assertEquals(LayoutAwareRouting.DISABLED, ModelHelper.resolveLayoutAwareRouting(null));
        assertEquals(LayoutAwareRouting.DISABLED, ModelHelper.resolveLayoutAwareRouting(LayoutAwareRouting.AUTO));
        assertEquals(LayoutAwareRouting.DISABLED, ModelHelper.resolveLayoutAwareRouting(LayoutAwareRouting.DISABLED));
        assertEquals(LayoutAwareRouting.ENABLED, ModelHelper.resolveLayoutAwareRouting(LayoutAwareRouting.ENABLED));
    }

    @Test
    public void layoutRoutingEnabledWarnsWhenPipelineDoesNotSupportDataLocality() {
        ClientLogger logger = mock(ClientLogger.class);

        assertFalse(ModelHelper.isLayoutRoutingEnabled(LayoutAwareRouting.ENABLED, pipeline(false), logger));

        verify(logger).warning(ModelHelper.UNSUPPORTED_DATA_LOCALITY_WARNING);
    }

    @Test
    public void layoutRoutingEnabledDoesNotWarnForImplicitOrDisabledModes() {
        ClientLogger logger = mock(ClientLogger.class);
        HttpPipeline pipeline = pipeline(false);

        assertFalse(ModelHelper.isLayoutRoutingEnabled(null, pipeline, logger));
        assertFalse(ModelHelper.isLayoutRoutingEnabled(LayoutAwareRouting.AUTO, pipeline, logger));
        assertFalse(ModelHelper.isLayoutRoutingEnabled(LayoutAwareRouting.DISABLED, pipeline, logger));

        verifyNoInteractions(logger);
    }

    @Test
    public void layoutRoutingEnabledDoesNotWarnWhenPipelineSupportsDataLocality() {
        ClientLogger logger = mock(ClientLogger.class);

        assertTrue(ModelHelper.isLayoutRoutingEnabled(LayoutAwareRouting.ENABLED, pipeline(true), logger));

        verifyNoInteractions(logger);
    }

    @Test
    public void transformBlobLayoutRangesConvertsEndpointValuesToUris() {
        BlobLayoutInternal layout = new BlobLayoutInternal()
            .setRanges(new BlobLayoutRanges()
                .setRange(Arrays.asList(new BlobLayoutRangesRangeItem().setStart(0).setEnd(99).setEndpointIndex(0),
                    new BlobLayoutRangesRangeItem().setStart(100).setEnd(199).setEndpointIndex(1),
                    new BlobLayoutRangesRangeItem().setStart(200).setEnd(299).setEndpointIndex(2))))
            .setEndpoints(new BlobLayoutEndpoints()
                .setEndpoint(Arrays.asList(new BlobLayoutEndpointsEndpointItem().setIndex(0).setValue("host-a:443"),
                    new BlobLayoutEndpointsEndpointItem().setIndex(1).setValue("https://host-b:443"),
                    new BlobLayoutEndpointsEndpointItem().setIndex(2).setValue("invalid endpoint"))));

        List<BlobLayoutRange> ranges = ModelHelper.transformBlobLayoutRanges(layout);

        assertEquals(3, ranges.size());
        assertEquals(URI.create("//host-a:443"), ranges.get(0).getEndpoint());
        assertEquals(URI.create("https://host-b:443"), ranges.get(1).getEndpoint());
        assertNull(ranges.get(2).getEndpoint());
    }

    private static HttpPipeline pipeline(boolean supportsDataLocality) {
        HttpPipelineBuilder builder
            = new HttpPipelineBuilder().httpClient(request -> Mono.just(new MockHttpResponse(request, 200)));
        if (supportsDataLocality) {
            builder.policies(new DataLocalityPolicy());
        }
        return builder.build();
    }
}
