// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.implementation.clienttelemetry;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Tracks per-{@link MeterRegistry} {@code ClientCorrelationId} tag claims using weak references for both
 * the {@link MeterRegistry} key (compared by object identity) and each claim owner.
 *
 * <p>Each metric family should instantiate its own {@code ClientCorrelationTagClaimRegistry} so that a single
 * client registering different meters on the same {@link MeterRegistry} does not collide with itself.
 *
 * <p>When a client or {@link MeterRegistry} is dropped without calling {@code close()}, weak tracking ensures
 * neither is strongly retained. Subsequent claim/release operations prune cleared entries and remove any
 * orphaned {@link Meter.Id} instances from live registries before reusing a correlation tag value.
 */
public final class ClientCorrelationTagClaimRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger(ClientCorrelationTagClaimRegistry.class);

    private final Object lock = new Object();
    private final ReferenceQueue<MeterRegistry> clearedRegistries = new ReferenceQueue<>();
    private final Map<IdentityWeakRegistryKey, Map<String, ClaimEntry>> claimsByRegistry = new HashMap<>();

    /**
     * Claims a unique {@code ClientCorrelationId} tag value for {@code owner} within {@code registry}.
     * If {@code requestedTag} is already held by another live owner on the same registry, appends
     * {@code #2}, {@code #3}, etc.
     *
     * @param registry the target {@link MeterRegistry}.
     * @param requestedTag the desired escaped {@code ClientCorrelationId} tag.
     * @param owner the metrics helper instance owning this claim (referenced weakly).
     * @return a {@link Claim} handle, or {@code null} if {@code registry}, {@code requestedTag}, or {@code owner} is {@code null}.
     */
    public Claim claim(MeterRegistry registry, Tag requestedTag, Object owner) {
        if (registry == null || requestedTag == null || owner == null) {
            return null;
        }

        String key = requestedTag.getKey();
        String requestedValue = requestedTag.getValue();

        synchronized (this.lock) {
            this.pruneLocked();

            IdentityWeakRegistryKey lookupKey = new IdentityWeakRegistryKey(registry);
            Map<String, ClaimEntry> claimed = this.claimsByRegistry.get(lookupKey);
            if (claimed == null) {
                claimed = new HashMap<>();
                this.claimsByRegistry.put(new IdentityWeakRegistryKey(registry, this.clearedRegistries), claimed);
            }

            ClaimEntry entry = new ClaimEntry(owner);
            String claimedValue;
            Tag claimedTag;
            if (!claimed.containsKey(requestedValue)) {
                claimedValue = requestedValue;
                claimedTag = requestedTag;
            } else {
                // '#' is always percent-encoded by ClientTelemetryMetrics.escape(), so a suffixed value cannot match a real client ID.
                int suffix = 2;
                String candidate = requestedValue + "#" + suffix;
                while (claimed.containsKey(candidate)) {
                    suffix++;
                    candidate = requestedValue + "#" + suffix;
                }
                claimedValue = candidate;
                claimedTag = Tag.of(key, candidate);
            }

            claimed.put(claimedValue, entry);
            return new Claim(this, registry, claimedTag, entry);
        }
    }

    private void recordMeterId(ClaimEntry entry, Meter.Id meterId) {
        if (entry == null || meterId == null) {
            return;
        }
        synchronized (this.lock) {
            if (!entry.released) {
                entry.meterIds.add(meterId);
            }
        }
    }

    private void forgetMeterId(ClaimEntry entry, Meter.Id meterId) {
        if (entry == null || meterId == null) {
            return;
        }
        synchronized (this.lock) {
            entry.meterIds.remove(meterId);
        }
    }

    private void release(MeterRegistry registry, String claimedValue, ClaimEntry expectedEntry) {
        synchronized (this.lock) {
            expectedEntry.released = true;
            expectedEntry.meterIds.clear();

            if (registry != null && claimedValue != null) {
                Map<String, ClaimEntry> claimed = this.claimsByRegistry.get(new IdentityWeakRegistryKey(registry));
                if (claimed != null && claimed.get(claimedValue) == expectedEntry) {
                    claimed.remove(claimedValue);
                    if (claimed.isEmpty()) {
                        this.claimsByRegistry.remove(new IdentityWeakRegistryKey(registry));
                    }
                }
            }

            this.pruneLocked();
        }
    }

    private void pruneLocked() {
        Reference<? extends MeterRegistry> ref;
        while ((ref = this.clearedRegistries.poll()) != null) {
            this.claimsByRegistry.remove(ref);
        }

        Iterator<Map.Entry<IdentityWeakRegistryKey, Map<String, ClaimEntry>>> registryIterator =
            this.claimsByRegistry.entrySet().iterator();
        while (registryIterator.hasNext()) {
            Map.Entry<IdentityWeakRegistryKey, Map<String, ClaimEntry>> registryEntry = registryIterator.next();
            MeterRegistry liveRegistry = registryEntry.getKey().get();
            if (liveRegistry == null) {
                registryIterator.remove();
                continue;
            }

            Map<String, ClaimEntry> claimed = registryEntry.getValue();
            Iterator<Map.Entry<String, ClaimEntry>> claimIterator = claimed.entrySet().iterator();
            while (claimIterator.hasNext()) {
                ClaimEntry claimEntry = claimIterator.next().getValue();
                if (claimEntry.ownerRef.get() == null) {
                    removeOrphanedMeters(liveRegistry, claimEntry.meterIds);
                    claimEntry.meterIds.clear();
                    claimEntry.released = true;
                    claimIterator.remove();
                }
            }

            if (claimed.isEmpty()) {
                registryIterator.remove();
            }
        }
    }

    private static void removeOrphanedMeters(MeterRegistry registry, Set<Meter.Id> meterIds) {
        if (registry == null || meterIds.isEmpty()) {
            return;
        }
        for (Meter.Id meterId : meterIds) {
            try {
                registry.remove(meterId);
            } catch (Throwable t) {
                LOGGER.warn("Could not remove orphaned meter '{}' from registry during stale claim cleanup", meterId, t);
            }
        }
    }

    /**
     * Handle for an active {@code ClientCorrelationId} claim owned by a metrics helper instance.
     */
    public static final class Claim {
        private final ClientCorrelationTagClaimRegistry parent;
        private final WeakReference<MeterRegistry> registryRef;
        private final Tag tag;
        private final ClaimEntry entry;

        private Claim(
            ClientCorrelationTagClaimRegistry parent,
            MeterRegistry registry,
            Tag tag,
            ClaimEntry entry) {

            this.parent = parent;
            this.registryRef = new WeakReference<>(registry);
            this.tag = tag;
            this.entry = entry;
        }

        /**
         * Gets the claimed {@code ClientCorrelationId} tag.
         *
         * @return the claimed {@link Tag}.
         */
        public Tag getTag() {
            return this.tag;
        }

        /**
         * Associates a registered {@link Meter.Id} with this claim so that if the owner is garbage-collected
         * without calling {@code close()}, the orphaned meter can be removed when the claim is pruned.
         *
         * @param meterId the registered {@link Meter.Id}.
         */
        public void recordMeterId(Meter.Id meterId) {
            this.parent.recordMeterId(this.entry, meterId);
        }

        /**
         * Disassociates a {@link Meter.Id} that has already been removed from the registry.
         *
         * @param meterId the removed {@link Meter.Id}.
         */
        public void forgetMeterId(Meter.Id meterId) {
            this.parent.forgetMeterId(this.entry, meterId);
        }

        /**
         * Idempotently releases this claim without affecting any subsequent owner that may later claim the same value.
         */
        public void release() {
            this.parent.release(this.registryRef.get(), this.tag.getValue(), this.entry);
        }
    }

    private static final class ClaimEntry {
        private final WeakReference<Object> ownerRef;
        private final Set<Meter.Id> meterIds = new HashSet<>();
        private boolean released;

        private ClaimEntry(Object owner) {
            this.ownerRef = new WeakReference<>(owner);
        }
    }

    private static final class IdentityWeakRegistryKey extends WeakReference<MeterRegistry> {
        private final int identityHashCode;

        private IdentityWeakRegistryKey(MeterRegistry registry) {
            super(registry);
            this.identityHashCode = System.identityHashCode(registry);
        }

        private IdentityWeakRegistryKey(MeterRegistry registry, ReferenceQueue<MeterRegistry> queue) {
            super(registry, queue);
            this.identityHashCode = System.identityHashCode(registry);
        }

        @Override
        public int hashCode() {
            return this.identityHashCode;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof IdentityWeakRegistryKey)) {
                return false;
            }
            MeterRegistry thisRegistry = this.get();
            MeterRegistry otherRegistry = ((IdentityWeakRegistryKey) obj).get();
            return thisRegistry != null && thisRegistry == otherRegistry;
        }
    }
}
