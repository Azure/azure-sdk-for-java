// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos;

import com.azure.cosmos.implementation.DocumentCollection;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.implementation.feedranges.FeedRangeEpkImpl;
import com.azure.cosmos.implementation.routing.Range;
import com.azure.cosmos.models.PartitionKeyDefinition;
import com.azure.cosmos.models.PartitionKeyDefinitionVersion;
import com.azure.cosmos.models.PartitionKind;
import org.apache.commons.lang3.StringUtils;
import org.mockito.Mockito;
import org.testng.annotations.Test;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.azure.cosmos.FeedRangeAssertions.assertEffectivePartitionKey;
import static com.azure.cosmos.FeedRangeAssertions.assertEffectiveRange;
import static com.azure.cosmos.FeedRangeAssertions.assertFeedRange;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class FeedRangeAssertionsTest {
    private static final String MIN_HASH = "10000000000000000000000000000001";
    private static final String MAX_HASH = "20000000000000000000000000000002";

    @Test(groups = { "unit" })
    public void acceptsShortAndNormalizedBoundsForDifferentHierarchies() {
        for (int hierarchies : new int[] { 1, 2, 3 }) {
            PartitionKeyDefinition definition = hierarchicalDefinition(hierarchies);
            for (int prefixComponents = 1; prefixComponents <= hierarchies; prefixComponents++) {
                String min = StringUtils.repeat(MIN_HASH, prefixComponents);
                String max = StringUtils.repeat(MAX_HASH, prefixComponents);
                String normalizedMin = min + StringUtils.repeat('0', 32 * (hierarchies - prefixComponents));
                String normalizedMax = max + StringUtils.repeat('0', 32 * (hierarchies - prefixComponents));
                String expectedJson = range(min, max).toJson();

                assertEffectivePartitionKey(min, min, hierarchies);
                assertEffectivePartitionKey(normalizedMax, max, hierarchies);
                assertEffectivePartitionKey(max, normalizedMax, hierarchies);
                assertFeedRange(range(min, max), expectedJson, definition);
                assertFeedRange(range(normalizedMin, normalizedMax), expectedJson, definition);
                assertFeedRange(range(min, normalizedMax), expectedJson, definition);
                assertFeedRange(range(min, max), range(normalizedMin, normalizedMax).toJson(), definition);
            }
        }
    }

    @Test(groups = { "unit" })
    public void sdkSplitRangesMatchNormalizedServiceRanges() {
        PartitionKeyDefinition definition = hierarchicalDefinition(3);
        definition.setVersion(PartitionKeyDefinitionVersion.V2);
        DocumentCollection collection = new DocumentCollection();
        collection.setPartitionKey(definition);
        List<FeedRangeEpkImpl> splitRanges = range("", "FF").trySplit(null, null,
            Mono.just(Utils.ValueHolder.initialize(collection)), 2).block();
        String normalizedBoundary = "1FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF" + StringUtils.repeat('0', 64);

        assertFeedRange(splitRanges.get(0), range("", normalizedBoundary).toJson(), definition);
        assertFeedRange(splitRanges.get(1), range(normalizedBoundary, "FF").toJson(), definition);
        assertEffectiveRange(splitRanges.get(0).getRange(), range("", normalizedBoundary).getRange(), definition);
        assertEffectiveRange(splitRanges.get(1).getRange(), range(normalizedBoundary, "FF").getRange(), definition);
    }

    @Test(groups = { "unit" })
    public void requiresExactEqualityWithoutHpk() {
        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setKind(PartitionKind.HASH);
        definition.setPaths(Collections.singletonList("/pk"));
        String expectedJson = range(MIN_HASH, MAX_HASH).toJson();

        assertEffectivePartitionKey(MIN_HASH, MIN_HASH, 0);
        assertFeedRange(range(MIN_HASH, MAX_HASH), expectedJson, definition);
        assertThatThrownBy(() -> assertEffectivePartitionKey(MAX_HASH + "0", MAX_HASH, 0))
            .isInstanceOf(AssertionError.class);
        assertThatThrownBy(() -> assertFeedRange(range(MIN_HASH, MAX_HASH + "0"), expectedJson, definition))
            .isInstanceOf(AssertionError.class);
    }

    @Test(groups = { "unit" })
    public void preservesGlobalBoundariesWithoutPadding() {
        for (int hierarchies : new int[] { 0, 1, 2, 3 }) {
            assertEffectivePartitionKey("", "", hierarchies);
            assertEffectivePartitionKey("FF", "FF", hierarchies);
            assertThatThrownBy(() -> assertEffectivePartitionKey("00", "", hierarchies))
                .isInstanceOf(AssertionError.class);
            assertThatThrownBy(() -> assertEffectivePartitionKey("FF00", "FF", hierarchies))
                .isInstanceOf(AssertionError.class);
        }
        assertFeedRange(range("", "FF"), range("", "FF").toJson(), hierarchicalDefinition(3));
    }

    @Test(groups = { "unit" })
    public void rejectsWrongPaddingAndChangedRangeFlags() {
        PartitionKeyDefinition definition = hierarchicalDefinition(3);
        String expectedJson = range(MIN_HASH, MAX_HASH).toJson();
        for (String max : new String[] {
            MAX_HASH + "0",
            MAX_HASH + StringUtils.repeat('0', 32),
            MAX_HASH + StringUtils.repeat('0', 65),
            MAX_HASH + StringUtils.repeat('0', 63) + "1"
        }) {
            assertThatThrownBy(() -> assertFeedRange(range(MIN_HASH, max), expectedJson, definition))
                .isInstanceOf(AssertionError.class);
        }
        FeedRangeEpkImpl changedFlags = new FeedRangeEpkImpl(new Range<>(MIN_HASH, MAX_HASH, false, true));
        assertThatThrownBy(() -> assertFeedRange(changedFlags, expectedJson, definition))
            .isInstanceOf(AssertionError.class);
    }

    @Test(groups = { "unit" })
    public void rejectsEncodingForAnotherAcceptedRepresentation() {
        FeedRangeEpkImpl shortRange = range(MIN_HASH, MAX_HASH);
        FeedRangeEpkImpl normalizedRange = Mockito.spy(range(
            MIN_HASH + StringUtils.repeat('0', 64), MAX_HASH + StringUtils.repeat('0', 64)));
        Mockito.doReturn(shortRange.toString()).when(normalizedRange).toString();

        assertThatThrownBy(() -> assertFeedRange(normalizedRange, shortRange.toJson(), hierarchicalDefinition(3)))
            .isInstanceOf(AssertionError.class);
    }

    private static PartitionKeyDefinition hierarchicalDefinition(int hierarchies) {
        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setKind(PartitionKind.MULTI_HASH);
        definition.setPaths(Arrays.asList("/first", "/second", "/third").subList(0, hierarchies));
        return definition;
    }

    private static FeedRangeEpkImpl range(String min, String max) {
        return new FeedRangeEpkImpl(new Range<>(min, max, true, false));
    }
}
