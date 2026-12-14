// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.autoconfigure.implementation.aadb2c.configuration;

import com.azure.spring.cloud.autoconfigure.implementation.aad.security.jwt.AadTrustedIssuerRepository;
import com.azure.spring.cloud.autoconfigure.implementation.aad.security.constants.AadJwtClaimNames;
import com.azure.spring.cloud.autoconfigure.implementation.aad.security.jwt.AadIssuerJwsKeySelector;
import com.azure.spring.cloud.autoconfigure.implementation.aad.security.jose.RestClientResourceRetriever;
import com.azure.spring.cloud.autoconfigure.implementation.aad.security.jose.RestOperationsResourceRetriever;
import com.azure.spring.cloud.autoconfigure.implementation.aad.security.jwt.AadJwtIssuerValidator;
import com.azure.spring.cloud.autoconfigure.implementation.aad.utils.AadRestClientBuilderResolver;
import com.azure.spring.cloud.autoconfigure.implementation.aadb2c.security.jwt.AadB2cJwtUserFlowValidator;
import com.azure.spring.cloud.autoconfigure.implementation.aadb2c.security.jwt.AadB2cTrustedIssuerRepository;
import com.azure.spring.cloud.autoconfigure.implementation.aadb2c.configuration.properties.AadB2cProperties;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jose.util.ResourceRetriever;
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import com.nimbusds.jwt.proc.JWTClaimsSetAwareJWSKeySelector;
import com.nimbusds.jwt.proc.JWTProcessor;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Configure necessary beans for Azure AD B2C resource server beans, and import {@link AadB2cOAuth2ClientConfiguration} class for Azure AD
 * B2C OAuth2 client support.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(value = "spring.cloud.azure.active-directory.b2c.enabled", havingValue = "true")
@ConditionalOnClass(BearerTokenAuthenticationToken.class)
@Import({ AadB2cPropertiesConfiguration.class, AadB2cOAuth2ClientConfiguration.class})
public class AadB2cResourceServerAutoConfiguration {

    private final AadB2cProperties properties;
    @SuppressWarnings("removal")
    private final @Nullable RestTemplateBuilder restTemplateBuilder;

    @SuppressWarnings("removal")
    AadB2cResourceServerAutoConfiguration(AadB2cProperties properties, @Nullable RestTemplateBuilder restTemplateBuilder) {
        this.properties = properties;
        this.restTemplateBuilder = restTemplateBuilder;
    }

    @Bean
    @ConditionalOnMissingBean
    AadTrustedIssuerRepository trustedIssuerRepository() {
        validateTenantId(getTrimmedTenantId(properties));
        return new AadB2cTrustedIssuerRepository(properties);
    }

    @Bean
    @ConditionalOnMissingBean(ResourceRetriever.class)
    ResourceRetriever jwtResourceRetriever(ApplicationContext context) {
        return resolveJwtRestClient(context).<ResourceRetriever>map(RestClientResourceRetriever::new)
            .orElseGet(() -> new RestOperationsResourceRetriever(jwtRestTemplateBuilder()));
    }

    @Bean
    @ConditionalOnMissingBean
    JWTClaimsSetAwareJWSKeySelector<SecurityContext> aadIssuerJwsKeySelector(
        AadTrustedIssuerRepository aadTrustedIssuerRepository,
        ResourceRetriever resourceRetriever,
        ApplicationContext context) {
        return resolveJwtRestClient(context)
            .map(client -> AadIssuerJwsKeySelector.withRestClient(client, aadTrustedIssuerRepository, resourceRetriever))
            .orElseGet(() -> new AadIssuerJwsKeySelector(
                jwtRestTemplateBuilder(), aadTrustedIssuerRepository, resourceRetriever));
    }

    private Optional<RestClient> resolveJwtRestClient(ApplicationContext context) {
        return AadRestClientBuilderResolver.resolveWithTimeouts(context, restTemplateBuilder,
            properties.getJwtConnectTimeout(), properties.getJwtReadTimeout());
    }

    @SuppressWarnings("removal")
    private RestTemplateBuilder jwtRestTemplateBuilder() {
        Assert.state(restTemplateBuilder != null, "A RestTemplateBuilder is required for the legacy JWT transport");
        return restTemplateBuilder.connectTimeout(properties.getJwtConnectTimeout())
            .readTimeout(properties.getJwtReadTimeout());
    }

    @Bean
    @ConditionalOnMissingBean
    JWTProcessor<SecurityContext> jwtProcessor(JWTClaimsSetAwareJWSKeySelector<SecurityContext> keySelector) {
        ConfigurableJWTProcessor<SecurityContext> jwtProcessor = new DefaultJWTProcessor<>();
        jwtProcessor.setJWTClaimsSetAwareJWSKeySelector(keySelector);
        return jwtProcessor;
    }

    @Bean
    @ConditionalOnMissingBean
    JwtDecoder jwtDecoder(JWTProcessor<SecurityContext> jwtProcessor,
                          AadTrustedIssuerRepository trustedIssuerRepository) {
        NimbusJwtDecoder decoder = new NimbusJwtDecoder(jwtProcessor);
        List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
        List<String> validAudiences = new ArrayList<>();
        String tenantId = getTrimmedTenantId(properties);
        validateTenantId(tenantId);
        if (StringUtils.hasText(properties.getAppIdUri())) {
            validAudiences.add(properties.getAppIdUri());
        }
        if (StringUtils.hasText(properties.getCredential().getClientId())) {
            validAudiences.add(properties.getCredential().getClientId());
        }
        if (!validAudiences.isEmpty()) {
            validators.add(new JwtClaimValidator<List<String>>(AadJwtClaimNames.AUD,
                audiences -> audiences != null
                    && !audiences.isEmpty()
                    && audiences.stream().anyMatch(validAudiences::contains)));
        }
        validators.add(new JwtClaimValidator<String>(AadJwtClaimNames.TID, tenantId::equals));
        if (!properties.getUserFlows().isEmpty()) {
            validators.add(new AadB2cJwtUserFlowValidator(properties.getUserFlows().values()));
        }
        validators.add(new AadJwtIssuerValidator(trustedIssuerRepository));
        validators.add(new JwtTimestampValidator());
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(validators));
        return decoder;
    }

    private static String getTrimmedTenantId(AadB2cProperties aadB2cProperties) {
        String tenantId = aadB2cProperties.getProfile().getTenantId();
        return tenantId != null ? tenantId.trim().toLowerCase(Locale.ROOT) : null;
    }

    private static void validateTenantId(String tenantId) {
        if (!StringUtils.hasText(tenantId)
            || "common".equalsIgnoreCase(tenantId)
            || "organizations".equalsIgnoreCase(tenantId)
            || "consumers".equalsIgnoreCase(tenantId)) {
            throw new IllegalArgumentException(
                "For B2C resource server, "
                    + "'spring.cloud.azure.active-directory.b2c.profile.tenant-id' "
                    + "cannot be null, empty, or set to 'common', "
                    + "'organizations', or 'consumers'. "
                    + "These values are not supported for resource server token "
                    + "validation because a specific tenant ID is required to "
                    + "validate the token 'tid' claim and issuer against a "
                    + "single B2C tenant. "
                    + "Please configure an explicit tenant ID for your "
                    + "organization's tenant.");
        }
    }
}
