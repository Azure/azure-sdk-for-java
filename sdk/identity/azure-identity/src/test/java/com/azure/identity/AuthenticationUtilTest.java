// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.identity;

import com.azure.core.credential.TokenRequestContext;
import com.azure.core.http.HttpClient;
import com.azure.core.test.utils.MockTokenCredential;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.Collections;
import java.util.function.Supplier;

import static com.azure.identity.AuthenticationUtil.getBearerTokenSupplier;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

public class AuthenticationUtilTest {

    @Test
    public void testGetBearerTokenSupplier() {
        MockTokenCredential credential = spy(new MockTokenCredential());
        try (MockedStatic<HttpClient> httpClient = mockStatic(HttpClient.class)) {
            Supplier<String> supplier = getBearerTokenSupplier(credential, "scope");
            assertEquals("mockToken", supplier.get());
            assertEquals("mockToken", supplier.get());
            httpClient.verifyNoInteractions();
        }

        ArgumentCaptor<TokenRequestContext> context = ArgumentCaptor.forClass(TokenRequestContext.class);
        verify(credential).getTokenSync(context.capture());
        assertEquals(Collections.singletonList("scope"), context.getValue().getScopes());
        assertTrue(context.getValue().isCaeEnabled());
    }
}
