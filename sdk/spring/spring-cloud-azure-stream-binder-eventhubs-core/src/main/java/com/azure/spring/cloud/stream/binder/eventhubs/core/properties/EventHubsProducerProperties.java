// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.stream.binder.eventhubs.core.properties;

import com.azure.spring.messaging.AzureHeaders;
import com.azure.spring.messaging.eventhubs.core.properties.ProducerProperties;

import java.time.Duration;

/**
 *  Event Hubs producer properties
 */
public class EventHubsProducerProperties extends ProducerProperties {

    /**
     * Creates an instance of {@link EventHubsProducerProperties}.
     */
    public EventHubsProducerProperties() {
    }

    /**
     * Whether the producer should act in a synchronous manner with respect to sending messages into destination.
     * If true, the producer will wait for a response from Event Hub after a send operation before sending next message.
     * If false, the producer will keep sending without waiting response
     * <p>
     * Default: false
     */
    private boolean sync;

    /**
     * Whether this producer binding allows {@link AzureHeaders#NAME} to select an Event Hub for an individual message.
     * Defaults to {@code false}. If disabled or the header is absent, the producer uses the configured destination.
     * If enabled and present, the header must be a nonblank string. The application must validate the destination
     * and set the header from trusted routing logic; enabling this property does not configure an allowlist.
     */
    private boolean dynamicDestinationEnabled;

    /**
     * Effective only if sync is set to true.
     * The amount of time to wait for a response from Event Hub after a send operation, in milliseconds.
     * <p>
     * Default: 10000
     */
    private Duration sendTimeout = Duration.ofMillis(10000);

    /**
     * Check whether is sync.
     *
     * @return true if is sync,false otherwise
     */
    public boolean isSync() {
        return sync;
    }

    /**
     * Set sync.
     *
     * @param sync the sync
     */
    public void setSync(boolean sync) {
        this.sync = sync;
    }

    /**
     * Returns whether trusted application messages may override the binding destination.
     *
     * @return whether per-message destinations are enabled. Defaults to false.
     */
    public boolean isDynamicDestinationEnabled() {
        return dynamicDestinationEnabled;
    }

    /**
     * Enables destination overrides through {@link AzureHeaders#NAME} for this producer binding.
     * Enable only if the application validates and sets the routing header.
     *
     * @param dynamicDestinationEnabled whether to allow per-message destinations.
     */
    public void setDynamicDestinationEnabled(boolean dynamicDestinationEnabled) {
        this.dynamicDestinationEnabled = dynamicDestinationEnabled;
    }

    /**
     * Get send time out.
     *
     * @return sendTimeout the send time out
     */
    public Duration getSendTimeout() {
        return sendTimeout;
    }

    /**
     * Set send time out.
     *
     * @param sendTimeout the send time out
     */
    public void setSendTimeout(Duration sendTimeout) {
        this.sendTimeout = sendTimeout;
    }

}
