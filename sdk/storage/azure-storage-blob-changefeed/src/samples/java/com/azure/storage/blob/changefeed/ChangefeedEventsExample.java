// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed;

import com.azure.core.util.BinaryData;
import com.azure.core.util.Configuration;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEvent;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEventData;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEventPreviousInfo;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEventType;
import com.azure.storage.blob.changefeed.models.BlobChangefeedOperationName;
import com.azure.storage.blob.changefeed.models.BlobChangefeedOperationResult;
import com.azure.storage.blob.changefeed.models.BlobChangefeedPropertyChange;
import com.azure.storage.blob.changefeed.models.BlobChangefeedTagsChange;
import com.azure.storage.blob.models.AccessTier;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.common.StorageSharedKeyCredential;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * This example makes a few changes to a container and a blob, then reads them back from the change feed and prints
 * what each event says about the change.
 * <p>
 * Change feed must be enabled on the storage account. Events usually show up in the change feed within a few minutes,
 * so the example polls for up to 20 minutes. Container events (create, delete, restore and metadata changes) are only
 * written by service versions that support change feed schema version 8; on accounts without that support only the
 * blob events will appear.
 */
public class ChangefeedEventsExample {
    private static final Duration POLL_INTERVAL = Duration.ofSeconds(30);
    private static final Duration TIMEOUT = Duration.ofMinutes(20);

    /**
     * Entry point into the change feed events example.
     *
     * @param args Unused. Arguments to the program.
     * @throws InterruptedException If the thread is interrupted while waiting for events.
     */
    public static void main(String[] args) throws InterruptedException {
        String accountName = Configuration.getGlobalConfiguration().get("PRIMARY_STORAGE_ACCOUNT_NAME");
        String accountKey = Configuration.getGlobalConfiguration().get("PRIMARY_STORAGE_ACCOUNT_KEY");

        BlobServiceClient serviceClient = new BlobServiceClientBuilder()
            .endpoint(String.format(Locale.ROOT, "https://%s.blob.core.windows.net", accountName))
            .credential(new StorageSharedKeyCredential(accountName, accountKey))
            .buildClient();
        BlobChangefeedClient changefeedClient = new BlobChangefeedClientBuilder(serviceClient).buildClient();

        /*
         * The change feed is organized by hour, and the client rounds the start time down to the hour, so we will see
         * other events from this hour too. We only print the ones for our container.
         */
        OffsetDateTime startTime = OffsetDateTime.now();
        String containerName = "changefeedsample" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        /*
         * Make some changes. Each one is recorded as a change feed event.
         */
        BlobContainerClient containerClient = serviceClient.createBlobContainer(containerName);
        BlobClient blobClient = containerClient.getBlobClient("sample.txt");
        blobClient.upload(BinaryData.fromString("Hello, change feed!"));
        blobClient.setHttpHeaders(new BlobHttpHeaders().setContentType("text/plain").setContentLanguage("en-US"));
        blobClient.setTags(Collections.singletonMap("project", "changefeed-sample"));
        blobClient.setAccessTier(AccessTier.COOL);
        containerClient.setMetadata(Collections.singletonMap("purpose", "sample"));
        containerClient.delete();

        Set<BlobChangefeedOperationName> expected = new LinkedHashSet<>(Arrays.asList(
            BlobChangefeedOperationName.CREATE_CONTAINER, BlobChangefeedOperationName.PUT_BLOB,
            BlobChangefeedOperationName.SET_BLOB_PROPERTIES, BlobChangefeedOperationName.SET_BLOB_TAGS,
            BlobChangefeedOperationName.SET_BLOB_TIER, BlobChangefeedOperationName.SET_CONTAINER_METADATA,
            BlobChangefeedOperationName.DELETE_CONTAINER));

        /*
         * Read the change feed. After the first read, resume from the cursor so that each poll only returns events we
         * haven't seen yet.
         */
        String containerSubject = "/blobServices/default/containers/" + containerName;
        String cursor = null;
        OffsetDateTime deadline = OffsetDateTime.now().plus(TIMEOUT);
        System.out.printf("Waiting for change feed events for container %s...%n", containerName);

        while (!expected.isEmpty() && OffsetDateTime.now().isBefore(deadline)) {
            Iterable<BlobChangefeedPagedResponse> pages = cursor == null
                ? changefeedClient.getEvents(startTime, null).iterableByPage()
                : changefeedClient.getEvents(cursor).iterableByPage();

            for (BlobChangefeedPagedResponse page : pages) {
                for (BlobChangefeedEvent event : page.getValue()) {
                    if (event.getSubject().equals(containerSubject)
                        || event.getSubject().startsWith(containerSubject + "/")) {
                        printEvent(event);
                        expected.remove(event.getData().getOperationName());
                    }
                }
                cursor = page.getContinuationToken();
            }

            if (!expected.isEmpty()) {
                Thread.sleep(POLL_INTERVAL.toMillis());
            }
        }

        if (!expected.isEmpty()) {
            System.out.printf("Timed out before seeing events for: %s%n", expected);
        }
    }

    /*
     * Prints the parts of an event that are relevant to the operation that produced it.
     */
    private static void printEvent(BlobChangefeedEvent event) {
        BlobChangefeedEventData data = event.getData();
        BlobChangefeedEventType eventType = event.getEventType();

        System.out.printf("%n%s  %s / %s  (schema version %d)%n  subject: %s%n", event.getEventTime(), eventType,
            data.getOperationName(), event.getSchemaVersion(), event.getSubject());

        if (BlobChangefeedEventType.CONTAINER_CREATED.equals(eventType)
            || BlobChangefeedEventType.CONTAINER_DELETED.equals(eventType)
            || BlobChangefeedEventType.CONTAINER_PROPERTIES_UPDATED.equals(eventType)) {
            // The container version identifies this instance of the container. Keep it if you might want to restore
            // the container after deleting it: BlobServiceClient.undeleteBlobContainer(name, version).
            System.out.printf("  container version: %s%n", data.getContainerVersion());
            if (data.getRestoredContainerVersion() != null) {
                System.out.printf("  restored from container version: %s%n", data.getRestoredContainerVersion());
            }
            return;
        }

        System.out.printf("  blob type: %s, content type: %s, length: %d, tier: %s%n", data.getBlobType(),
            data.getContentType(), data.getContentLength(), data.getBlobAccessTier());

        if (data.getUpdatedBlobProperties() != null) {
            for (BlobChangefeedPropertyChange change : data.getUpdatedBlobProperties().values()) {
                System.out.printf("  property %s: '%s' -> '%s'%n", change.getPropertyName(), change.getOldValue(),
                    change.getNewValue());
            }
        }

        BlobChangefeedTagsChange tags = data.getUpdatedBlobTags();
        if (tags != null) {
            System.out.printf("  tags: %s -> %s%n", tags.getOldTags(), tags.getNewTags());
        }

        BlobChangefeedEventPreviousInfo previousInfo = data.getPreviousInfo();
        if (previousInfo != null) {
            System.out.printf("  previous tier: %s, previous version: %s, was soft deleted: %b%n",
                previousInfo.getPreviousTier(), previousInfo.getOldBlobVersion(), previousInfo.isBlobSoftDeleted());
        }

        BlobChangefeedOperationResult operation = data.getLongRunningOperationInfo();
        if (operation != null) {
            System.out.printf("  async operation: destination tier %s, copy id %s%n",
                operation.getDestinationAccessTier(), operation.getCopyId());
        }
    }
}
