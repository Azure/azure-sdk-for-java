// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.share;

import com.azure.core.util.Context;
import com.azure.storage.common.StorageSharedKeyCredential;
import com.azure.storage.file.share.implementation.util.ShareSasImplUtil;
import com.azure.storage.file.share.models.UserDelegationKey;
import com.azure.storage.file.share.sas.ShareFileSasPermission;
import com.azure.storage.file.share.sas.ShareServiceSasSignatureValues;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;

public class ShareSasValidationTests {
    @Test
    public void rejectLineFeedInContentType() {
        ShareServiceSasSignatureValues values
            = new ShareServiceSasSignatureValues(OffsetDateTime.parse("2030-01-01T00:00Z"),
                new ShareFileSasPermission().setReadPermission(true)).setContentType("text\nplain");
        ShareSasImplUtil signer = new ShareSasImplUtil(values, "share", "file");
        StorageSharedKeyCredential credential = new StorageSharedKeyCredential("account", "dGVzdA==");
        UserDelegationKey key = new UserDelegationKey().setValue("dGVzdA==");

        assertThrows(IllegalArgumentException.class, () -> signer.generateSas(credential, Context.NONE));
        assertThrows(IllegalArgumentException.class,
            () -> signer.generateUserDelegationSas(key, "account", null, Context.NONE));
        values.setShareName("share").setFilePath("file");
        assertThrows(IllegalArgumentException.class, () -> values.generateSasQueryParameters(credential));
    }
}
