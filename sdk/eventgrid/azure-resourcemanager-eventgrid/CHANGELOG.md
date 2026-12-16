# Release History

## 1.3.0-beta.3 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

### Other Changes

## 1.3.0-beta.2 (2026-10-09)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package api-version 2026-06-15-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.EventSubscriptionsListResult` was removed

#### `models.PrivateEndpointConnectionListResult` was removed

#### `models.SubscriptionsListResult` was removed

#### `models.NamespaceTopicsListResult` was removed

#### `models.OperationsListResult` was removed

#### `models.DomainsListResult` was removed

#### `models.TopicSpacesListResult` was removed

#### `models.TopicsListResult` was removed

#### `models.DomainTopicsListResult` was removed

#### `models.ChannelsListResult` was removed

#### `models.CaCertificatesListResult` was removed

#### `models.VerifiedPartnersListResult` was removed

#### `models.NetworkSecurityPerimeterConfigurationList` was removed

#### `models.EventTypesListResult` was removed

#### `models.NamespacesListResult` was removed

#### `models.PartnerConfigurationsListResult` was removed

#### `models.PrivateLinkResourcesListResult` was removed

#### `models.PermissionBindingsListResult` was removed

#### `models.ClientsListResult` was removed

#### `models.PartnerNamespacesListResult` was removed

#### `models.ClientGroupsListResult` was removed

#### `models.PartnerRegistrationsListResult` was removed

#### `models.SystemTopicsListResult` was removed

#### `models.TopicTypesListResult` was removed

#### `models.PartnerTopicsListResult` was removed

#### `models.PartnerDestinationsListResult` was removed

#### `models.PartnerDestinationInfo` was modified

* `validate()` was removed

#### `models.PartnerUpdateDestinationInfo` was modified

* `validate()` was removed

#### `models.PrivateEndpoint` was modified

* `validate()` was removed

#### `models.StringNotBeginsWithAdvancedFilter` was modified

* `validate()` was removed

#### `models.ConnectionState` was modified

* `validate()` was removed

#### `models.StringEndsWithFilter` was modified

* `validate()` was removed

#### `models.InlineEventProperties` was modified

* `validate()` was removed

#### `models.WebhookEventSubscriptionDestination` was modified

* `validate()` was removed

#### `models.StringEndsWithAdvancedFilter` was modified

* `validate()` was removed

#### `models.NumberInRangeAdvancedFilter` was modified

* `validate()` was removed

#### `models.IsNotNullAdvancedFilter` was modified

* `validate()` was removed

#### `models.BoolEqualsFilter` was modified

* `validate()` was removed

#### `models.UpdateTopicSpacesConfigurationInfo` was modified

* `validate()` was removed

#### `models.DeliveryConfiguration` was modified

* `validate()` was removed

#### `models.PartnerConfigurationUpdateParameters` was modified

* `validate()` was removed

#### `models.UpdateTopicsConfigurationInfo` was modified

* `validate()` was removed

#### `models.StringNotEndsWithFilter` was modified

* `validate()` was removed

#### `models.ServiceBusQueueEventSubscriptionDestination` was modified

* `validate()` was removed

#### `models.UserIdentityProperties` was modified

* `validate()` was removed

#### `models.TopicUpdateParameters` was modified

* `validate()` was removed

#### `models.IsNullOrUndefinedAdvancedFilter` was modified

* `validate()` was removed

#### `models.NumberLessThanFilter` was modified

* `validate()` was removed

#### `models.StringNotBeginsWithFilter` was modified

* `validate()` was removed

#### `models.PartnerDestination$Definition` was modified

* `withPartnerRegistrationImmutableId(java.util.UUID)` was removed

#### `models.PartnerTopic$Definition` was modified

* `withPartnerRegistrationImmutableId(java.util.UUID)` was removed

#### `models.StringContainsFilter` was modified

* `validate()` was removed

#### `models.Filter` was modified

* `validate()` was removed

#### `models.ResourceSku` was modified

* `validate()` was removed

#### `models.StringNotInFilter` was modified

* `validate()` was removed

#### `models.PartnerClientAuthentication` was modified

* `validate()` was removed

#### `models.ClientCertificateAuthentication` was modified

* `validate()` was removed

#### `models.RoutingEnrichments` was modified

* `validate()` was removed

#### `models.WebhookAuthenticationSettings` was modified

* `validate()` was removed

#### `models.NumberNotInFilter` was modified

* `validate()` was removed

#### `models.StringBeginsWithAdvancedFilter` was modified

* `validate()` was removed

#### `models.TopicsConfiguration` was modified

* `validate()` was removed

#### `models.DeliveryAttributeMapping` was modified

* `validate()` was removed

#### `models.DomainUpdateParameters` was modified

* `validate()` was removed

#### `models.PartnerRegistration$Definition` was modified

* `withPartnerRegistrationImmutableId(java.util.UUID)` was removed

#### `models.StringNotEndsWithAdvancedFilter` was modified

* `validate()` was removed

#### `models.NumberGreaterThanAdvancedFilter` was modified

* `validate()` was removed

#### `models.StringBeginsWithFilter` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeterConfigurationIssues` was modified

* `NetworkSecurityPerimeterConfigurationIssues()` was changed to private access
* `withSuggestedResourceIds(java.util.List)` was removed
* `validate()` was removed
* `withName(java.lang.String)` was removed
* `withDescription(java.lang.String)` was removed
* `withIssueType(models.NetworkSecurityPerimeterConfigurationIssueType)` was removed
* `withSuggestedAccessRules(java.util.List)` was removed
* `withSeverity(models.NetworkSecurityPerimeterConfigurationIssueSeverity)` was removed

#### `models.BoolEqualsAdvancedFilter` was modified

* `validate()` was removed

#### `models.StringNotInAdvancedFilter` was modified

* `validate()` was removed

#### `models.NumberLessThanAdvancedFilter` was modified

* `validate()` was removed

#### `models.StringInFilter` was modified

* `validate()` was removed

#### `models.TopicSpacesConfiguration` was modified

* `validate()` was removed

#### `models.StaticDeliveryAttributeMapping` was modified

* `validate()` was removed

#### `models.EventSubscriptionDestination` was modified

* `validate()` was removed

#### `models.DeliveryWithResourceIdentity` was modified

* `validate()` was removed

#### `models.NamespaceSku` was modified

* `validate()` was removed

#### `models.PartnerDestination` was modified

* `java.util.UUID partnerRegistrationImmutableId()` -> `java.lang.String partnerRegistrationImmutableId()`

#### `models.AzureFunctionEventSubscriptionDestination` was modified

* `validate()` was removed

#### `models.DeadLetterDestination` was modified

* `validate()` was removed

#### `models.DynamicDeliveryAttributeMapping` was modified

* `validate()` was removed

#### `models.NumberInFilter` was modified

* `validate()` was removed

#### `models.PartnerRegistration` was modified

* `java.util.UUID partnerRegistrationImmutableId()` -> `java.lang.String partnerRegistrationImmutableId()`

#### `models.StorageBlobDeadLetterDestination` was modified

* `validate()` was removed

#### `models.EncodedIssuerCertificateInfo` was modified

* `validate()` was removed

#### `models.JsonField` was modified

* `validate()` was removed

#### `models.CustomJwtAuthenticationSettings` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeterConfigurationProfile` was modified

* `NetworkSecurityPerimeterConfigurationProfile()` was changed to private access
* `withAccessRulesVersion(java.lang.String)` was removed
* `withDiagnosticSettingsVersion(java.lang.String)` was removed
* `validate()` was removed
* `withEnabledLogCategories(java.util.List)` was removed
* `withAccessRules(java.util.List)` was removed
* `withName(java.lang.String)` was removed

#### `models.NumberLessThanOrEqualsFilter` was modified

* `validate()` was removed

#### `models.PartnerTopicInfo` was modified

* `validate()` was removed

#### `models.StaticStringRoutingEnrichment` was modified

* `validate()` was removed

#### `models.ResourceMoveChangeHistory` was modified

* `validate()` was removed

#### `models.CustomDomainConfiguration` was modified

* `validate()` was removed

#### `models.StringNotContainsFilter` was modified

* `validate()` was removed

#### `models.PartnerTopic` was modified

* `java.util.UUID partnerRegistrationImmutableId()` -> `java.lang.String partnerRegistrationImmutableId()`

#### `models.WebhookPartnerDestinationInfo` was modified

* `validate()` was removed

#### `models.PartnerNamespaceRegenerateKeyRequest` was modified

* `validate()` was removed

#### `models.PartnerAuthorization` was modified

* `validate()` was removed

#### `models.NumberGreaterThanOrEqualsFilter` was modified

* `validate()` was removed

#### `models.RetryPolicy` was modified

* `validate()` was removed

#### `models.JsonInputSchemaMapping` was modified

* `validate()` was removed

#### `models.DynamicRoutingEnrichment` was modified

* `validate()` was removed

#### `models.EventSubscriptionIdentity` was modified

* `validate()` was removed

#### `models.CustomJwtAuthenticationManagedIdentity` was modified

* `validate()` was removed

#### `models.EventSubscriptionFilter` was modified

* `validate()` was removed

#### `models.PartnerUpdateTopicInfo` was modified

* `validate()` was removed

#### `models.InboundIpRule` was modified

* `validate()` was removed

#### `models.PartnerEventSubscriptionDestination` was modified

* `validate()` was removed

#### `models.DeadLetterWithResourceIdentity` was modified

* `validate()` was removed

#### `models.StorageQueueEventSubscriptionDestination` was modified

* `validate()` was removed

#### `models.IsNotNullFilter` was modified

* `validate()` was removed

#### `models.OperationInfo` was modified

* `OperationInfo()` was changed to private access
* `withProvider(java.lang.String)` was removed
* `withResource(java.lang.String)` was removed
* `withDescription(java.lang.String)` was removed
* `withOperation(java.lang.String)` was removed
* `validate()` was removed

#### `models.StringInAdvancedFilter` was modified

* `validate()` was removed

#### `models.ClientAuthenticationSettings` was modified

* `validate()` was removed

#### `models.QueueInfo` was modified

* `validate()` was removed

#### `models.PartnerTopicUpdateParameters` was modified

* `validate()` was removed

#### `models.PushInfo` was modified

* `validate()` was removed

#### `models.PartnerDetails` was modified

* `PartnerDetails()` was changed to private access
* `withSetupUri(java.lang.String)` was removed
* `validate()` was removed
* `withDescription(java.lang.String)` was removed
* `withLongDescription(java.lang.String)` was removed

#### `models.ResourceAssociation` was modified

* `ResourceAssociation()` was changed to private access
* `withName(java.lang.String)` was removed
* `withAccessMode(models.NetworkSecurityPerimeterAssociationAccessMode)` was removed
* `validate()` was removed

#### `models.PartnerDestinationUpdateParameters` was modified

* `validate()` was removed

#### `models.StringContainsAdvancedFilter` was modified

* `validate()` was removed

#### `models.FiltersConfiguration` was modified

* `validate()` was removed

#### `models.DomainRegenerateKeyRequest` was modified

* `validate()` was removed

#### `models.NumberNotInRangeAdvancedFilter` was modified

* `validate()` was removed

#### `models.NamespaceUpdateParameters` was modified

* `validate()` was removed

#### `models.NumberGreaterThanFilter` was modified

* `validate()` was removed

#### `models.TopicTypeAdditionalEnforcedPermission` was modified

* `TopicTypeAdditionalEnforcedPermission()` was changed to private access
* `validate()` was removed
* `withIsDataAction(java.lang.Boolean)` was removed
* `withPermissionName(java.lang.String)` was removed

#### `models.IdentityInfo` was modified

* `validate()` was removed

#### `models.NumberNotInAdvancedFilter` was modified

* `validate()` was removed

#### `models.MonitorAlertEventSubscriptionDestination` was modified

* `validate()` was removed

#### `models.EventTypeInfo` was modified

* `validate()` was removed

#### `models.ServiceBusTopicEventSubscriptionDestination` was modified

* `validate()` was removed

#### `models.WebhookUpdatePartnerDestinationInfo` was modified

* `validate()` was removed

#### `models.CustomWebhookAuthenticationManagedIdentity` was modified

* `validate()` was removed

#### `models.RoutingIdentityInfo` was modified

* `validate()` was removed

#### `models.SystemTopicUpdateParameters` was modified

* `validate()` was removed

#### `models.NamespaceTopicEventSubscriptionDestination` was modified

* `validate()` was removed

#### `models.PartnerNamespaceUpdateParameters` was modified

* `validate()` was removed

#### `models.AdvancedFilter` was modified

* `validate()` was removed

#### `models.FederatedIdentityCredentialInfo` was modified

* `java.util.UUID federatedClientId()` -> `java.lang.String federatedClientId()`
* `validate()` was removed
* `withFederatedClientId(java.util.UUID)` was removed

#### `models.NetworkSecurityPerimeterSubscription` was modified

* `NetworkSecurityPerimeterSubscription()` was changed to private access
* `withId(java.lang.String)` was removed
* `validate()` was removed

#### `models.SubscriptionUpdateParameters` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeterProfileAccessRule` was modified

* `NetworkSecurityPerimeterProfileAccessRule()` was changed to private access
* `withName(java.lang.String)` was removed
* `withSubscriptions(java.util.List)` was removed
* `withType(java.lang.String)` was removed
* `withEmailAddresses(java.util.List)` was removed
* `validate()` was removed
* `withAddressPrefixes(java.util.List)` was removed
* `withNetworkSecurityPerimeters(java.util.List)` was removed
* `withPhoneNumbers(java.util.List)` was removed
* `withDirection(models.NetworkSecurityPerimeterProfileAccessRuleDirection)` was removed
* `withFullyQualifiedArmId(java.lang.String)` was removed
* `withFullyQualifiedDomainNames(java.util.List)` was removed

#### `models.NamespaceTopicUpdateParameters` was modified

* `validate()` was removed

#### `models.TopicRegenerateKeyRequest` was modified

* `validate()` was removed

#### `models.PartnerRegistrationUpdateParameters` was modified

* `validate()` was removed

#### `models.CustomDomainIdentity` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeterInfo` was modified

* `NetworkSecurityPerimeterInfo()` was changed to private access
* `withId(java.lang.String)` was removed
* `withLocation(java.lang.String)` was removed
* `validate()` was removed
* `withPerimeterGuid(java.lang.String)` was removed

#### `models.StaticRoutingEnrichment` was modified

* `validate()` was removed

#### `models.AzureADPartnerClientAuthentication` was modified

* `validate()` was removed

#### `models.NumberGreaterThanOrEqualsAdvancedFilter` was modified

* `validate()` was removed

#### `models.HybridConnectionEventSubscriptionDestination` was modified

* `validate()` was removed

#### `models.NumberInRangeFilter` was modified

* `validate()` was removed

#### `models.IsNullOrUndefinedFilter` was modified

* `validate()` was removed

#### `models.InputSchemaMapping` was modified

* `validate()` was removed

#### `models.ChannelUpdateParameters` was modified

* `validate()` was removed

#### `models.StringNotContainsAdvancedFilter` was modified

* `validate()` was removed

#### `models.EventHubEventSubscriptionDestination` was modified

* `validate()` was removed

#### `models.IssuerCertificateInfo` was modified

* `validate()` was removed

#### `models.NamespaceRegenerateKeyRequest` was modified

* `validate()` was removed

#### `models.NumberLessThanOrEqualsAdvancedFilter` was modified

* `validate()` was removed

#### `models.NumberNotInRangeFilter` was modified

* `validate()` was removed

#### `models.ExtendedLocation` was modified

* `validate()` was removed

#### `models.JsonFieldWithDefault` was modified

* `validate()` was removed

#### `models.VerifiedPartner` was modified

* `java.util.UUID partnerRegistrationImmutableId()` -> `java.lang.String partnerRegistrationImmutableId()`

#### `models.Partner` was modified

* `java.util.UUID partnerRegistrationImmutableId()` -> `java.lang.String partnerRegistrationImmutableId()`
* `validate()` was removed
* `withPartnerRegistrationImmutableId(java.util.UUID)` was removed

#### `models.NumberInAdvancedFilter` was modified

* `validate()` was removed

#### `models.EventSubscriptionUpdateParameters` was modified

* `validate()` was removed

### Features Added

* `models.ConfidentialCompute` was added

* `models.PlatformCapabilities` was added

* `models.IpAddressType` was added

* `models.ConfidentialComputeMode` was added

* `models.AutoScaleConfiguration` was added

* `models.KeyEncryptionKeyIdentity` was added

* `models.KeyEncryption` was added

* `models.KeyEncryptionIdentityType` was added

* `models.CustomerManagedKeyEncryption` was added

* `models.KeyEncryptionKeyStatus` was added

* `models.UpdateAutoScaleConfiguration` was added

#### `models.SystemTopic` was modified

* `encryption()` was added
* `platformCapabilities()` was added

#### `models.PartnerDestination$Definition` was modified

* `withPartnerRegistrationImmutableId(java.lang.String)` was added

#### `models.PartnerTopic$Definition` was modified

* `withPartnerRegistrationImmutableId(java.lang.String)` was added

#### `models.Namespace` was modified

* `ipAddressType()` was added
* `autoScaleConfiguration()` was added

#### `models.Topic$Definition` was modified

* `withPlatformCapabilities(models.PlatformCapabilities)` was added
* `withEncryption(models.KeyEncryption)` was added

#### `models.PrivateEndpointConnection` was modified

* `systemData()` was added

#### `models.PartnerRegistration$Definition` was modified

* `withPartnerRegistrationImmutableId(java.lang.String)` was added

#### `models.EventType` was modified

* `systemData()` was added

#### `models.TlsVersion` was modified

* `ONE_THREE` was added

#### `models.WebhookPartnerDestinationInfo` was modified

* `resourceMoveChangeHistory()` was added

#### `models.Topic` was modified

* `encryption()` was added
* `platformCapabilities()` was added

#### `models.Namespace$Definition` was modified

* `withIpAddressType(models.IpAddressType)` was added
* `withAutoScaleConfiguration(models.AutoScaleConfiguration)` was added

#### `models.SystemTopic$Definition` was modified

* `withPlatformCapabilities(models.PlatformCapabilities)` was added
* `withEncryption(models.KeyEncryption)` was added

#### `models.Namespace$Update` was modified

* `withIpAddressType(models.IpAddressType)` was added
* `withAutoScaleConfiguration(models.UpdateAutoScaleConfiguration)` was added

#### `models.NamespaceUpdateParameters` was modified

* `autoScaleConfiguration()` was added
* `withIpAddressType(models.IpAddressType)` was added
* `ipAddressType()` was added
* `withAutoScaleConfiguration(models.UpdateAutoScaleConfiguration)` was added

#### `models.FederatedIdentityCredentialInfo` was modified

* `withFederatedClientId(java.lang.String)` was added

#### `models.TopicTypeInfo` was modified

* `systemData()` was added

#### `models.Partner` was modified

* `withPartnerRegistrationImmutableId(java.lang.String)` was added

#### `models.NetworkSecurityPerimeterConfiguration` was modified

* `systemData()` was added

## 1.3.0-beta.1 (2025-07-25)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2025-04-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.PartnerDestinationInfo` was added

* `models.PartnerUpdateDestinationInfo` was added

* `models.Sku` was added

* `models.NetworkSecurityPerimeterConfigurationIssueSeverity` was added

* `models.PartnerDestination$Definition` was added

* `models.ResourceSku` was added

* `models.ResourceKind` was added

* `models.PartnerClientAuthentication` was added

* `models.WebhookAuthenticationSettings` was added

* `models.PartnerEndpointType` was added

* `models.NetworkSecurityPerimeterConfigurationIssues` was added

* `models.PartnerDestinationProvisioningState` was added

* `models.CustomJwtAuthenticationManagedIdentityType` was added

* `models.PartnerDestinations` was added

* `models.PartnerDestination` was added

* `models.EncodedIssuerCertificateInfo` was added

* `models.CustomJwtAuthenticationSettings` was added

* `models.NetworkSecurityPerimeterConfigurationProfile` was added

* `models.NetworkSecurityPerimeterAssociationAccessMode` was added

* `models.ResourceMoveChangeHistory` was added

* `models.WebhookPartnerDestinationInfo` was added

* `models.PartnerDestination$Update` was added

* `models.NetworkSecurityPerimeterConfigurationList` was added

* `models.CustomJwtAuthenticationManagedIdentity` was added

* `models.CustomWebhookAuthenticationManagedIdentityType` was added

* `models.PartnerEventSubscriptionDestination` was added

* `models.ClientAuthenticationSettings` was added

* `models.ResourceAssociation` was added

* `models.PartnerDestinationUpdateParameters` was added

* `models.NetworkSecurityPerimeterConfigProvisioningState` was added

* `models.PartnerClientAuthenticationType` was added

* `models.PartnerDestinationActivationState` was added

* `models.AlternativeAuthenticationNameSource` was added

* `models.WebhookUpdatePartnerDestinationInfo` was added

* `models.CustomWebhookAuthenticationManagedIdentity` was added

* `models.NetworkSecurityPerimeterConfigurationIssueType` was added

* `models.NetworkSecurityPerimeterResourceType` was added

* `models.FederatedIdentityCredentialInfo` was added

* `models.NetworkSecurityPerimeterSubscription` was added

* `models.NetworkSecurityPerimeterProfileAccessRule` was added

* `models.NetworkSecurityPerimeterConfigurations` was added

* `models.NetworkSecurityPerimeterInfo` was added

* `models.AzureADPartnerClientAuthentication` was added

* `models.IssuerCertificateInfo` was added

* `models.PartnerDestination$UpdateStages` was added

* `models.ExtendedLocation` was added

* `models.PartnerDestination$DefinitionStages` was added

* `models.NetworkSecurityPerimeterProfileAccessRuleDirection` was added

* `models.NetworkSecurityPerimeterConfiguration` was added

* `models.PartnerDestinationsListResult` was added

#### `models.Subscription$Definition` was modified

* `withTags(java.util.Map)` was added

#### `models.Channel` was modified

* `partnerDestinationInfo()` was added

#### `models.UpdateTopicSpacesConfigurationInfo` was modified

* `clientAuthentication()` was added
* `withClientAuthentication(models.ClientAuthenticationSettings)` was added

#### `models.TopicUpdateParameters` was modified

* `sku()` was added
* `withSku(models.ResourceSku)` was added

#### `models.Domain$Update` was modified

* `withSku(models.ResourceSku)` was added

#### `models.Topic$Definition` was modified

* `withKind(models.ResourceKind)` was added
* `withSku(models.ResourceSku)` was added
* `withExtendedLocation(models.ExtendedLocation)` was added

#### `models.DomainUpdateParameters` was modified

* `withSku(models.ResourceSku)` was added
* `sku()` was added

#### `models.Topic$Update` was modified

* `withSku(models.ResourceSku)` was added

#### `models.TopicSpacesConfiguration` was modified

* `withClientAuthentication(models.ClientAuthenticationSettings)` was added
* `clientAuthentication()` was added

#### `models.Domain` was modified

* `sku()` was added

#### `models.Channel$Update` was modified

* `withPartnerDestinationInfo(models.PartnerDestinationInfo)` was added

#### `EventGridManager` was modified

* `partnerDestinations()` was added
* `networkSecurityPerimeterConfigurations()` was added

#### `models.Subscription$Update` was modified

* `withTags(java.util.Map)` was added

#### `models.EventSubscriptionIdentity` was modified

* `withFederatedIdentityCredentialInfo(models.FederatedIdentityCredentialInfo)` was added
* `federatedIdentityCredentialInfo()` was added

#### `models.Topic` was modified

* `kind()` was added
* `extendedLocation()` was added
* `sku()` was added

#### `models.Subscription` was modified

* `tags()` was added

#### `models.Channel$Definition` was modified

* `withPartnerDestinationInfo(models.PartnerDestinationInfo)` was added

#### `models.SubscriptionUpdateParameters` was modified

* `tags()` was added
* `withTags(java.util.Map)` was added

#### `models.ChannelUpdateParameters` was modified

* `partnerDestinationInfo()` was added
* `withPartnerDestinationInfo(models.PartnerUpdateDestinationInfo)` was added

#### `models.Domain$Definition` was modified

* `withSku(models.ResourceSku)` was added

#### `models.VerifiedPartner` was modified

* `partnerDestinationDetails()` was added

## 1.2.0 (2025-03-24)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2025-02. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### Serialization/Deserialization change

- `Jackson` is removed from dependency and no longer supported.

##### Migration Guide

If you are using `Jackson`/`ObjectMapper` for manual serialization/deserialization, configure your `ObjectMapper` for backward compatibility:
```java
objectMapper.registerModule(com.azure.core.serializer.json.jackson.JacksonJsonProvider.getJsonSerializableDatabindModule());
```

#### `models.TopicTypePropertiesSupportedScopesForSourceItem` was removed

### Features Added

* `models.PermissionBinding$DefinitionStages` was added

* `models.CaCertificates` was added

* `models.Subscription$Definition` was added

* `models.Namespace$UpdateStages` was added

* `models.SkuName` was added

* `models.DeliveryMode` was added

* `models.Channels` was added

* `models.PartnerNamespaceSharedAccessKeys` was added

* `models.StringEndsWithFilter` was added

* `models.Namespaces` was added

* `models.InlineEventProperties` was added

* `models.Channel` was added

* `models.PartnerNamespace` was added

* `models.PartnerConfiguration` was added

* `models.Channel$UpdateStages` was added

* `models.PartnerRegistration$UpdateStages` was added

* `models.BoolEqualsFilter` was added

* `models.UpdateTopicSpacesConfigurationInfo` was added

* `models.DeliveryConfiguration` was added

* `models.PartnerConfigurationUpdateParameters` was added

* `models.TopicSpace$Update` was added

* `models.CaCertificateProvisioningState` was added

* `models.MonitorAlertSeverity` was added

* `models.PermissionBinding$UpdateStages` was added

* `models.UpdateTopicsConfigurationInfo` was added

* `models.StringNotEndsWithFilter` was added

* `models.PermissionType` was added

* `models.FilterOperatorType` was added

* `models.PermissionBindingProvisioningState` was added

* `models.NumberLessThanFilter` was added

* `models.StringNotBeginsWithFilter` was added

* `models.PartnerTopic$Definition` was added

* `models.DataResidencyBoundary` was added

* `models.StringContainsFilter` was added

* `models.Filter` was added

* `models.SubscriptionsListResult` was added

* `models.NamespaceTopicsListResult` was added

* `models.NamespaceTopic$Update` was added

* `models.StringNotInFilter` was added

* `models.CaCertificate$Definition` was added

* `models.CaCertificate$DefinitionStages` was added

* `models.TopicSpaces` was added

* `models.Namespace` was added

* `models.ClientCertificateAuthentication` was added

* `models.Client$Update` was added

* `models.RoutingEnrichments` was added

* `models.ClientGroups` was added

* `models.NamespaceTopics` was added

* `models.NamespaceTopicEventSubscriptions` was added

* `models.NumberNotInFilter` was added

* `models.TopicsConfiguration` was added

* `models.PartnerConfigurations` was added

* `models.PartnerRegistration$Definition` was added

* `models.StringBeginsWithFilter` was added

* `models.VerifiedPartners` was added

* `models.TopicSpace` was added

* `models.NamespaceSharedAccessKeys` was added

* `models.PartnerTopicActivationState` was added

* `models.TopicSpacesListResult` was added

* `models.ClientGroup` was added

* `models.PartnerRegistrationProvisioningState` was added

* `models.TopicSpace$Definition` was added

* `models.StringInFilter` was added

* `models.CaCertificate$Update` was added

* `models.TopicSpacesConfiguration` was added

* `models.DomainEventSubscriptions` was added

* `models.PartnerTopics` was added

* `models.ChannelProvisioningState` was added

* `models.NamespaceSku` was added

* `models.ChannelsListResult` was added

* `models.DeliverySchema` was added

* `models.NumberInFilter` was added

* `models.CaCertificate` was added

* `models.PartnerRegistration` was added

* `models.TopicSpaceProvisioningState` was added

* `models.PartnerTopicRoutingMode` was added

* `models.ClientGroupProvisioningState` was added

* `models.TlsVersion` was added

* `models.NumberLessThanOrEqualsFilter` was added

* `models.PartnerTopicInfo` was added

* `models.PartnerNamespace$DefinitionStages` was added

* `models.Channel$Update` was added

* `models.CaCertificatesListResult` was added

* `models.StaticStringRoutingEnrichment` was added

* `models.PartnerTopicProvisioningState` was added

* `models.CustomDomainConfiguration` was added

* `models.StringNotContainsFilter` was added

* `models.PartnerTopic` was added

* `models.EventDefinitionKind` was added

* `models.PartnerNamespace$Definition` was added

* `models.EventInputSchema` was added

* `models.PartnerNamespaceRegenerateKeyRequest` was added

* `models.NamespaceTopicProvisioningState` was added

* `models.PartnerAuthorization` was added

* `models.StaticRoutingEnrichmentType` was added

* `models.VerifiedPartnersListResult` was added

* `models.PartnerConfigurationProvisioningState` was added

* `models.Subscription$Update` was added

* `models.CaCertificate$UpdateStages` was added

* `models.NamespaceTopic$Definition` was added

* `models.NumberGreaterThanOrEqualsFilter` was added

* `models.Clients` was added

* `models.Subscription$DefinitionStages` was added

* `models.CustomDomainValidationState` was added

* `models.NamespacesListResult` was added

* `models.PartnerNamespaces` was added

* `models.TopicEventSubscriptions` was added

* `models.DynamicRoutingEnrichment` was added

* `models.Client` was added

* `models.DomainTopicEventSubscriptions` was added

* `models.TopicSpace$DefinitionStages` was added

* `models.PermissionBindings` was added

* `models.PartnerConfigurationsListResult` was added

* `models.PartnerUpdateTopicInfo` was added

* `models.PermissionBinding` was added

* `models.NamespaceTopic` was added

* `models.IsNotNullFilter` was added

* `models.Namespace$Definition` was added

* `models.ClientState` was added

* `models.QueueInfo` was added

* `models.PartnerRegistration$Update` was added

* `models.PartnerTopicUpdateParameters` was added

* `models.PushInfo` was added

* `models.ClientProvisioningState` was added

* `models.PartnerDetails` was added

* `models.FiltersConfiguration` was added

* `models.ClientGroup$UpdateStages` was added

* `models.PermissionBinding$Update` was added

* `models.RoutingIdentityType` was added

* `models.CustomDomainOwnershipValidationResult` was added

* `models.SubscriptionFullUrl` was added

* `models.Namespace$Update` was added

* `models.PartnerRegistration$DefinitionStages` was added

* `models.Namespace$DefinitionStages` was added

* `models.PublisherType` was added

* `models.SubscriptionProvisioningState` was added

* `models.PartnerTopicEventSubscriptions` was added

* `models.NamespaceUpdateParameters` was added

* `models.PartnerNamespace$Update` was added

* `models.NumberGreaterThanFilter` was added

* `models.NamespaceProvisioningState` was added

* `models.TopicTypeAdditionalEnforcedPermission` was added

* `models.PermissionBindingsListResult` was added

* `models.ClientCertificateValidationScheme` was added

* `models.ClientsListResult` was added

* `models.MonitorAlertEventSubscriptionDestination` was added

* `models.PartnerTopic$Update` was added

* `models.EventTypeInfo` was added

* `models.Subscription` was added

* `models.PartnerNamespacesListResult` was added

* `models.TopicSpace$UpdateStages` was added

* `models.ClientGroupsListResult` was added

* `models.Client$UpdateStages` was added

* `models.NamespaceTopic$DefinitionStages` was added

* `models.Client$DefinitionStages` was added

* `models.Client$Definition` was added

* `models.RoutingIdentityInfo` was added

* `models.PartnerTopic$DefinitionStages` was added

* `models.ReadinessState` was added

* `models.NamespaceTopicEventSubscriptionDestination` was added

* `models.ClientGroup$Update` was added

* `models.PartnerNamespaceUpdateParameters` was added

* `models.Channel$Definition` was added

* `models.TopicSpacesConfigurationState` was added

* `models.PartnerTopic$UpdateStages` was added

* `models.ClientGroup$Definition` was added

* `models.SubscriptionUpdateParameters` was added

* `models.NamespaceTopic$UpdateStages` was added

* `models.NamespaceTopicUpdateParameters` was added

* `models.PartnerRegistrationsListResult` was added

* `models.PartnerRegistrationUpdateParameters` was added

* `models.Channel$DefinitionStages` was added

* `models.VerifiedPartnerProvisioningState` was added

* `models.CustomDomainIdentity` was added

* `models.TopicTypeSourceScope` was added

* `models.StaticRoutingEnrichment` was added

* `models.CustomDomainIdentityType` was added

* `models.NumberInRangeFilter` was added

* `models.IsNullOrUndefinedFilter` was added

* `models.Subscription$UpdateStages` was added

* `models.ChannelType` was added

* `models.ChannelUpdateParameters` was added

* `models.PermissionBinding$Definition` was added

* `models.NamespaceRegenerateKeyRequest` was added

* `models.PartnerNamespaceProvisioningState` was added

* `models.PartnerTopicsListResult` was added

* `models.NumberNotInRangeFilter` was added

* `models.PartnerRegistrations` was added

* `models.VerifiedPartner` was added

* `models.PartnerNamespace$UpdateStages` was added

* `models.Partner` was added

* `models.ClientGroup$DefinitionStages` was added

#### `models.SystemTopic` was modified

* `resourceGroupName()` was added

#### `models.StringNotBeginsWithAdvancedFilter` was modified

* `operatorType()` was added

#### `models.WebhookEventSubscriptionDestination` was modified

* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added
* `endpointType()` was added
* `minimumTlsVersionAllowed()` was added

#### `models.StringEndsWithAdvancedFilter` was modified

* `operatorType()` was added

#### `models.NumberInRangeAdvancedFilter` was modified

* `operatorType()` was added

#### `models.IsNotNullAdvancedFilter` was modified

* `operatorType()` was added

#### `models.ServiceBusQueueEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.TopicUpdateParameters` was modified

* `dataResidencyBoundary()` was added
* `withEventTypeInfo(models.EventTypeInfo)` was added
* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added
* `eventTypeInfo()` was added
* `minimumTlsVersionAllowed()` was added

#### `models.IsNullOrUndefinedAdvancedFilter` was modified

* `operatorType()` was added

#### `models.Domain$Update` was modified

* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added
* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added
* `withEventTypeInfo(models.EventTypeInfo)` was added

#### `models.Topic$Definition` was modified

* `withEventTypeInfo(models.EventTypeInfo)` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added
* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added

#### `models.StringBeginsWithAdvancedFilter` was modified

* `operatorType()` was added

#### `models.DeliveryAttributeMapping` was modified

* `type()` was added

#### `models.DomainUpdateParameters` was modified

* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added
* `withEventTypeInfo(models.EventTypeInfo)` was added
* `dataResidencyBoundary()` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added
* `eventTypeInfo()` was added
* `minimumTlsVersionAllowed()` was added

#### `models.StringNotEndsWithAdvancedFilter` was modified

* `operatorType()` was added

#### `models.NumberGreaterThanAdvancedFilter` was modified

* `operatorType()` was added

#### `models.BoolEqualsAdvancedFilter` was modified

* `operatorType()` was added

#### `models.StringNotInAdvancedFilter` was modified

* `operatorType()` was added

#### `models.Topic$Update` was modified

* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added
* `withEventTypeInfo(models.EventTypeInfo)` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added

#### `models.NumberLessThanAdvancedFilter` was modified

* `operatorType()` was added

#### `models.StaticDeliveryAttributeMapping` was modified

* `type()` was added

#### `models.EventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.AzureFunctionEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.Domain` was modified

* `minimumTlsVersionAllowed()` was added
* `resourceGroupName()` was added
* `dataResidencyBoundary()` was added
* `eventTypeInfo()` was added

#### `models.DeadLetterDestination` was modified

* `endpointType()` was added

#### `models.DynamicDeliveryAttributeMapping` was modified

* `type()` was added

#### `models.StorageBlobDeadLetterDestination` was modified

* `endpointType()` was added

#### `EventGridManager` was modified

* `domainTopicEventSubscriptions()` was added
* `namespaces()` was added
* `topicEventSubscriptions()` was added
* `partnerNamespaces()` was added
* `partnerConfigurations()` was added
* `channels()` was added
* `topicSpaces()` was added
* `caCertificates()` was added
* `clients()` was added
* `verifiedPartners()` was added
* `namespaceTopicEventSubscriptions()` was added
* `namespaceTopics()` was added
* `partnerRegistrations()` was added
* `partnerTopics()` was added
* `authenticate(com.azure.core.http.HttpPipeline,com.azure.core.management.profile.AzureProfile)` was added
* `partnerTopicEventSubscriptions()` was added
* `permissionBindings()` was added
* `domainEventSubscriptions()` was added
* `clientGroups()` was added

#### `models.JsonInputSchemaMapping` was modified

* `inputSchemaMappingType()` was added

#### `models.Topic` was modified

* `dataResidencyBoundary()` was added
* `resourceGroupName()` was added
* `minimumTlsVersionAllowed()` was added
* `eventTypeInfo()` was added

#### `models.StorageQueueEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.StringInAdvancedFilter` was modified

* `operatorType()` was added

#### `models.StringContainsAdvancedFilter` was modified

* `operatorType()` was added

#### `models.NumberNotInRangeAdvancedFilter` was modified

* `operatorType()` was added

#### `models.NumberNotInAdvancedFilter` was modified

* `operatorType()` was added

#### `models.ServiceBusTopicEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.AdvancedFilter` was modified

* `operatorType()` was added

#### `models.Operation` was modified

* `isDataAction()` was added

#### `models.NumberGreaterThanOrEqualsAdvancedFilter` was modified

* `operatorType()` was added

#### `models.HybridConnectionEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.InputSchemaMapping` was modified

* `inputSchemaMappingType()` was added

#### `models.TopicTypeInfo` was modified

* `additionalEnforcedPermissions()` was added
* `areRegionalAndGlobalSourcesSupported()` was added

#### `models.StringNotContainsAdvancedFilter` was modified

* `operatorType()` was added

#### `models.EventHubEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.TopicTypesListResult` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.NumberLessThanOrEqualsAdvancedFilter` was modified

* `operatorType()` was added

#### `models.Domain$Definition` was modified

* `withEventTypeInfo(models.EventTypeInfo)` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added
* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added

#### `EventGridManager$Configurable` was modified

* `withRetryOptions(com.azure.core.http.policy.RetryOptions)` was added

#### `models.NumberInAdvancedFilter` was modified

* `operatorType()` was added

## 1.2.0-beta.7 (2024-12-04)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2024-06-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### Serialization/Deserialization change

- `Jackson` is removed from dependency and no longer supported.

##### Migration Guide

If you are using `Jackson`/`ObjectMapper` for manual serialization/deserialization, configure your `ObjectMapper` for backward compatibility:
```java
objectMapper.registerModule(com.azure.core.serializer.json.jackson.JacksonJsonProvider.getJsonSerializableDatabindModule());
```

## 1.2.0-beta.6 (2024-04-28)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2024-06-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.UpdateTopicsConfigurationInfo` was added

* `models.CustomJwtAuthenticationManagedIdentityType` was added

* `models.CustomJwtAuthenticationSettings` was added

* `models.CustomDomainConfiguration` was added

* `models.CustomDomainValidationState` was added

* `models.CustomJwtAuthenticationManagedIdentity` was added

* `models.CustomDomainOwnershipValidationResult` was added

* `models.SubscriptionFullUrl` was added

* `models.NetworkSecurityPerimeterSubscription` was added

* `models.CustomDomainIdentity` was added

* `models.CustomDomainIdentityType` was added

* `models.IssuerCertificateInfo` was added

#### `models.PartnerDestinationInfo` was modified

* `endpointType()` was added

#### `models.PartnerUpdateDestinationInfo` was modified

* `endpointType()` was added

#### `models.Subscription$Definition` was modified

* `withExpirationTimeUtc(java.time.OffsetDateTime)` was added

#### `models.StringNotBeginsWithAdvancedFilter` was modified

* `operatorType()` was added

#### `models.StringEndsWithFilter` was modified

* `operatorType()` was added

#### `models.Namespaces` was modified

* `validateCustomDomainOwnership(java.lang.String,java.lang.String)` was added
* `validateCustomDomainOwnership(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `models.WebhookEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.StringEndsWithAdvancedFilter` was modified

* `operatorType()` was added

#### `models.NumberInRangeAdvancedFilter` was modified

* `operatorType()` was added

#### `models.IsNotNullAdvancedFilter` was modified

* `operatorType()` was added

#### `models.BoolEqualsFilter` was modified

* `operatorType()` was added

#### `models.UpdateTopicSpacesConfigurationInfo` was modified

* `withCustomDomains(java.util.List)` was added
* `customDomains()` was added

#### `models.StringNotEndsWithFilter` was modified

* `operatorType()` was added

#### `models.ServiceBusQueueEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.IsNullOrUndefinedAdvancedFilter` was modified

* `operatorType()` was added

#### `models.NumberLessThanFilter` was modified

* `operatorType()` was added

#### `models.StringNotBeginsWithFilter` was modified

* `operatorType()` was added

#### `models.StringContainsFilter` was modified

* `operatorType()` was added

#### `models.Filter` was modified

* `operatorType()` was added

#### `models.StringNotInFilter` was modified

* `operatorType()` was added

#### `models.PartnerClientAuthentication` was modified

* `clientAuthenticationType()` was added

#### `models.Namespace` was modified

* `validateCustomDomainOwnership()` was added
* `validateCustomDomainOwnership(com.azure.core.util.Context)` was added

#### `models.NamespaceTopicEventSubscriptions` was modified

* `getFullUrl(java.lang.String,java.lang.String,java.lang.String,java.lang.String)` was added
* `getFullUrlWithResponse(java.lang.String,java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `models.NumberNotInFilter` was modified

* `operatorType()` was added

#### `models.StringBeginsWithAdvancedFilter` was modified

* `operatorType()` was added

#### `models.TopicsConfiguration` was modified

* `customDomains()` was added
* `withCustomDomains(java.util.List)` was added

#### `models.DeliveryAttributeMapping` was modified

* `type()` was added

#### `models.StringNotEndsWithAdvancedFilter` was modified

* `operatorType()` was added

#### `models.NumberGreaterThanAdvancedFilter` was modified

* `operatorType()` was added

#### `models.StringBeginsWithFilter` was modified

* `operatorType()` was added

#### `models.BoolEqualsAdvancedFilter` was modified

* `operatorType()` was added

#### `models.StringNotInAdvancedFilter` was modified

* `operatorType()` was added

#### `models.NumberLessThanAdvancedFilter` was modified

* `operatorType()` was added

#### `models.StringInFilter` was modified

* `operatorType()` was added

#### `models.TopicSpacesConfiguration` was modified

* `customDomains()` was added
* `withCustomDomains(java.util.List)` was added

#### `models.StaticDeliveryAttributeMapping` was modified

* `type()` was added

#### `models.EventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.AzureFunctionEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.DeadLetterDestination` was modified

* `endpointType()` was added

#### `models.DynamicDeliveryAttributeMapping` was modified

* `type()` was added

#### `models.NumberInFilter` was modified

* `operatorType()` was added

#### `models.StorageBlobDeadLetterDestination` was modified

* `endpointType()` was added

#### `models.NumberLessThanOrEqualsFilter` was modified

* `operatorType()` was added

#### `models.StaticStringRoutingEnrichment` was modified

* `valueType()` was added

#### `models.StringNotContainsFilter` was modified

* `operatorType()` was added

#### `models.WebhookPartnerDestinationInfo` was modified

* `endpointType()` was added

#### `models.Subscription$Update` was modified

* `withExpirationTimeUtc(java.time.OffsetDateTime)` was added

#### `models.NumberGreaterThanOrEqualsFilter` was modified

* `operatorType()` was added

#### `models.JsonInputSchemaMapping` was modified

* `inputSchemaMappingType()` was added

#### `models.PartnerEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.StorageQueueEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.IsNotNullFilter` was modified

* `operatorType()` was added

#### `models.StringInAdvancedFilter` was modified

* `operatorType()` was added

#### `models.ClientAuthenticationSettings` was modified

* `withCustomJwtAuthentication(models.CustomJwtAuthenticationSettings)` was added
* `customJwtAuthentication()` was added

#### `models.PushInfo` was modified

* `withDestination(models.EventSubscriptionDestination)` was added
* `destination()` was added

#### `models.StringContainsAdvancedFilter` was modified

* `operatorType()` was added

#### `models.Namespace$Update` was modified

* `withTopicsConfiguration(models.UpdateTopicsConfigurationInfo)` was added

#### `models.NumberNotInRangeAdvancedFilter` was modified

* `operatorType()` was added

#### `models.NamespaceUpdateParameters` was modified

* `topicsConfiguration()` was added
* `withTopicsConfiguration(models.UpdateTopicsConfigurationInfo)` was added

#### `models.NumberGreaterThanFilter` was modified

* `operatorType()` was added

#### `models.NumberNotInAdvancedFilter` was modified

* `operatorType()` was added

#### `models.MonitorAlertEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.Subscription` was modified

* `getFullUrl()` was added
* `getFullUrlWithResponse(com.azure.core.util.Context)` was added
* `expirationTimeUtc()` was added

#### `models.ServiceBusTopicEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.WebhookUpdatePartnerDestinationInfo` was modified

* `endpointType()` was added

#### `models.NamespaceTopicEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.AdvancedFilter` was modified

* `operatorType()` was added

#### `models.SubscriptionUpdateParameters` was modified

* `expirationTimeUtc()` was added
* `withExpirationTimeUtc(java.time.OffsetDateTime)` was added

#### `models.StaticRoutingEnrichment` was modified

* `valueType()` was added

#### `models.AzureADPartnerClientAuthentication` was modified

* `clientAuthenticationType()` was added

#### `models.NumberGreaterThanOrEqualsAdvancedFilter` was modified

* `operatorType()` was added

#### `models.HybridConnectionEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.NumberInRangeFilter` was modified

* `operatorType()` was added

#### `models.IsNullOrUndefinedFilter` was modified

* `operatorType()` was added

#### `models.InputSchemaMapping` was modified

* `inputSchemaMappingType()` was added

#### `models.StringNotContainsAdvancedFilter` was modified

* `operatorType()` was added

#### `models.EventHubEventSubscriptionDestination` was modified

* `endpointType()` was added

#### `models.NumberLessThanOrEqualsAdvancedFilter` was modified

* `operatorType()` was added

#### `models.NumberNotInRangeFilter` was modified

* `operatorType()` was added

#### `models.NumberInAdvancedFilter` was modified

* `operatorType()` was added

## 1.2.0-beta.5 (2023-11-16)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2023-12-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

* `models.ClientAuthentication` was removed

* `models.ClientCertificateThumbprint` was removed

* `models.ClientCertificateSubjectDistinguishedName` was removed

#### `models.Client$Update` was modified

* `withAuthentication(models.ClientAuthentication)` was removed

#### `models.Client` was modified

* `authentication()` was removed

#### `models.Client$Definition` was modified

* `withAuthentication(models.ClientAuthentication)` was removed

#### `models.StaticRoutingEnrichment` was modified

* `withValueType(models.StaticRoutingEnrichmentType)` was removed
* `valueType()` was removed

### Features Added

* `models.NetworkSecurityPerimeterConfigurationIssueSeverity` was added

* `models.MonitorAlertSeverity` was added

* `models.NetworkSecurityPerimeterConfigurationIssues` was added

* `models.NetworkSecurityPerimeterConfigurationProfile` was added

* `models.NetworkSecurityPerimeterAssociationAccessMode` was added

* `models.StaticStringRoutingEnrichment` was added

* `models.NetworkSecurityPerimeterConfigurationList` was added

* `models.PushInfo` was added

* `models.ResourceAssociation` was added

* `models.NetworkSecurityPerimeterConfigProvisioningState` was added

* `models.TopicTypeAdditionalEnforcedPermission` was added

* `models.MonitorAlertEventSubscriptionDestination` was added

* `models.NamespaceTopicEventSubscriptionDestination` was added

* `models.NetworkSecurityPerimeterConfigurationIssueType` was added

* `models.NetworkSecurityPerimeterResourceType` was added

* `models.NetworkSecurityPerimeterProfileAccessRule` was added

* `models.NetworkSecurityPerimeterConfigurations` was added

* `models.NetworkSecurityPerimeterInfo` was added

* `models.NetworkSecurityPerimeterProfileAccessRuleDirection` was added

* `models.NetworkSecurityPerimeterConfiguration` was added

#### `models.DeliveryConfiguration` was modified

* `push()` was added
* `withPush(models.PushInfo)` was added

#### `models.NamespaceTopicEventSubscriptions` was modified

* `getDeliveryAttributesWithResponse(java.lang.String,java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `getDeliveryAttributes(java.lang.String,java.lang.String,java.lang.String,java.lang.String)` was added

#### `EventGridManager` was modified

* `networkSecurityPerimeterConfigurations()` was added

#### `models.Subscription` was modified

* `getDeliveryAttributes()` was added
* `getDeliveryAttributesWithResponse(com.azure.core.util.Context)` was added

#### `models.TopicTypeInfo` was modified

* `additionalEnforcedPermissions()` was added

## 1.2.0-beta.4 (2023-05-19)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2023-06-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.PermissionBinding$DefinitionStages` was added

* `models.PartnerDestinationInfo` was added

* `models.PartnerUpdateDestinationInfo` was added

* `models.CaCertificates` was added

* `models.Subscription$Definition` was added

* `models.Namespace$UpdateStages` was added

* `models.SkuName` was added

* `models.DeliveryMode` was added

* `models.StringEndsWithFilter` was added

* `models.Namespaces` was added

* `models.Sku` was added

* `models.BoolEqualsFilter` was added

* `models.UpdateTopicSpacesConfigurationInfo` was added

* `models.DeliveryConfiguration` was added

* `models.TopicSpace$Update` was added

* `models.CaCertificateProvisioningState` was added

* `models.PermissionBinding$UpdateStages` was added

* `models.ClientAuthentication` was added

* `models.StringNotEndsWithFilter` was added

* `models.PermissionType` was added

* `models.FilterOperatorType` was added

* `models.PermissionBindingProvisioningState` was added

* `models.NumberLessThanFilter` was added

* `models.StringNotBeginsWithFilter` was added

* `models.PartnerDestination$Definition` was added

* `models.StringContainsFilter` was added

* `models.Filter` was added

* `models.ResourceSku` was added

* `models.SubscriptionsListResult` was added

* `models.ResourceKind` was added

* `models.NamespaceTopicsListResult` was added

* `models.NamespaceTopic$Update` was added

* `models.StringNotInFilter` was added

* `models.PartnerClientAuthentication` was added

* `models.CaCertificate$Definition` was added

* `models.CaCertificate$DefinitionStages` was added

* `models.TopicSpaces` was added

* `models.Namespace` was added

* `models.ClientCertificateAuthentication` was added

* `models.Client$Update` was added

* `models.RoutingEnrichments` was added

* `models.ClientGroups` was added

* `models.NamespaceTopics` was added

* `models.ClientCertificateThumbprint` was added

* `models.NamespaceTopicEventSubscriptions` was added

* `models.NumberNotInFilter` was added

* `models.PartnerEndpointType` was added

* `models.TopicsConfiguration` was added

* `models.StringBeginsWithFilter` was added

* `models.TopicSpace` was added

* `models.NamespaceSharedAccessKeys` was added

* `models.PartnerDestinationProvisioningState` was added

* `models.TopicSpacesListResult` was added

* `models.ClientGroup` was added

* `models.TopicSpace$Definition` was added

* `models.StringInFilter` was added

* `models.CaCertificate$Update` was added

* `models.TopicSpacesConfiguration` was added

* `models.NamespaceSku` was added

* `models.PartnerDestinations` was added

* `models.PartnerDestination` was added

* `models.DeliverySchema` was added

* `models.NumberInFilter` was added

* `models.CaCertificate` was added

* `models.TopicSpaceProvisioningState` was added

* `models.ClientGroupProvisioningState` was added

* `models.TlsVersion` was added

* `models.NumberLessThanOrEqualsFilter` was added

* `models.CaCertificatesListResult` was added

* `models.ResourceMoveChangeHistory` was added

* `models.StringNotContainsFilter` was added

* `models.WebhookPartnerDestinationInfo` was added

* `models.EventInputSchema` was added

* `models.NamespaceTopicProvisioningState` was added

* `models.PartnerDestination$Update` was added

* `models.StaticRoutingEnrichmentType` was added

* `models.Subscription$Update` was added

* `models.CaCertificate$UpdateStages` was added

* `models.NamespaceTopic$Definition` was added

* `models.NumberGreaterThanOrEqualsFilter` was added

* `models.Clients` was added

* `models.Subscription$DefinitionStages` was added

* `models.NamespacesListResult` was added

* `models.DynamicRoutingEnrichment` was added

* `models.Client` was added

* `models.TopicSpace$DefinitionStages` was added

* `models.PermissionBindings` was added

* `models.PermissionBinding` was added

* `models.NamespaceTopic` was added

* `models.PartnerEventSubscriptionDestination` was added

* `models.IsNotNullFilter` was added

* `models.Namespace$Definition` was added

* `models.ClientAuthenticationSettings` was added

* `models.ClientState` was added

* `models.QueueInfo` was added

* `models.ClientProvisioningState` was added

* `models.PartnerDestinationUpdateParameters` was added

* `models.FiltersConfiguration` was added

* `models.ClientGroup$UpdateStages` was added

* `models.PermissionBinding$Update` was added

* `models.RoutingIdentityType` was added

* `models.Namespace$Update` was added

* `models.Namespace$DefinitionStages` was added

* `models.PublisherType` was added

* `models.SubscriptionProvisioningState` was added

* `models.PartnerClientAuthenticationType` was added

* `models.NamespaceUpdateParameters` was added

* `models.NumberGreaterThanFilter` was added

* `models.NamespaceProvisioningState` was added

* `models.PermissionBindingsListResult` was added

* `models.ClientCertificateValidationScheme` was added

* `models.ClientsListResult` was added

* `models.PartnerDestinationActivationState` was added

* `models.ClientCertificateSubjectDistinguishedName` was added

* `models.Subscription` was added

* `models.AlternativeAuthenticationNameSource` was added

* `models.TopicSpace$UpdateStages` was added

* `models.ClientGroupsListResult` was added

* `models.Client$UpdateStages` was added

* `models.NamespaceTopic$DefinitionStages` was added

* `models.WebhookUpdatePartnerDestinationInfo` was added

* `models.Client$DefinitionStages` was added

* `models.Client$Definition` was added

* `models.RoutingIdentityInfo` was added

* `models.ClientGroup$Update` was added

* `models.TopicSpacesConfigurationState` was added

* `models.ClientGroup$Definition` was added

* `models.SubscriptionUpdateParameters` was added

* `models.NamespaceTopic$UpdateStages` was added

* `models.NamespaceTopicUpdateParameters` was added

* `models.StaticRoutingEnrichment` was added

* `models.AzureADPartnerClientAuthentication` was added

* `models.NumberInRangeFilter` was added

* `models.IsNullOrUndefinedFilter` was added

* `models.Subscription$UpdateStages` was added

* `models.PermissionBinding$Definition` was added

* `models.NamespaceRegenerateKeyRequest` was added

* `models.PartnerDestination$UpdateStages` was added

* `models.NumberNotInRangeFilter` was added

* `models.ExtendedLocation` was added

* `models.PartnerDestination$DefinitionStages` was added

* `models.PartnerDestinationsListResult` was added

* `models.ClientGroup$DefinitionStages` was added

#### `models.Channel` was modified

* `partnerDestinationInfo()` was added

#### `models.WebhookEventSubscriptionDestination` was modified

* `minimumTlsVersionAllowed()` was added
* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added

#### `models.PartnerNamespace` was modified

* `minimumTlsVersionAllowed()` was added

#### `models.TopicUpdateParameters` was modified

* `withEventTypeInfo(models.EventTypeInfo)` was added
* `eventTypeInfo()` was added
* `minimumTlsVersionAllowed()` was added
* `withSku(models.ResourceSku)` was added
* `sku()` was added
* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added

#### `models.Domain$Update` was modified

* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added
* `withEventTypeInfo(models.EventTypeInfo)` was added
* `withSku(models.ResourceSku)` was added

#### `models.Topic$Definition` was modified

* `withSku(models.ResourceSku)` was added
* `withEventTypeInfo(models.EventTypeInfo)` was added
* `withKind(models.ResourceKind)` was added
* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added
* `withExtendedLocation(models.ExtendedLocation)` was added

#### `models.DomainUpdateParameters` was modified

* `eventTypeInfo()` was added
* `withSku(models.ResourceSku)` was added
* `withEventTypeInfo(models.EventTypeInfo)` was added
* `minimumTlsVersionAllowed()` was added
* `sku()` was added
* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added

#### `models.Topic$Update` was modified

* `withEventTypeInfo(models.EventTypeInfo)` was added
* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added
* `withSku(models.ResourceSku)` was added

#### `models.Domain` was modified

* `sku()` was added
* `eventTypeInfo()` was added
* `minimumTlsVersionAllowed()` was added

#### `models.Channel$Update` was modified

* `withPartnerDestinationInfo(models.PartnerDestinationInfo)` was added

#### `EventGridManager` was modified

* `permissionBindings()` was added
* `topicSpaces()` was added
* `namespaces()` was added
* `namespaceTopics()` was added
* `namespaceTopicEventSubscriptions()` was added
* `caCertificates()` was added
* `clients()` was added
* `clientGroups()` was added
* `partnerDestinations()` was added

#### `models.PartnerNamespace$Definition` was modified

* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added

#### `models.Topic` was modified

* `extendedLocation()` was added
* `eventTypeInfo()` was added
* `kind()` was added
* `minimumTlsVersionAllowed()` was added
* `sku()` was added

#### `models.PartnerNamespace$Update` was modified

* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added

#### `models.PartnerNamespaceUpdateParameters` was modified

* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added
* `minimumTlsVersionAllowed()` was added

#### `models.Channel$Definition` was modified

* `withPartnerDestinationInfo(models.PartnerDestinationInfo)` was added

#### `models.ChannelUpdateParameters` was modified

* `partnerDestinationInfo()` was added
* `withPartnerDestinationInfo(models.PartnerUpdateDestinationInfo)` was added

#### `models.TopicTypeInfo` was modified

* `areRegionalAndGlobalSourcesSupported()` was added

#### `models.Domain$Definition` was modified

* `withMinimumTlsVersionAllowed(models.TlsVersion)` was added
* `withEventTypeInfo(models.EventTypeInfo)` was added
* `withSku(models.ResourceSku)` was added

#### `models.VerifiedPartner` was modified

* `partnerDestinationDetails()` was added

## 1.2.0-beta.3 (2022-07-06)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2022-06. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

* `models.PartnerDestinationInfo` was removed

* `models.PartnerUpdateDestinationInfo` was removed

* `models.EventChannel` was removed

* `models.Sku` was removed

* `models.PartnerDestination$Definition` was removed

* `models.ResourceSku` was removed

* `models.ResourceKind` was removed

* `models.PartnerClientAuthentication` was removed

* `models.EventChannelSource` was removed

* `models.PartnerEndpointType` was removed

* `models.ParentType` was removed

* `models.PartnerDestinationProvisioningState` was removed

* `models.TopicTypePropertiesSupportedScopesForSourceItem` was removed

* `models.PartnerDestinations` was removed

* `models.PartnerDestination` was removed

* `models.EventChannelFilter` was removed

* `models.ResourceMoveChangeHistory` was removed

* `models.EventChannel$UpdateStages` was removed

* `models.WebhookPartnerDestinationInfo` was removed

* `models.PartnerDestination$Update` was removed

* `models.PartnerEventSubscriptionDestination` was removed

* `models.EventChannel$Definition` was removed

* `models.EventChannels` was removed

* `models.EventChannelDestination` was removed

* `models.PartnerDestinationUpdateParameters` was removed

* `models.EventChannelProvisioningState` was removed

* `models.PartnerClientAuthenticationType` was removed

* `models.EventChannel$DefinitionStages` was removed

* `models.PartnerDestinationActivationState` was removed

* `models.PartnerTopicReadinessState` was removed

* `models.EventChannel$Update` was removed

* `models.WebhookUpdatePartnerDestinationInfo` was removed

* `models.EventChannelsListResult` was removed

* `models.PartnerRegistrationVisibilityState` was removed

* `models.AzureADPartnerClientAuthentication` was removed

* `models.PartnerDestination$UpdateStages` was removed

* `models.ExtendedLocation` was removed

* `models.PartnerDestination$DefinitionStages` was removed

* `models.PartnerDestinationsListResult` was removed

#### `models.EventSubscription$DefinitionStages` was modified

* `withExistingScope(java.lang.String)` was removed in stage 1

#### `models.Channel` was modified

* `partnerDestinationInfo()` was removed

#### `models.EventSubscription$Definition` was modified

* `withExistingScope(java.lang.String)` was removed

#### `models.TopicUpdateParameters` was modified

* `sku()` was removed
* `withSku(models.ResourceSku)` was removed

#### `models.Domain$Update` was modified

* `withSku(models.ResourceSku)` was removed

#### `models.Topic$Definition` was modified

* `withExtendedLocation(models.ExtendedLocation)` was removed
* `withSku(models.ResourceSku)` was removed
* `withKind(models.ResourceKind)` was removed

#### `models.DomainUpdateParameters` was modified

* `sku()` was removed
* `withSku(models.ResourceSku)` was removed

#### `models.PartnerRegistration$Definition` was modified

* `withPartnerResourceTypeName(java.lang.String)` was removed
* `withPartnerResourceTypeDescription(java.lang.String)` was removed
* `withCustomerServiceUri(java.lang.String)` was removed
* `withSetupUri(java.lang.String)` was removed
* `withPartnerCustomerServiceExtension(java.lang.String)` was removed
* `withPartnerCustomerServiceNumber(java.lang.String)` was removed
* `withPartnerResourceTypeDisplayName(java.lang.String)` was removed
* `withPartnerName(java.lang.String)` was removed
* `withLongDescription(java.lang.String)` was removed
* `withLogoUri(java.lang.String)` was removed
* `withAuthorizedAzureSubscriptionIds(java.util.List)` was removed
* `withVisibilityState(models.PartnerRegistrationVisibilityState)` was removed

#### `models.Topic$Update` was modified

* `withSku(models.ResourceSku)` was removed

#### `models.Domain` was modified

* `sku()` was removed

#### `models.PartnerRegistration` was modified

* `partnerCustomerServiceNumber()` was removed
* `visibilityState()` was removed
* `partnerName()` was removed
* `longDescription()` was removed
* `customerServiceUri()` was removed
* `logoUri()` was removed
* `authorizedAzureSubscriptionIds()` was removed
* `partnerResourceTypeDescription()` was removed
* `partnerResourceTypeName()` was removed
* `partnerCustomerServiceExtension()` was removed
* `setupUri()` was removed
* `partnerResourceTypeDisplayName()` was removed

#### `models.Channel$Update` was modified

* `withPartnerDestinationInfo(models.PartnerDestinationInfo)` was removed

#### `models.EventSubscriptions` was modified

* `define(java.lang.String)` was removed
* `getByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was removed
* `deleteById(java.lang.String)` was removed
* `getById(java.lang.String)` was removed
* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was removed

#### `EventGridManager` was modified

* `partnerDestinations()` was removed
* `eventChannels()` was removed

#### `models.TopicEventSubscriptions` was modified

* `update(java.lang.String,java.lang.String,java.lang.String,models.EventSubscriptionUpdateParameters)` was removed
* `createOrUpdate(java.lang.String,java.lang.String,java.lang.String,fluent.models.EventSubscriptionInner,com.azure.core.util.Context)` was removed
* `createOrUpdate(java.lang.String,java.lang.String,java.lang.String,fluent.models.EventSubscriptionInner)` was removed
* `update(java.lang.String,java.lang.String,java.lang.String,models.EventSubscriptionUpdateParameters,com.azure.core.util.Context)` was removed

#### `models.Topic` was modified

* `extendedLocation()` was removed
* `sku()` was removed
* `kind()` was removed

#### `models.PartnerRegistration$Update` was modified

* `withPartnerTopicTypeDescription(java.lang.String)` was removed
* `withPartnerTopicTypeDisplayName(java.lang.String)` was removed
* `withAuthorizedAzureSubscriptionIds(java.util.List)` was removed
* `withLogoUri(java.lang.String)` was removed
* `withPartnerTopicTypeName(java.lang.String)` was removed
* `withSetupUri(java.lang.String)` was removed

#### `models.Channel$Definition` was modified

* `withPartnerDestinationInfo(models.PartnerDestinationInfo)` was removed

#### `models.PrivateEndpointConnections` was modified

* `update(java.lang.String,models.ParentType,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner,com.azure.core.util.Context)` was removed
* `getWithResponse(java.lang.String,models.ParentType,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `listByResource(java.lang.String,models.ParentType,java.lang.String)` was removed
* `get(java.lang.String,models.ParentType,java.lang.String,java.lang.String)` was removed
* `update(java.lang.String,models.ParentType,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner)` was removed
* `delete(java.lang.String,models.ParentType,java.lang.String,java.lang.String)` was removed
* `delete(java.lang.String,models.ParentType,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `listByResource(java.lang.String,models.ParentType,java.lang.String,java.lang.String,java.lang.Integer,com.azure.core.util.Context)` was removed

#### `models.PartnerRegistrationUpdateParameters` was modified

* `withPartnerTopicTypeDisplayName(java.lang.String)` was removed
* `withPartnerTopicTypeDescription(java.lang.String)` was removed
* `partnerTopicTypeDescription()` was removed
* `withSetupUri(java.lang.String)` was removed
* `setupUri()` was removed
* `authorizedAzureSubscriptionIds()` was removed
* `logoUri()` was removed
* `partnerTopicTypeDisplayName()` was removed
* `partnerTopicTypeName()` was removed
* `withPartnerTopicTypeName(java.lang.String)` was removed
* `withLogoUri(java.lang.String)` was removed
* `withAuthorizedAzureSubscriptionIds(java.util.List)` was removed

#### `models.ChannelUpdateParameters` was modified

* `partnerDestinationInfo()` was removed
* `withPartnerDestinationInfo(models.PartnerUpdateDestinationInfo)` was removed

#### `models.Domain$Definition` was modified

* `withSku(models.ResourceSku)` was removed

#### `models.VerifiedPartner` was modified

* `partnerDestinationDetails()` was removed

### Features Added

* `models.PrivateEndpointConnectionsParentType` was added

* `models.TopicTypeSourceScope` was added

#### `models.InlineEventProperties` was modified

* `displayName()` was added
* `withDisplayName(java.lang.String)` was added

#### `models.EventSubscription$Definition` was modified

* `withExistingTopic(java.lang.String,java.lang.String)` was added

#### `models.EventSubscription` was modified

* `resourceGroupName()` was added

#### `models.EventSubscriptions` was modified

* `createOrUpdate(java.lang.String,java.lang.String,fluent.models.EventSubscriptionInner)` was added
* `update(java.lang.String,java.lang.String,models.EventSubscriptionUpdateParameters,com.azure.core.util.Context)` was added
* `update(java.lang.String,java.lang.String,models.EventSubscriptionUpdateParameters)` was added
* `createOrUpdate(java.lang.String,java.lang.String,fluent.models.EventSubscriptionInner,com.azure.core.util.Context)` was added

#### `models.TopicEventSubscriptions` was modified

* `getByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `getById(java.lang.String)` was added
* `deleteById(java.lang.String)` was added
* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `define(java.lang.String)` was added

#### `models.PrivateEndpointConnections` was modified

* `getWithResponse(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `get(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String)` was added
* `update(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner,com.azure.core.util.Context)` was added
* `listByResource(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String)` was added
* `listByResource(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,java.lang.Integer,com.azure.core.util.Context)` was added
* `delete(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String)` was added
* `update(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner)` was added
* `delete(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

## 1.2.0-beta.2 (2022-05-13)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2021-10-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

* `models.PrivateEndpointConnectionsParentType` was removed

#### `models.PrivateEndpointConnections` was modified

* `listByResource(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String)` was removed
* `get(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String)` was removed
* `update(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner)` was removed
* `getWithResponse(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `update(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner,com.azure.core.util.Context)` was removed
* `delete(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `delete(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String)` was removed
* `listByResource(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,java.lang.Integer,com.azure.core.util.Context)` was removed

### Features Added

* `models.PartnerDestinationInfo` was added

* `models.PartnerUpdateDestinationInfo` was added

* `models.Channels` was added

* `models.PartnerNamespaceSharedAccessKeys` was added

* `models.InlineEventProperties` was added

* `models.EventChannel` was added

* `models.Sku` was added

* `models.Channel` was added

* `models.PartnerNamespace` was added

* `models.PartnerConfiguration` was added

* `models.Channel$UpdateStages` was added

* `models.PartnerRegistration$UpdateStages` was added

* `models.PartnerConfigurationUpdateParameters` was added

* `models.PartnerDestination$Definition` was added

* `models.PartnerTopic$Definition` was added

* `models.DataResidencyBoundary` was added

* `models.ResourceSku` was added

* `models.ResourceKind` was added

* `models.PartnerClientAuthentication` was added

* `models.EventChannelSource` was added

* `models.PartnerEndpointType` was added

* `models.PartnerConfigurations` was added

* `models.PartnerRegistration$Definition` was added

* `models.VerifiedPartners` was added

* `models.PartnerTopicActivationState` was added

* `models.ParentType` was added

* `models.PartnerDestinationProvisioningState` was added

* `models.PartnerRegistrationProvisioningState` was added

* `models.DomainEventSubscriptions` was added

* `models.PartnerTopics` was added

* `models.ChannelProvisioningState` was added

* `models.ChannelsListResult` was added

* `models.PartnerDestinations` was added

* `models.PartnerDestination` was added

* `models.PartnerRegistration` was added

* `models.PartnerTopicRoutingMode` was added

* `models.PartnerTopicInfo` was added

* `models.PartnerNamespace$DefinitionStages` was added

* `models.Channel$Update` was added

* `models.EventChannelFilter` was added

* `models.ResourceMoveChangeHistory` was added

* `models.PartnerTopicProvisioningState` was added

* `models.EventChannel$UpdateStages` was added

* `models.PartnerTopic` was added

* `models.EventDefinitionKind` was added

* `models.WebhookPartnerDestinationInfo` was added

* `models.PartnerNamespace$Definition` was added

* `models.PartnerNamespaceRegenerateKeyRequest` was added

* `models.PartnerAuthorization` was added

* `models.PartnerDestination$Update` was added

* `models.VerifiedPartnersListResult` was added

* `models.PartnerConfigurationProvisioningState` was added

* `models.PartnerNamespaces` was added

* `models.TopicEventSubscriptions` was added

* `models.DomainTopicEventSubscriptions` was added

* `models.PartnerConfigurationsListResult` was added

* `models.PartnerUpdateTopicInfo` was added

* `models.PartnerEventSubscriptionDestination` was added

* `models.EventChannel$Definition` was added

* `models.PartnerRegistration$Update` was added

* `models.EventChannels` was added

* `models.EventChannelDestination` was added

* `models.PartnerTopicUpdateParameters` was added

* `models.PartnerDetails` was added

* `models.PartnerDestinationUpdateParameters` was added

* `models.PartnerRegistration$DefinitionStages` was added

* `models.EventChannelProvisioningState` was added

* `models.PartnerTopicEventSubscriptions` was added

* `models.PartnerClientAuthenticationType` was added

* `models.PartnerNamespace$Update` was added

* `models.EventChannel$DefinitionStages` was added

* `models.PartnerDestinationActivationState` was added

* `models.PartnerTopic$Update` was added

* `models.EventTypeInfo` was added

* `models.PartnerTopicReadinessState` was added

* `models.PartnerNamespacesListResult` was added

* `models.EventChannel$Update` was added

* `models.WebhookUpdatePartnerDestinationInfo` was added

* `models.PartnerTopic$DefinitionStages` was added

* `models.ReadinessState` was added

* `models.PartnerNamespaceUpdateParameters` was added

* `models.Channel$Definition` was added

* `models.PartnerTopic$UpdateStages` was added

* `models.PartnerRegistrationsListResult` was added

* `models.PartnerRegistrationUpdateParameters` was added

* `models.Channel$DefinitionStages` was added

* `models.VerifiedPartnerProvisioningState` was added

* `models.EventChannelsListResult` was added

* `models.PartnerRegistrationVisibilityState` was added

* `models.AzureADPartnerClientAuthentication` was added

* `models.ChannelType` was added

* `models.ChannelUpdateParameters` was added

* `models.PartnerNamespaceProvisioningState` was added

* `models.PartnerTopicsListResult` was added

* `models.PartnerDestination$UpdateStages` was added

* `models.ExtendedLocation` was added

* `models.PartnerDestination$DefinitionStages` was added

* `models.PartnerRegistrations` was added

* `models.VerifiedPartner` was added

* `models.PartnerNamespace$UpdateStages` was added

* `models.Partner` was added

* `models.PartnerDestinationsListResult` was added

#### `models.SystemTopic` was modified

* `resourceGroupName()` was added

#### `models.TopicUpdateParameters` was modified

* `withSku(models.ResourceSku)` was added
* `dataResidencyBoundary()` was added
* `sku()` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added

#### `models.Domain$Update` was modified

* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added
* `withSku(models.ResourceSku)` was added

#### `models.Topic$Definition` was modified

* `withSku(models.ResourceSku)` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added
* `withKind(models.ResourceKind)` was added
* `withExtendedLocation(models.ExtendedLocation)` was added

#### `models.DomainUpdateParameters` was modified

* `dataResidencyBoundary()` was added
* `withSku(models.ResourceSku)` was added
* `sku()` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added

#### `models.Topic$Update` was modified

* `withSku(models.ResourceSku)` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added

#### `models.Domain` was modified

* `resourceGroupName()` was added
* `sku()` was added
* `dataResidencyBoundary()` was added

#### `EventGridManager` was modified

* `domainTopicEventSubscriptions()` was added
* `partnerTopics()` was added
* `partnerTopicEventSubscriptions()` was added
* `verifiedPartners()` was added
* `channels()` was added
* `topicEventSubscriptions()` was added
* `partnerRegistrations()` was added
* `eventChannels()` was added
* `partnerNamespaces()` was added
* `authenticate(com.azure.core.http.HttpPipeline,com.azure.core.management.profile.AzureProfile)` was added
* `domainEventSubscriptions()` was added
* `partnerConfigurations()` was added
* `partnerDestinations()` was added

#### `models.Topic` was modified

* `sku()` was added
* `dataResidencyBoundary()` was added
* `extendedLocation()` was added
* `kind()` was added
* `resourceGroupName()` was added

#### `models.Operation` was modified

* `isDataAction()` was added

#### `models.PrivateEndpointConnections` was modified

* `delete(java.lang.String,models.ParentType,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `get(java.lang.String,models.ParentType,java.lang.String,java.lang.String)` was added
* `update(java.lang.String,models.ParentType,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner)` was added
* `delete(java.lang.String,models.ParentType,java.lang.String,java.lang.String)` was added
* `getWithResponse(java.lang.String,models.ParentType,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `listByResource(java.lang.String,models.ParentType,java.lang.String)` was added
* `update(java.lang.String,models.ParentType,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner,com.azure.core.util.Context)` was added
* `listByResource(java.lang.String,models.ParentType,java.lang.String,java.lang.String,java.lang.Integer,com.azure.core.util.Context)` was added

#### `models.Domain$Definition` was modified

* `withSku(models.ResourceSku)` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added

#### `EventGridManager$Configurable` was modified

* `withRetryOptions(com.azure.core.http.policy.RetryOptions)` was added

## 1.2.0-beta.1 (2022-03-28)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2021-10-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

* `models.PrivateEndpointConnectionsParentType` was removed

#### `models.PrivateEndpointConnections` was modified

* `listByResource(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String)` was removed
* `update(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner,com.azure.core.util.Context)` was removed
* `delete(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String)` was removed
* `listByResource(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,java.lang.Integer,com.azure.core.util.Context)` was removed
* `update(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner)` was removed
* `get(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String)` was removed
* `getWithResponse(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `delete(java.lang.String,models.PrivateEndpointConnectionsParentType,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed

### Features Added

* `models.PartnerDestinationInfo` was added

* `models.PartnerUpdateDestinationInfo` was added

* `models.Channels` was added

* `models.PartnerNamespaceSharedAccessKeys` was added

* `models.InlineEventProperties` was added

* `models.EventChannel` was added

* `models.Sku` was added

* `models.Channel` was added

* `models.PartnerNamespace` was added

* `models.PartnerConfiguration` was added

* `models.Channel$UpdateStages` was added

* `models.PartnerRegistration$UpdateStages` was added

* `models.PartnerConfigurationUpdateParameters` was added

* `models.PartnerDestination$Definition` was added

* `models.PartnerTopic$Definition` was added

* `models.DataResidencyBoundary` was added

* `models.ResourceSku` was added

* `models.ResourceKind` was added

* `models.PartnerClientAuthentication` was added

* `models.EventChannelSource` was added

* `models.PartnerEndpointType` was added

* `models.PartnerConfigurations` was added

* `models.PartnerRegistration$Definition` was added

* `models.VerifiedPartners` was added

* `models.PartnerTopicActivationState` was added

* `models.ParentType` was added

* `models.PartnerDestinationProvisioningState` was added

* `models.PartnerRegistrationProvisioningState` was added

* `models.DomainEventSubscriptions` was added

* `models.PartnerTopics` was added

* `models.ChannelProvisioningState` was added

* `models.ChannelsListResult` was added

* `models.PartnerDestinations` was added

* `models.PartnerDestination` was added

* `models.PartnerRegistration` was added

* `models.PartnerTopicRoutingMode` was added

* `models.PartnerTopicInfo` was added

* `models.PartnerNamespace$DefinitionStages` was added

* `models.Channel$Update` was added

* `models.EventChannelFilter` was added

* `models.ResourceMoveChangeHistory` was added

* `models.PartnerTopicProvisioningState` was added

* `models.EventChannel$UpdateStages` was added

* `models.PartnerTopic` was added

* `models.EventDefinitionKind` was added

* `models.WebhookPartnerDestinationInfo` was added

* `models.PartnerNamespace$Definition` was added

* `models.PartnerNamespaceRegenerateKeyRequest` was added

* `models.PartnerAuthorization` was added

* `models.PartnerDestination$Update` was added

* `models.VerifiedPartnersListResult` was added

* `models.PartnerConfigurationProvisioningState` was added

* `models.PartnerNamespaces` was added

* `models.TopicEventSubscriptions` was added

* `models.DomainTopicEventSubscriptions` was added

* `models.PartnerConfigurationsListResult` was added

* `models.PartnerUpdateTopicInfo` was added

* `models.PartnerEventSubscriptionDestination` was added

* `models.EventChannel$Definition` was added

* `models.PartnerRegistration$Update` was added

* `models.EventChannels` was added

* `models.EventChannelDestination` was added

* `models.PartnerTopicUpdateParameters` was added

* `models.PartnerDetails` was added

* `models.PartnerDestinationUpdateParameters` was added

* `models.PartnerRegistration$DefinitionStages` was added

* `models.EventChannelProvisioningState` was added

* `models.PartnerTopicEventSubscriptions` was added

* `models.PartnerClientAuthenticationType` was added

* `models.PartnerNamespace$Update` was added

* `models.EventChannel$DefinitionStages` was added

* `models.PartnerDestinationActivationState` was added

* `models.PartnerTopic$Update` was added

* `models.EventTypeInfo` was added

* `models.PartnerTopicReadinessState` was added

* `models.PartnerNamespacesListResult` was added

* `models.EventChannel$Update` was added

* `models.WebhookUpdatePartnerDestinationInfo` was added

* `models.PartnerTopic$DefinitionStages` was added

* `models.ReadinessState` was added

* `models.PartnerNamespaceUpdateParameters` was added

* `models.Channel$Definition` was added

* `models.PartnerTopic$UpdateStages` was added

* `models.PartnerRegistrationsListResult` was added

* `models.PartnerRegistrationUpdateParameters` was added

* `models.Channel$DefinitionStages` was added

* `models.VerifiedPartnerProvisioningState` was added

* `models.EventChannelsListResult` was added

* `models.PartnerRegistrationVisibilityState` was added

* `models.AzureADPartnerClientAuthentication` was added

* `models.ChannelType` was added

* `models.ChannelUpdateParameters` was added

* `models.PartnerNamespaceProvisioningState` was added

* `models.PartnerTopicsListResult` was added

* `models.PartnerDestination$UpdateStages` was added

* `models.ExtendedLocation` was added

* `models.PartnerDestination$DefinitionStages` was added

* `models.PartnerRegistrations` was added

* `models.VerifiedPartner` was added

* `models.PartnerNamespace$UpdateStages` was added

* `models.Partner` was added

* `models.PartnerDestinationsListResult` was added

#### `models.TopicUpdateParameters` was modified

* `sku()` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added
* `withSku(models.ResourceSku)` was added
* `dataResidencyBoundary()` was added

#### `models.Domain$Update` was modified

* `withSku(models.ResourceSku)` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added

#### `models.Topic$Definition` was modified

* `withExtendedLocation(models.ExtendedLocation)` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added
* `withSku(models.ResourceSku)` was added
* `withKind(models.ResourceKind)` was added

#### `models.DomainUpdateParameters` was modified

* `dataResidencyBoundary()` was added
* `withSku(models.ResourceSku)` was added
* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added
* `sku()` was added

#### `models.Topic$Update` was modified

* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added
* `withSku(models.ResourceSku)` was added

#### `models.Domain` was modified

* `dataResidencyBoundary()` was added
* `sku()` was added

#### `EventGridManager` was modified

* `partnerRegistrations()` was added
* `partnerNamespaces()` was added
* `partnerTopicEventSubscriptions()` was added
* `eventChannels()` was added
* `channels()` was added
* `topicEventSubscriptions()` was added
* `partnerConfigurations()` was added
* `domainTopicEventSubscriptions()` was added
* `partnerTopics()` was added
* `verifiedPartners()` was added
* `domainEventSubscriptions()` was added
* `partnerDestinations()` was added

#### `models.Topic` was modified

* `dataResidencyBoundary()` was added
* `sku()` was added
* `kind()` was added
* `extendedLocation()` was added

#### `models.Operation` was modified

* `isDataAction()` was added

#### `models.PrivateEndpointConnections` was modified

* `listByResource(java.lang.String,models.ParentType,java.lang.String)` was added
* `listByResource(java.lang.String,models.ParentType,java.lang.String,java.lang.String,java.lang.Integer,com.azure.core.util.Context)` was added
* `getWithResponse(java.lang.String,models.ParentType,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `update(java.lang.String,models.ParentType,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner,com.azure.core.util.Context)` was added
* `get(java.lang.String,models.ParentType,java.lang.String,java.lang.String)` was added
* `delete(java.lang.String,models.ParentType,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `delete(java.lang.String,models.ParentType,java.lang.String,java.lang.String)` was added
* `update(java.lang.String,models.ParentType,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner)` was added

#### `models.Domain$Definition` was modified

* `withDataResidencyBoundary(models.DataResidencyBoundary)` was added
* `withSku(models.ResourceSku)` was added

## 1.1.0 (2022-01-24)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2021-12. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.ExtensionTopic` was added

* `models.SystemTopic` was added

* `models.EventSubscriptionIdentity` was added

* `models.StringNotBeginsWithAdvancedFilter` was added

* `models.DeadLetterWithResourceIdentity` was added

* `models.NumberInRangeAdvancedFilter` was added

* `models.IsNotNullAdvancedFilter` was added

* `models.SystemTopic$Definition` was added

* `models.UserIdentityProperties` was added

* `models.IsNullOrUndefinedAdvancedFilter` was added

* `models.NumberNotInRangeAdvancedFilter` was added

* `models.IdentityInfo` was added

* `models.SystemTopic$UpdateStages` was added

* `models.DeliveryAttributeListResult` was added

* `models.DeliveryAttributeMapping` was added

* `models.StringNotEndsWithAdvancedFilter` was added

* `models.SystemTopicUpdateParameters` was added

* `models.DeliveryAttributeMappingType` was added

* `models.IdentityType` was added

* `models.StaticDeliveryAttributeMapping` was added

* `models.DeliveryWithResourceIdentity` was added

* `models.TopicTypePropertiesSupportedScopesForSourceItem` was added

* `models.DynamicDeliveryAttributeMapping` was added

* `models.ExtensionTopics` was added

* `models.SystemTopicsListResult` was added

* `models.EventSubscriptionIdentityType` was added

* `models.StringNotContainsAdvancedFilter` was added

* `models.SystemTopic$Update` was added

* `models.SystemTopic$DefinitionStages` was added

* `models.SystemTopics` was added

* `models.SystemTopicEventSubscriptions` was added

#### `models.Topic` was modified

* `identity()` was added
* `disableLocalAuth()` was added

#### `models.EventSubscriptionFilter` was modified

* `enableAdvancedFilteringOnArrays()` was added
* `withEnableAdvancedFilteringOnArrays(java.lang.Boolean)` was added

#### `models.WebhookEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.StorageQueueEventSubscriptionDestination` was modified

* `queueMessageTimeToLiveInSeconds()` was added
* `withQueueMessageTimeToLiveInSeconds(java.lang.Long)` was added

#### `models.EventSubscription$Definition` was modified

* `withDeadLetterWithResourceIdentity(models.DeadLetterWithResourceIdentity)` was added
* `withDeliveryWithResourceIdentity(models.DeliveryWithResourceIdentity)` was added

#### `models.ServiceBusQueueEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.TopicUpdateParameters` was modified

* `disableLocalAuth()` was added
* `withIdentity(models.IdentityInfo)` was added
* `identity()` was added
* `withDisableLocalAuth(java.lang.Boolean)` was added

#### `models.Domain$Update` was modified

* `withAutoDeleteTopicWithLastSubscription(java.lang.Boolean)` was added
* `withAutoCreateTopicWithFirstSubscription(java.lang.Boolean)` was added
* `withDisableLocalAuth(java.lang.Boolean)` was added
* `withIdentity(models.IdentityInfo)` was added

#### `models.Topic$Definition` was modified

* `withDisableLocalAuth(java.lang.Boolean)` was added
* `withIdentity(models.IdentityInfo)` was added

#### `models.ServiceBusTopicEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.DomainUpdateParameters` was modified

* `identity()` was added
* `withAutoDeleteTopicWithLastSubscription(java.lang.Boolean)` was added
* `withIdentity(models.IdentityInfo)` was added
* `autoCreateTopicWithFirstSubscription()` was added
* `autoDeleteTopicWithLastSubscription()` was added
* `withAutoCreateTopicWithFirstSubscription(java.lang.Boolean)` was added
* `withDisableLocalAuth(java.lang.Boolean)` was added
* `disableLocalAuth()` was added

#### `models.Topic$Update` was modified

* `withDisableLocalAuth(java.lang.Boolean)` was added
* `withIdentity(models.IdentityInfo)` was added

#### `models.EventSubscription` was modified

* `getDeliveryAttributes()` was added
* `deadLetterWithResourceIdentity()` was added
* `deliveryWithResourceIdentity()` was added
* `getDeliveryAttributesWithResponse(com.azure.core.util.Context)` was added

#### `models.AzureFunctionEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.Domain` was modified

* `identity()` was added
* `disableLocalAuth()` was added
* `autoDeleteTopicWithLastSubscription()` was added
* `autoCreateTopicWithFirstSubscription()` was added

#### `models.EventSubscription$Update` was modified

* `withDeadLetterWithResourceIdentity(models.DeadLetterWithResourceIdentity)` was added
* `withDeliveryWithResourceIdentity(models.DeliveryWithResourceIdentity)` was added

#### `models.HybridConnectionEventSubscriptionDestination` was modified

* `withDeliveryAttributeMappings(java.util.List)` was added
* `deliveryAttributeMappings()` was added

#### `models.TopicTypeInfo` was modified

* `supportedScopesForSource()` was added

#### `models.EventHubEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.EventSubscriptions` was modified

* `getDeliveryAttributes(java.lang.String,java.lang.String)` was added
* `getDeliveryAttributesWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `EventGridManager` was modified

* `systemTopics()` was added
* `extensionTopics()` was added
* `systemTopicEventSubscriptions()` was added

#### `models.Domain$Definition` was modified

* `withAutoDeleteTopicWithLastSubscription(java.lang.Boolean)` was added
* `withAutoCreateTopicWithFirstSubscription(java.lang.Boolean)` was added
* `withIdentity(models.IdentityInfo)` was added
* `withDisableLocalAuth(java.lang.Boolean)` was added

#### `EventGridManager$Configurable` was modified

* `withScope(java.lang.String)` was added

#### `models.EventSubscriptionUpdateParameters` was modified

* `withDeliveryWithResourceIdentity(models.DeliveryWithResourceIdentity)` was added
* `deadLetterWithResourceIdentity()` was added
* `deliveryWithResourceIdentity()` was added
* `withDeadLetterWithResourceIdentity(models.DeadLetterWithResourceIdentity)` was added

## 1.1.0-beta.5 (2021-12-14)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2021-12. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.StringNotBeginsWithAdvancedFilter` was added

* `models.NumberInRangeAdvancedFilter` was added

* `models.IsNotNullAdvancedFilter` was added

* `models.IsNullOrUndefinedAdvancedFilter` was added

* `models.NumberNotInRangeAdvancedFilter` was added

* `models.StringNotEndsWithAdvancedFilter` was added

* `models.StringNotContainsAdvancedFilter` was added

## 1.1.0-beta.4 (2021-10-25)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2021-12. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.ExtensionTopic` was added

## 1.1.0-beta.3 (2021-10-18)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2021-12. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.DeliveryAttributeListResult` was added

* `models.DeliveryAttributeMapping` was added

* `models.SystemTopic` was added

* `models.SystemTopicUpdateParameters` was added

* `models.DeliveryAttributeMappingType` was added

* `models.IdentityType` was added

* `models.StaticDeliveryAttributeMapping` was added

* `models.TopicTypePropertiesSupportedScopesForSourceItem` was added

* `models.SystemTopic$Definition` was added

* `models.UserIdentityProperties` was added

* `models.DynamicDeliveryAttributeMapping` was added

* `models.SystemTopicsListResult` was added

* `models.SystemTopic$Update` was added

* `models.SystemTopic$DefinitionStages` was added

* `models.IdentityInfo` was added

* `models.SystemTopics` was added

* `models.SystemTopicEventSubscriptions` was added

* `models.SystemTopic$UpdateStages` was added

#### `models.ServiceBusTopicEventSubscriptionDestination` was modified

* `withDeliveryAttributeMappings(java.util.List)` was added
* `deliveryAttributeMappings()` was added

#### `models.DomainUpdateParameters` was modified

* `autoDeleteTopicWithLastSubscription()` was added
* `withAutoCreateTopicWithFirstSubscription(java.lang.Boolean)` was added
* `withAutoDeleteTopicWithLastSubscription(java.lang.Boolean)` was added
* `withIdentity(models.IdentityInfo)` was added
* `disableLocalAuth()` was added
* `identity()` was added
* `withDisableLocalAuth(java.lang.Boolean)` was added
* `autoCreateTopicWithFirstSubscription()` was added

#### `models.Topic` was modified

* `disableLocalAuth()` was added

#### `models.Topic$Update` was modified

* `withDisableLocalAuth(java.lang.Boolean)` was added

#### `models.EventSubscriptionFilter` was modified

* `enableAdvancedFilteringOnArrays()` was added
* `withEnableAdvancedFilteringOnArrays(java.lang.Boolean)` was added

#### `models.WebhookEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.StorageQueueEventSubscriptionDestination` was modified

* `queueMessageTimeToLiveInSeconds()` was added
* `withQueueMessageTimeToLiveInSeconds(java.lang.Long)` was added

#### `models.EventSubscription` was modified

* `getDeliveryAttributes()` was added
* `getDeliveryAttributesWithResponse(com.azure.core.util.Context)` was added

#### `models.ServiceBusQueueEventSubscriptionDestination` was modified

* `withDeliveryAttributeMappings(java.util.List)` was added
* `deliveryAttributeMappings()` was added

#### `models.AzureFunctionEventSubscriptionDestination` was modified

* `withDeliveryAttributeMappings(java.util.List)` was added
* `deliveryAttributeMappings()` was added

#### `models.Domain` was modified

* `disableLocalAuth()` was added
* `autoDeleteTopicWithLastSubscription()` was added
* `identity()` was added
* `autoCreateTopicWithFirstSubscription()` was added

#### `models.TopicUpdateParameters` was modified

* `disableLocalAuth()` was added
* `withDisableLocalAuth(java.lang.Boolean)` was added

#### `models.HybridConnectionEventSubscriptionDestination` was modified

* `withDeliveryAttributeMappings(java.util.List)` was added
* `deliveryAttributeMappings()` was added

#### `models.TopicTypeInfo` was modified

* `supportedScopesForSource()` was added

#### `models.EventHubEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.EventSubscriptions` was modified

* `getDeliveryAttributesWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `getDeliveryAttributes(java.lang.String,java.lang.String)` was added

#### `models.Domain$Update` was modified

* `withAutoCreateTopicWithFirstSubscription(java.lang.Boolean)` was added
* `withDisableLocalAuth(java.lang.Boolean)` was added
* `withAutoDeleteTopicWithLastSubscription(java.lang.Boolean)` was added
* `withIdentity(models.IdentityInfo)` was added

#### `EventGridManager` was modified

* `systemTopicEventSubscriptions()` was added
* `systemTopics()` was added

#### `models.Domain$Definition` was modified

* `withDisableLocalAuth(java.lang.Boolean)` was added
* `withAutoDeleteTopicWithLastSubscription(java.lang.Boolean)` was added
* `withAutoCreateTopicWithFirstSubscription(java.lang.Boolean)` was added
* `withIdentity(models.IdentityInfo)` was added

#### `models.Topic$Definition` was modified

* `withDisableLocalAuth(java.lang.Boolean)` was added

#### `EventGridManager$Configurable` was modified

* `withScope(java.lang.String)` was added

## 1.1.0-beta.2 (2021-09-16)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2021-06-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

## 1.1.0-beta.1 (2021-06-21)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2021-06-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### New Feature

* `models.ExtensionTopic` was added

* `models.PartnerNamespaces` was added

* `models.SystemTopic` was added

* `models.StringNotBeginsWithAdvancedFilter` was added

* `models.EventSubscriptionIdentity` was added

* `models.PartnerNamespaceSharedAccessKeys` was added

* `models.EventChannel` was added

* `models.Sku` was added

* `models.PartnerNamespace` was added

* `models.NumberInRangeAdvancedFilter` was added

* `models.DeadLetterWithResourceIdentity` was added

* `models.IsNotNullAdvancedFilter` was added

* `models.PartnerRegistration$UpdateStages` was added

* `models.PartnerRegistration$Update` was added

* `models.EventChannel$Definition` was added

* `models.UserIdentityProperties` was added

* `models.SystemTopic$Definition` was added

* `models.EventChannels` was added

* `models.EventChannelDestination` was added

* `models.IsNullOrUndefinedAdvancedFilter` was added

* `models.PartnerTopicUpdateParameters` was added

* `models.ResourceSku` was added

* `models.ResourceKind` was added

* `models.PartnerRegistration$DefinitionStages` was added

* `models.EventChannelProvisioningState` was added

* `models.NumberNotInRangeAdvancedFilter` was added

* `models.PartnerTopicEventSubscriptions` was added

* `models.PartnerNamespace$Update` was added

* `models.EventChannel$DefinitionStages` was added

* `models.IdentityInfo` was added

* `models.EventChannelSource` was added

* `models.PartnerTopicReadinessState` was added

* `models.PartnerNamespacesListResult` was added

* `models.SystemTopic$UpdateStages` was added

* `models.DeliveryAttributeListResult` was added

* `models.DeliveryAttributeMapping` was added

* `models.PartnerRegistration$Definition` was added

* `models.StringNotEndsWithAdvancedFilter` was added

* `models.EventChannel$Update` was added

* `models.PartnerTopicActivationState` was added

* `models.SystemTopicUpdateParameters` was added

* `models.PartnerRegistrationProvisioningState` was added

* `models.DeliveryAttributeMappingType` was added

* `models.PartnerNamespaceUpdateParameters` was added

* `models.IdentityType` was added

* `models.StaticDeliveryAttributeMapping` was added

* `models.PartnerTopics` was added

* `models.DeliveryWithResourceIdentity` was added

* `models.TopicTypePropertiesSupportedScopesForSourceItem` was added

* `models.PartnerRegistrationsListResult` was added

* `models.PartnerRegistrationUpdateParameters` was added

* `models.DynamicDeliveryAttributeMapping` was added

* `models.ExtensionTopics` was added

* `models.EventChannelsListResult` was added

* `models.PartnerRegistration` was added

* `models.SystemTopicsListResult` was added

* `models.PartnerRegistrationVisibilityState` was added

* `models.EventSubscriptionIdentityType` was added

* `models.PartnerNamespace$DefinitionStages` was added

* `models.StringNotContainsAdvancedFilter` was added

* `models.SystemTopic$Update` was added

* `models.EventChannelFilter` was added

* `models.SystemTopic$DefinitionStages` was added

* `models.PartnerNamespaceProvisioningState` was added

* `models.PartnerTopicProvisioningState` was added

* `models.PartnerTopicsListResult` was added

* `models.EventChannel$UpdateStages` was added

* `models.PartnerTopic` was added

* `models.SystemTopics` was added

* `models.ExtendedLocation` was added

* `models.PartnerNamespace$Definition` was added

* `models.PartnerRegistrations` was added

* `models.PartnerNamespaceRegenerateKeyRequest` was added

* `models.PartnerNamespace$UpdateStages` was added

* `models.SystemTopicEventSubscriptions` was added

#### `models.Topic` was modified

* `disableLocalAuth()` was added
* `kind()` was added
* `identity()` was added
* `extendedLocation()` was added
* `sku()` was added

#### `models.EventSubscriptionFilter` was modified

* `withEnableAdvancedFilteringOnArrays(java.lang.Boolean)` was added
* `enableAdvancedFilteringOnArrays()` was added

#### `models.WebhookEventSubscriptionDestination` was modified

* `withDeliveryAttributeMappings(java.util.List)` was added
* `deliveryAttributeMappings()` was added

#### `models.StorageQueueEventSubscriptionDestination` was modified

* `queueMessageTimeToLiveInSeconds()` was added
* `withQueueMessageTimeToLiveInSeconds(java.lang.Long)` was added

#### `models.EventSubscription$Definition` was modified

* `withDeliveryWithResourceIdentity(models.DeliveryWithResourceIdentity)` was added
* `withDeadLetterWithResourceIdentity(models.DeadLetterWithResourceIdentity)` was added

#### `models.ServiceBusQueueEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.TopicUpdateParameters` was modified

* `withIdentity(models.IdentityInfo)` was added
* `withDisableLocalAuth(java.lang.Boolean)` was added
* `identity()` was added
* `withSku(models.ResourceSku)` was added
* `disableLocalAuth()` was added
* `sku()` was added

#### `models.Domain$Update` was modified

* `withDisableLocalAuth(java.lang.Boolean)` was added
* `withIdentity(models.IdentityInfo)` was added
* `withSku(models.ResourceSku)` was added
* `withAutoDeleteTopicWithLastSubscription(java.lang.Boolean)` was added
* `withAutoCreateTopicWithFirstSubscription(java.lang.Boolean)` was added

#### `models.Topic$Definition` was modified

* `withExtendedLocation(models.ExtendedLocation)` was added
* `withKind(models.ResourceKind)` was added
* `withDisableLocalAuth(java.lang.Boolean)` was added
* `withIdentity(models.IdentityInfo)` was added
* `withSku(models.ResourceSku)` was added

#### `models.ServiceBusTopicEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.DomainUpdateParameters` was modified

* `autoDeleteTopicWithLastSubscription()` was added
* `identity()` was added
* `sku()` was added
* `withAutoCreateTopicWithFirstSubscription(java.lang.Boolean)` was added
* `withAutoDeleteTopicWithLastSubscription(java.lang.Boolean)` was added
* `withSku(models.ResourceSku)` was added
* `withIdentity(models.IdentityInfo)` was added
* `withDisableLocalAuth(java.lang.Boolean)` was added
* `autoCreateTopicWithFirstSubscription()` was added
* `disableLocalAuth()` was added

#### `models.Topic$Update` was modified

* `withIdentity(models.IdentityInfo)` was added
* `withDisableLocalAuth(java.lang.Boolean)` was added
* `withSku(models.ResourceSku)` was added

#### `models.Operation` was modified

* `isDataAction()` was added

#### `models.EventSubscription` was modified

* `deliveryWithResourceIdentity()` was added
* `getDeliveryAttributesWithResponse(com.azure.core.util.Context)` was added
* `deadLetterWithResourceIdentity()` was added
* `getDeliveryAttributes()` was added

#### `models.Domain` was modified

* `disableLocalAuth()` was added
* `autoCreateTopicWithFirstSubscription()` was added
* `identity()` was added
* `sku()` was added
* `autoDeleteTopicWithLastSubscription()` was added

#### `models.AzureFunctionEventSubscriptionDestination` was modified

* `withDeliveryAttributeMappings(java.util.List)` was added
* `deliveryAttributeMappings()` was added

#### `models.EventSubscription$Update` was modified

* `withDeadLetterWithResourceIdentity(models.DeadLetterWithResourceIdentity)` was added
* `withDeliveryWithResourceIdentity(models.DeliveryWithResourceIdentity)` was added

#### `models.HybridConnectionEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.TopicTypeInfo` was modified

* `supportedScopesForSource()` was added

#### `models.EventHubEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.EventSubscriptions` was modified

* `getDeliveryAttributes(java.lang.String,java.lang.String)` was added
* `getDeliveryAttributesWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `EventGridManager` was modified

* `partnerTopicEventSubscriptions()` was added
* `systemTopics()` was added
* `partnerNamespaces()` was added
* `partnerRegistrations()` was added
* `eventChannels()` was added
* `systemTopicEventSubscriptions()` was added
* `partnerTopics()` was added
* `extensionTopics()` was added

#### `models.Domain$Definition` was modified

* `withSku(models.ResourceSku)` was added
* `withAutoDeleteTopicWithLastSubscription(java.lang.Boolean)` was added
* `withDisableLocalAuth(java.lang.Boolean)` was added
* `withAutoCreateTopicWithFirstSubscription(java.lang.Boolean)` was added
* `withIdentity(models.IdentityInfo)` was added

#### `EventGridManager$Configurable` was modified

* `withScope(java.lang.String)` was added

#### `models.EventSubscriptionUpdateParameters` was modified

* `withDeadLetterWithResourceIdentity(models.DeadLetterWithResourceIdentity)` was added
* `deadLetterWithResourceIdentity()` was added
* `deliveryWithResourceIdentity()` was added
* `withDeliveryWithResourceIdentity(models.DeliveryWithResourceIdentity)` was added

## 1.0.0 (2021-04-09)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2020-06. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

## 1.0.0-beta.2 (2021-02-22)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2020-10-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Change

#### `models.Topics` was modified

* `regenerateKeyWithResponse(java.lang.String,java.lang.String,models.TopicRegenerateKeyRequest,com.azure.core.util.Context)` was removed

### New Feature

* `models.ExtensionTopic` was added

* `models.CreatedByType` was added

* `models.PartnerNamespaces` was added

* `models.SystemTopic` was added

* `models.StringNotBeginsWithAdvancedFilter` was added

* `models.EventSubscriptionIdentity` was added

* `models.PartnerNamespaceSharedAccessKeys` was added

* `models.PartnerTopicTypeAuthorizationState` was added

* `models.EventChannel` was added

* `models.Sku` was added

* `models.PartnerNamespace` was added

* `models.NumberInRangeAdvancedFilter` was added

* `models.DeadLetterWithResourceIdentity` was added

* `models.IsNotNullAdvancedFilter` was added

* `models.PartnerRegistration$UpdateStages` was added

* `models.PartnerRegistration$Update` was added

* `models.EventChannel$Definition` was added

* `models.UserIdentityProperties` was added

* `models.SystemTopic$Definition` was added

* `models.EventChannels` was added

* `models.EventChannelDestination` was added

* `models.IsNullOrUndefinedAdvancedFilter` was added

* `models.PartnerTopicUpdateParameters` was added

* `models.ResourceSku` was added

* `models.ResourceKind` was added

* `models.PartnerRegistration$DefinitionStages` was added

* `models.EventChannelProvisioningState` was added

* `models.NumberNotInRangeAdvancedFilter` was added

* `models.PartnerTopicEventSubscriptions` was added

* `models.SystemData` was added

* `models.PartnerNamespace$Update` was added

* `models.EventChannel$DefinitionStages` was added

* `models.IdentityInfo` was added

* `models.EventChannelSource` was added

* `models.PartnerTopicReadinessState` was added

* `models.PartnerNamespacesListResult` was added

* `models.SystemTopic$UpdateStages` was added

* `models.DeliveryAttributeListResult` was added

* `models.DeliveryAttributeMapping` was added

* `models.PartnerRegistration$Definition` was added

* `models.StringNotEndsWithAdvancedFilter` was added

* `models.EventChannel$Update` was added

* `models.PartnerTopicActivationState` was added

* `models.SystemTopicUpdateParameters` was added

* `models.PartnerRegistrationProvisioningState` was added

* `models.DeliveryAttributeMappingType` was added

* `models.PartnerTopicType` was added

* `models.PartnerNamespaceUpdateParameters` was added

* `models.IdentityType` was added

* `models.StaticDeliveryAttributeMapping` was added

* `models.PartnerTopics` was added

* `models.DeliveryWithResourceIdentity` was added

* `models.TopicTypePropertiesSupportedScopesForSourceItem` was added

* `models.PartnerRegistrationsListResult` was added

* `models.PartnerRegistrationUpdateParameters` was added

* `models.DynamicDeliveryAttributeMapping` was added

* `models.ExtensionTopics` was added

* `models.EventChannelsListResult` was added

* `models.PartnerRegistration` was added

* `models.SystemTopicsListResult` was added

* `models.PartnerRegistrationVisibilityState` was added

* `models.EventSubscriptionIdentityType` was added

* `models.PartnerNamespace$DefinitionStages` was added

* `models.StringNotContainsAdvancedFilter` was added

* `models.SystemTopic$Update` was added

* `models.EventChannelFilter` was added

* `models.SystemTopic$DefinitionStages` was added

* `models.PartnerNamespaceProvisioningState` was added

* `models.PartnerTopicProvisioningState` was added

* `models.PartnerTopicsListResult` was added

* `models.EventChannel$UpdateStages` was added

* `models.PartnerTopic` was added

* `models.SystemTopics` was added

* `models.ExtendedLocation` was added

* `models.PartnerNamespace$Definition` was added

* `models.PartnerRegistrations` was added

* `models.PartnerNamespaceRegenerateKeyRequest` was added

* `models.PartnerNamespace$UpdateStages` was added

* `models.SystemTopicEventSubscriptions` was added

#### `models.Topics` was modified

* `regenerateKey(java.lang.String,java.lang.String,models.TopicRegenerateKeyRequest,com.azure.core.util.Context)` was added

#### `models.Topic` was modified

* `regenerateKey(models.TopicRegenerateKeyRequest,com.azure.core.util.Context)` was added
* `listSharedAccessKeys()` was added
* `sku()` was added
* `listSharedAccessKeysWithResponse(com.azure.core.util.Context)` was added
* `regenerateKey(models.TopicRegenerateKeyRequest)` was added
* `identity()` was added
* `extendedLocation()` was added
* `kind()` was added

#### `models.EventSubscriptionFilter` was modified

* `enableAdvancedFilteringOnArrays()` was added
* `withEnableAdvancedFilteringOnArrays(java.lang.Boolean)` was added

#### `models.WebhookEventSubscriptionDestination` was modified

* `withDeliveryAttributeMappings(java.util.List)` was added
* `deliveryAttributeMappings()` was added

#### `models.StorageQueueEventSubscriptionDestination` was modified

* `queueMessageTimeToLiveInSeconds()` was added
* `withQueueMessageTimeToLiveInSeconds(java.lang.Long)` was added

#### `models.EventSubscription$Definition` was modified

* `withDeliveryWithResourceIdentity(models.DeliveryWithResourceIdentity)` was added
* `withDeadLetterWithResourceIdentity(models.DeadLetterWithResourceIdentity)` was added

#### `models.ServiceBusQueueEventSubscriptionDestination` was modified

* `withDeliveryAttributeMappings(java.util.List)` was added
* `deliveryAttributeMappings()` was added

#### `models.TopicUpdateParameters` was modified

* `identity()` was added
* `withSku(models.ResourceSku)` was added
* `sku()` was added
* `withIdentity(models.IdentityInfo)` was added

#### `models.Domain$Update` was modified

* `withIdentity(models.IdentityInfo)` was added
* `withSku(models.ResourceSku)` was added

#### `models.Topic$Definition` was modified

* `withSku(models.ResourceSku)` was added
* `withKind(models.ResourceKind)` was added
* `withExtendedLocation(models.ExtendedLocation)` was added
* `withIdentity(models.IdentityInfo)` was added

#### `models.ServiceBusTopicEventSubscriptionDestination` was modified

* `withDeliveryAttributeMappings(java.util.List)` was added
* `deliveryAttributeMappings()` was added

#### `models.DomainUpdateParameters` was modified

* `sku()` was added
* `withIdentity(models.IdentityInfo)` was added
* `withSku(models.ResourceSku)` was added
* `identity()` was added

#### `models.Topic$Update` was modified

* `withSku(models.ResourceSku)` was added
* `withIdentity(models.IdentityInfo)` was added

#### `models.EventSubscription` was modified

* `deadLetterWithResourceIdentity()` was added
* `getDeliveryAttributes()` was added
* `getFullUrl()` was added
* `getDeliveryAttributesWithResponse(com.azure.core.util.Context)` was added
* `deliveryWithResourceIdentity()` was added
* `getFullUrlWithResponse(com.azure.core.util.Context)` was added
* `systemData()` was added

#### `models.Domain` was modified

* `listSharedAccessKeysWithResponse(com.azure.core.util.Context)` was added
* `identity()` was added
* `regenerateKey(models.DomainRegenerateKeyRequest)` was added
* `listSharedAccessKeys()` was added
* `regenerateKeyWithResponse(models.DomainRegenerateKeyRequest,com.azure.core.util.Context)` was added
* `sku()` was added

#### `models.AzureFunctionEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.EventSubscription$Update` was modified

* `withDeadLetterWithResourceIdentity(models.DeadLetterWithResourceIdentity)` was added
* `withDeliveryWithResourceIdentity(models.DeliveryWithResourceIdentity)` was added

#### `models.HybridConnectionEventSubscriptionDestination` was modified

* `withDeliveryAttributeMappings(java.util.List)` was added
* `deliveryAttributeMappings()` was added

#### `models.TopicTypeInfo` was modified

* `supportedScopesForSource()` was added

#### `models.EventHubEventSubscriptionDestination` was modified

* `deliveryAttributeMappings()` was added
* `withDeliveryAttributeMappings(java.util.List)` was added

#### `models.EventSubscriptions` was modified

* `getDeliveryAttributes(java.lang.String,java.lang.String)` was added
* `getDeliveryAttributesWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `EventGridManager` was modified

* `partnerTopics()` was added
* `eventChannels()` was added
* `partnerRegistrations()` was added
* `partnerTopicEventSubscriptions()` was added
* `extensionTopics()` was added
* `systemTopics()` was added
* `systemTopicEventSubscriptions()` was added
* `partnerNamespaces()` was added

#### `models.Domain$Definition` was modified

* `withIdentity(models.IdentityInfo)` was added
* `withSku(models.ResourceSku)` was added

#### `models.EventSubscriptionUpdateParameters` was modified

* `withDeliveryWithResourceIdentity(models.DeliveryWithResourceIdentity)` was added
* `deadLetterWithResourceIdentity()` was added
* `withDeadLetterWithResourceIdentity(models.DeadLetterWithResourceIdentity)` was added
* `deliveryWithResourceIdentity()` was added

## 1.0.0-beta.1 (2020-12-18)

- Azure Resource Manager EventGrid client library for Java. This package contains Microsoft Azure SDK for EventGrid Management SDK. Azure EventGrid Management Client. Package tag package-2020-06. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).
