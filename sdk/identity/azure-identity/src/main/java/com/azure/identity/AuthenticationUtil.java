// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.identity;

import com.azure.core.credential.AccessTokenCache;
import com.azure.core.credential.TokenCredential;
import com.azure.core.credential.TokenRequestContext;

import java.util.function.Supplier;

/**
 * Utility methods for working with authentication.
 */
public final class AuthenticationUtil {

    private AuthenticationUtil() {
    }

    /**
     * Creates a {@link Supplier} that provides a Bearer token from the specified credential.
     * The supplier caches the token and calls the credential when a token is needed or due for refresh.
     * <p><strong>Using the supplier:</strong></p>
     * <!-- src_embed com.azure.identity.util.getBearerTokenSupplier -->
     * <pre>
     * DefaultAzureCredential credential = new DefaultAzureCredentialBuilder&#40;&#41;.build&#40;&#41;;
     * String scope = &quot;https:&#47;&#47;cognitiveservices.azure.com&#47;.default&quot;;
     * Supplier&lt;String&gt; supplier = AuthenticationUtil.getBearerTokenSupplier&#40;credential, scope&#41;;
     *
     * &#47;&#47; Use this Authorization header value only for requests to the Azure service identified by the scope.
     * String authorization = &quot;Bearer &quot; + supplier.get&#40;&#41;;
     * </pre>
     * <!-- end com.azure.identity.util.getBearerTokenSupplier -->
     *
     * @param credential The {@link TokenCredential} from which to retrieve a token.
     * @param scopes The scopes as appropriate for the token you are retrieving.
     * @return A {@link Supplier} which returns the bearer token as a {@link String}.
     */
    public static Supplier<String> getBearerTokenSupplier(TokenCredential credential, String... scopes) {
        AccessTokenCache cache = new AccessTokenCache(credential);
        return () -> {
            TokenRequestContext context = new TokenRequestContext().addScopes(scopes).setCaeEnabled(true);
            return cache.getTokenSync(context, false).getToken();
        };
    }
}
