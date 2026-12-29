// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.queue;

import com.azure.core.util.Context;
import com.azure.storage.common.StorageSharedKeyCredential;
import com.azure.storage.queue.implementation.util.QueueSasImplUtil;
import com.azure.storage.queue.models.UserDelegationKey;
import com.azure.storage.queue.sas.QueueSasPermission;
import com.azure.storage.queue.sas.QueueServiceSasSignatureValues;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;

public class QueueSasValidationTests {
    @Test
    public void rejectLineFeedInIdentifier() {
        QueueServiceSasSignatureValues values = new QueueServiceSasSignatureValues("policy\nname");
        StorageSharedKeyCredential credential = new StorageSharedKeyCredential("account", "dGVzdA==");
        QueueSasImplUtil signer = new QueueSasImplUtil(values, "queue");

        assertThrows(IllegalArgumentException.class, () -> signer.generateSas(credential, Context.NONE));
        assertThrows(IllegalArgumentException.class,
            () -> values.setQueueName("queue").generateSasQueryParameters(credential));
    }

    @Test
    public void rejectLineFeedInDelegationKeyMetadata() {
        QueueServiceSasSignatureValues values = new QueueServiceSasSignatureValues(
            OffsetDateTime.parse("2030-01-01T00:00Z"), new QueueSasPermission().setReadPermission(true));
        QueueSasImplUtil signer = new QueueSasImplUtil(values, "queue");
        UserDelegationKey key = new UserDelegationKey().setSignedObjectId("id\n").setValue("dGVzdA==");

        assertThrows(IllegalArgumentException.class,
            () -> signer.generateUserDelegationSas(key, "account", null, Context.NONE));
    }
}
