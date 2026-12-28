// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.implementation.caches;

import com.azure.cosmos.BridgeInternal;
import com.azure.cosmos.implementation.DocumentCollection;
import org.testng.annotations.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class AsyncCacheTest {

    private static final int TIMEOUT = 2000;

    @Test(groups = "unit")
    public void metricNameLookupNeverLoadsMetadataOrUsesAReplacedContainer() {
        AsyncCache<String, DocumentCollection> byId = new AsyncCache<>();
        AsyncCache<String, DocumentCollection> byName = new AsyncCache<>();
        RxCollectionCache cache = new RxClientCollectionCache(null, null, null, null, null, byName, byId);
        String path = "dbs/store/colls/orders";
        DocumentCollection old = new DocumentCollection();
        old.setResourceId("old");
        BridgeInternal.setAltLink(old, path);
        byId.set("old", old);
        byName.getAsync(path, null, () -> {
            throw new AssertionError("A metric lookup must not initiate metadata I/O");
        });
        assertThat(cache.getCachedCollectionAtNameOfRid("old")).isNull();
        byName.set(path, old);
        assertThat(cache.getCachedCollectionAtNameOfRid("old")).isSameAs(old);
        DocumentCollection replacement = new DocumentCollection();
        replacement.setResourceId("new");
        BridgeInternal.setAltLink(replacement, path);
        byName.set(path, replacement);
        byId.set("new", replacement);
        assertThat(cache.getCachedCollectionAtNameOfRid("old")).isSameAs(replacement);
        assertThat(cache.getCachedCollectionAtNameOfRid("new")).isSameAs(replacement);
    }

    @Test(groups = { "unit" }, timeOut = TIMEOUT)
    public void getAsync() {
        AtomicInteger numberOfCacheRefreshes = new AtomicInteger(0);
        final Function<Integer, Mono<Integer>> refreshFunc = key -> {
            numberOfCacheRefreshes.incrementAndGet();
            return Mono.just(key*2);
        };

        AsyncCache<Integer, Integer> cache = new AsyncCache<>();

        List<Mono<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            for (int j = 0; j < 10; j++) {
                int key = j;
                tasks.add(cache.getAsync(key, -1, () -> refreshFunc.apply(key)));
            }
        }

        Flux<Integer> o = Flux.merge(tasks.stream().map(Mono::flux).collect(Collectors.toList()));
        o.collectList().single().block();

        assertThat(numberOfCacheRefreshes.get()).isEqualTo(10);
        assertThat(cache.getAsync(2, -1, () -> refreshFunc.apply(2)).block()).isEqualTo(4);

        Function<Integer, Mono<Integer>> refreshFunc1 = key -> {
            numberOfCacheRefreshes.incrementAndGet();
            return Mono.just(key * 2 + 1);
        };

        List<Mono<Integer>> tasks1 = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            for (int j = 0; j < 10; j++) {
                int key = j;
                tasks1.add(cache.getAsync(key, key * 2, () -> refreshFunc1.apply(key)));
            }

            for (int j = 0; j < 10; j++) {
                int key = j;
                tasks1.add(cache.getAsync(key, key * 2 , () -> refreshFunc1.apply(key)));
            }
        }

        Flux<Integer> o1 = Flux.merge(tasks1.stream().map(Mono::flux).collect(Collectors.toList()));
        o1.collectList().single().block();

        assertThat(numberOfCacheRefreshes.get()).isEqualTo(20);
        assertThat(cache.getAsync(2, -1, () -> refreshFunc.apply(2)).block()).isEqualTo(5);
    }
}
