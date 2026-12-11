// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.share;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.rest.ResponseBase;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.storage.file.share.implementation.models.SharePropertiesInternal;
import com.azure.storage.file.share.implementation.models.SharesGetPropertiesHeaders;
import com.azure.storage.file.share.implementation.util.ModelHelper;
import com.azure.storage.file.share.models.NtfsFileAttributes;
import com.azure.storage.file.share.models.ShareFileUploadRangeOptions;
import com.azure.storage.file.share.models.ShareProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.ByteArrayInputStream;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ModelTests {

    @Test
    void sharePropertiesChangeFeedDefaultsAndClearing() {
        ShareProperties properties = new ShareProperties();
        assertNull(properties.isChangeFeedEnabled());
        assertNull(properties.getChangeFeedRetentionInDays());
        assertNull(properties.getChangeFeedEnabledOn());

        OffsetDateTime enabledOn = OffsetDateTime.parse("2026-12-01T12:00:00Z");
        properties.setChangeFeedEnabled(true).setChangeFeedRetentionInDays(7).setChangeFeedEnabledOn(enabledOn);
        assertEquals(enabledOn, properties.getChangeFeedEnabledOn());
        properties.setChangeFeedEnabled(null).setChangeFeedRetentionInDays(null).setChangeFeedEnabledOn(null);
        assertNull(properties.isChangeFeedEnabled());
        assertNull(properties.getChangeFeedRetentionInDays());
        assertNull(properties.getChangeFeedEnabledOn());
    }

    @ParameterizedTest
    @MethodSource("shareChangeFeedEnabledOnResponseSupplier")
    void shareChangeFeedEnabledOnResponse(boolean async, ShareServiceVersion version, String enabledOn) {
        HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.fromString("x-ms-share-quota"), "1");
        if (enabledOn != null) {
            headers.set(HttpHeaderName.fromString("x-ms-file-change-feed-last-enabled-time"), enabledOn);
        }
        HttpPipeline pipeline = new HttpPipelineBuilder().httpClient(request -> {
            assertEquals(HttpMethod.GET, request.getHttpMethod());
            assertEquals("/share", request.getUrl().getPath());
            assertEquals("restype=share", request.getUrl().getQuery());
            return Mono.just(new MockHttpResponse(request, 200, headers));
        }).build();
        ShareClientBuilder builder = new ShareClientBuilder().endpoint("https://account.file.core.windows.net")
            .shareName("share")
            .pipeline(pipeline)
            .serviceVersion(version);
        OffsetDateTime expected
            = enabledOn == null ? null : OffsetDateTime.parse(enabledOn, DateTimeFormatter.RFC_1123_DATE_TIME);
        if (async) {
            StepVerifier.create(builder.buildAsyncClient().getProperties())
                .assertNext(properties -> assertEquals(expected, properties.getChangeFeedEnabledOn()))
                .verifyComplete();
        } else {
            assertEquals(expected, builder.buildClient().getProperties().getChangeFeedEnabledOn());
        }
    }

    private static Stream<Arguments> shareChangeFeedEnabledOnResponseSupplier() {
        return Stream.of(false, true)
            .flatMap(async -> Stream.of(ShareServiceVersion.V2026_06_06, ShareServiceVersion.getLatest())
                .flatMap(version -> Stream.of(null, "Tue, 01 Dec 2026 12:00:00 GMT", "Wed, 02 Dec 2026 13:00:00 GMT")
                    .map(enabledOn -> Arguments.of(async, version, enabledOn))));
    }

    @Test
    void ntfsToAttributes() {
        assertEquals(EnumSet.of(NtfsFileAttributes.READ_ONLY), NtfsFileAttributes.toAttributes("ReadOnly"));
        assertEquals(EnumSet.of(NtfsFileAttributes.READ_ONLY), NtfsFileAttributes.toAttributes("ReadOnly "));
        assertEquals(EnumSet.of(NtfsFileAttributes.READ_ONLY), NtfsFileAttributes.toAttributes(" ReadOnly"));
        assertEquals(EnumSet.of(NtfsFileAttributes.HIDDEN), NtfsFileAttributes.toAttributes("Hidden"));
        assertEquals(EnumSet.of(NtfsFileAttributes.SYSTEM), NtfsFileAttributes.toAttributes("System"));
        assertEquals(EnumSet.of(NtfsFileAttributes.NORMAL), NtfsFileAttributes.toAttributes("None"));
        assertEquals(EnumSet.of(NtfsFileAttributes.DIRECTORY), NtfsFileAttributes.toAttributes("Directory"));
        assertEquals(EnumSet.of(NtfsFileAttributes.ARCHIVE), NtfsFileAttributes.toAttributes("Archive"));
        assertEquals(EnumSet.of(NtfsFileAttributes.TEMPORARY), NtfsFileAttributes.toAttributes("Temporary"));
        assertEquals(EnumSet.of(NtfsFileAttributes.OFFLINE), NtfsFileAttributes.toAttributes("Offline"));
        assertEquals(EnumSet.of(NtfsFileAttributes.NOT_CONTENT_INDEXED),
            NtfsFileAttributes.toAttributes("NotContentIndexed"));
        assertEquals(EnumSet.of(NtfsFileAttributes.NO_SCRUB_DATA), NtfsFileAttributes.toAttributes("NoScrubData"));
        assertEquals(
            EnumSet.of(NtfsFileAttributes.READ_ONLY, NtfsFileAttributes.NO_SCRUB_DATA, NtfsFileAttributes.OFFLINE,
                NtfsFileAttributes.DIRECTORY),
            NtfsFileAttributes.toAttributes("ReadOnly |  NoScrubData | Offline   |Directory"));
    }

    @Test
    void ntfsFromAttributes() {
        assertNull(NtfsFileAttributes.toString(null));
        assertEquals("ReadOnly", NtfsFileAttributes.toString(EnumSet.of(NtfsFileAttributes.READ_ONLY)));
        assertEquals("Hidden", NtfsFileAttributes.toString(EnumSet.of(NtfsFileAttributes.HIDDEN)));
        assertEquals("System", NtfsFileAttributes.toString(EnumSet.of(NtfsFileAttributes.SYSTEM)));
        assertEquals("None", NtfsFileAttributes.toString(EnumSet.of(NtfsFileAttributes.NORMAL)));
        assertEquals("Directory", NtfsFileAttributes.toString(EnumSet.of(NtfsFileAttributes.DIRECTORY)));
        assertEquals("Archive", NtfsFileAttributes.toString(EnumSet.of(NtfsFileAttributes.ARCHIVE)));
        assertEquals("Temporary", NtfsFileAttributes.toString(EnumSet.of(NtfsFileAttributes.TEMPORARY)));
        assertEquals("Offline", NtfsFileAttributes.toString(EnumSet.of(NtfsFileAttributes.OFFLINE)));
        assertEquals("NotContentIndexed",
            NtfsFileAttributes.toString(EnumSet.of(NtfsFileAttributes.NOT_CONTENT_INDEXED)));
        assertEquals("NoScrubData", NtfsFileAttributes.toString(EnumSet.of(NtfsFileAttributes.NO_SCRUB_DATA)));
        assertEquals("ReadOnly|Directory|Offline|NoScrubData",
            NtfsFileAttributes.toString(EnumSet.of(NtfsFileAttributes.READ_ONLY, NtfsFileAttributes.NO_SCRUB_DATA,
                NtfsFileAttributes.OFFLINE, NtfsFileAttributes.DIRECTORY)));
    }

    @Test
    void uploadZeroLengthFails() {
        assertThrows(IllegalArgumentException.class,
            () -> new ShareFileUploadRangeOptions(new ByteArrayInputStream(new byte[0]), 0));
    }

    @Test
    void shareCreationTimeIsMappedFromResponses() {
        OffsetDateTime creationTime = OffsetDateTime.parse("2026-10-01T12:00:00Z");
        ShareProperties shareProperties = new ShareProperties().setCreationTime(creationTime);

        assertEquals(creationTime, shareProperties.getCreationTime());
        assertEquals(creationTime,
            ModelHelper.populateShareProperties(new SharePropertiesInternal().setCreationTime(creationTime))
                .getCreationTime());

        ResponseBase<SharesGetPropertiesHeaders, Void> response = new ResponseBase<>(null, 200, new HttpHeaders(), null,
            new SharesGetPropertiesHeaders(new HttpHeaders()).setXMsShareCreationTime(creationTime)
                .setXMsShareQuota(1));
        assertEquals(creationTime, ModelHelper.mapGetPropertiesResponse(response).getValue().getCreationTime());
    }
}
