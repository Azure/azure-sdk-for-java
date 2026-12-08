// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.storage.blob.changefeed;

import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEvent;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEventData;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEventPreviousInfo;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEventType;
import com.azure.storage.blob.changefeed.models.BlobChangefeedOperationName;
import com.azure.storage.blob.changefeed.models.BlobChangefeedPropertyChange;
import com.azure.storage.blob.changefeed.models.BlobChangefeedTagsChange;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * WARNING: MODIFYING THIS FILE WILL REQUIRE CORRESPONDING UPDATES TO README.md FILE. LINE NUMBERS
 * ARE USED TO EXTRACT APPROPRIATE CODE SEGMENTS FROM THIS FILE. ADD NEW CODE AT THE BOTTOM TO AVOID CHANGING
 * LINE NUMBERS OF EXISTING CODE SAMPLES.
 *
 * Code samples for the README.md
 */
public class ReadmeSamples {

    private final BlobServiceClient blobServiceClient = new BlobServiceClientBuilder().buildClient();
    private BlobChangefeedClient client = new BlobChangefeedClientBuilder(blobServiceClient).buildClient();

    public void getClient() {
        // BEGIN: readme-sample-getClient
        client = new BlobChangefeedClientBuilder(blobServiceClient).buildClient();
        // END: readme-sample-getClient
    }

    public void changefeed() {
        // BEGIN: readme-sample-changefeed
        client.getEvents().forEach(event ->
            System.out.printf("Topic: %s, Subject: %s%n", event.getTopic(), event.getSubject()));
        // END: readme-sample-changefeed
    }

    public void changefeedBetweenDates() {
        // BEGIN: readme-sample-changefeedBetweenDates
        OffsetDateTime startTime = OffsetDateTime.MIN;
        OffsetDateTime endTime = OffsetDateTime.now();

        client.getEvents(startTime, endTime).forEach(event ->
            System.out.printf("Topic: %s, Subject: %s%n", event.getTopic(), event.getSubject()));
        // END: readme-sample-changefeedBetweenDates
    }

    public void changefeedResumeWithCursor() {
        // BEGIN: readme-sample-changefeedResumeWithCursor
        BlobChangefeedPagedIterable iterable = client.getEvents();
        Iterable<BlobChangefeedPagedResponse> pages = iterable.iterableByPage();

        String cursor = null;
        for (BlobChangefeedPagedResponse page : pages) {
            page.getValue().forEach(event ->
                System.out.printf("Topic: %s, Subject: %s%n", event.getTopic(), event.getSubject()));
            /*
             * Get the change feed cursor. The cursor is not required to get each page of events,
             * it is intended to be saved and used to resume iterating at a later date.
             */
            cursor = page.getContinuationToken();
        }

        /* Resume iterating from the pervious position with the cursor. */
        client.getEvents(cursor).forEach(event ->
            System.out.printf("Topic: %s, Subject: %s%n", event.getTopic(), event.getSubject()));
        // END: readme-sample-changefeedResumeWithCursor
    }

    public void changefeedPollForEventsWithCursor() {
        // BEGIN: readme-sample-changefeedPollForEventsWithCursor
        List<BlobChangefeedEvent> changefeedEvents = new ArrayList<>();

        /* Get the start time.  The change feed client will round start time down to the nearest hour if you provide
           an OffsetDateTime with minutes and seconds. */
        OffsetDateTime startTime = OffsetDateTime.now();

        /* Get your polling interval. */
        long pollingInterval = 1000 * 60 * 5; /* 5 minutes. */

        /* Get initial set of events. */
        Iterable<BlobChangefeedPagedResponse> pages = client.getEvents(startTime, null).iterableByPage();

        String continuationToken = null;

        while (true) {
            for (BlobChangefeedPagedResponse page : pages) {
                changefeedEvents.addAll(page.getValue());
                /*
                 * Get the change feed cursor. The cursor is not required to get each page of events,
                 * it is intended to be saved and used to resume iterating at a later date.
                 */
                continuationToken = page.getContinuationToken();
            }

            /* Wait before processing next batch of events. */
            try {
                Thread.sleep(pollingInterval);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            /* Resume from last continuation token and fetch latest set of events. */
            pages = client.getEvents(continuationToken).iterableByPage();
        }
        // END: readme-sample-changefeedPollForEventsWithCursor
    }

    public void changefeedContainerEvents() {
        // BEGIN: readme-sample-changefeedContainerEvents
        client.getEvents().forEach(event -> {
            BlobChangefeedEventData data = event.getData();
            BlobChangefeedEventType eventType = event.getEventType();

            if (BlobChangefeedOperationName.RESTORE_CONTAINER.equals(data.getOperationName())) {
                // A soft-deleted container was restored. The restored container gets a new version; the version it
                // was restored from is reported separately.
                System.out.printf("Container %s restored from version %s as version %s%n", event.getSubject(),
                    data.getRestoredContainerVersion(), data.getContainerVersion());
            } else if (BlobChangefeedEventType.CONTAINER_CREATED.equals(eventType)) {
                System.out.printf("Container %s created%n", event.getSubject());
            } else if (BlobChangefeedEventType.CONTAINER_DELETED.equals(eventType)) {
                // Keep the version if you may want to restore the container with
                // BlobServiceClient.undeleteBlobContainer(containerName, containerVersion).
                System.out.printf("Container %s deleted, version %s%n", event.getSubject(),
                    data.getContainerVersion());
            } else if (BlobChangefeedEventType.CONTAINER_PROPERTIES_UPDATED.equals(eventType)) {
                System.out.printf("Container %s updated by %s%n", event.getSubject(), data.getOperationName());
            }
        });
        // END: readme-sample-changefeedContainerEvents
    }

    public void changefeedBlobChangeDetails() {
        // BEGIN: readme-sample-changefeedBlobChangeDetails
        client.getEvents().forEach(event -> {
            BlobChangefeedEventData data = event.getData();
            System.out.printf("%s %s (schema version %d)%n", data.getOperationName(), event.getSubject(),
                event.getSchemaVersion());

            // Properties changed by Set Blob Properties.
            Map<String, BlobChangefeedPropertyChange> properties = data.getUpdatedBlobProperties();
            if (properties != null) {
                properties.values().forEach(change -> System.out.printf("  %s: '%s' -> '%s'%n",
                    change.getPropertyName(), change.getOldValue(), change.getNewValue()));
            }

            // Tags changed by Set Blob Tags.
            BlobChangefeedTagsChange tags = data.getUpdatedBlobTags();
            if (tags != null) {
                System.out.printf("  tags: %s -> %s%n", tags.getOldTags(), tags.getNewTags());
            }

            // State of the blob before the operation, for example its previous tier or version.
            BlobChangefeedEventPreviousInfo previousInfo = data.getPreviousInfo();
            if (previousInfo != null) {
                System.out.printf("  previous tier: %s, previous version: %s%n", previousInfo.getPreviousTier(),
                    previousInfo.getOldBlobVersion());
            }
        });
        // END: readme-sample-changefeedBlobChangeDetails
    }
}

