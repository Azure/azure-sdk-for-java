// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos;

import com.azure.cosmos.implementation.PartitionKeyRange;
import com.azure.cosmos.implementation.feedranges.FeedRangeEpkImpl;
import com.azure.cosmos.implementation.feedranges.FeedRangeInternal;
import com.azure.cosmos.implementation.routing.Range;
import com.azure.cosmos.models.FeedRange;
import com.azure.cosmos.models.PartitionKeyDefinition;
import com.azure.cosmos.models.PartitionKind;
import org.apache.commons.lang3.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Assertions for optional service-side padding of hierarchical effective partition keys.
 */
public final class FeedRangeAssertions {
    private static final int HASH_COMPONENT_HEX_LENGTH = 32;

    private FeedRangeAssertions() {
    }

    public static void assertEffectivePartitionKey(String actual, String expected, int hierarchyCount) {
        assertThat(hierarchyCount).isNotNegative();
        if (hierarchyCount == 0
            || PartitionKeyRange.MINIMUM_INCLUSIVE_EFFECTIVE_PARTITION_KEY.equals(expected)
            || PartitionKeyRange.MAXIMUM_EXCLUSIVE_EFFECTIVE_PARTITION_KEY.equals(expected)) {
            assertThat(actual).isEqualTo(expected);
        } else {
            assertThat(actual).isIn(expected,
                StringUtils.rightPad(expected, HASH_COMPONENT_HEX_LENGTH * hierarchyCount, '0'));
        }
    }

    public static void assertFeedRange(FeedRange actual, String expectedJson, PartitionKeyDefinition definition) {
        assertThat(definition).isNotNull();
        assertThat(actual).isInstanceOf(FeedRangeEpkImpl.class);
        String actualJson = ((FeedRangeEpkImpl) actual).toJson();
        int hierarchyCount = definition.getKind() == PartitionKind.MULTI_HASH ? definition.getPaths().size() : 0;
        if (hierarchyCount == 0) {
            assertThat(actualJson).isEqualTo(expectedJson);
        } else {
            FeedRangeInternal expected = FeedRangeInternal.tryParse(expectedJson);
            assertThat(expected).isInstanceOf(FeedRangeEpkImpl.class);
            Range<String> actualRange = ((FeedRangeEpkImpl) actual).getRange();
            Range<String> expectedRange = ((FeedRangeEpkImpl) expected).getRange();
            assertEffectivePartitionKey(actualRange.getMin(), expectedRange.getMin(), hierarchyCount);
            assertEffectivePartitionKey(actualRange.getMax(), expectedRange.getMax(), hierarchyCount);

            // Only the validated bounds may differ; retain exact serialization and inclusivity checks.
            Range<String> expectedWithActualBounds = new Range<>(actualRange.getMin(), actualRange.getMax(),
                expectedRange.isMinInclusive(), expectedRange.isMaxInclusive());
            assertThat(actualJson).isEqualTo(new FeedRangeEpkImpl(expectedWithActualBounds).toJson());
        }

        assertThat(actual.toString())
            .isEqualTo(Base64.getUrlEncoder().encodeToString(actualJson.getBytes(StandardCharsets.UTF_8)));
    }
}
