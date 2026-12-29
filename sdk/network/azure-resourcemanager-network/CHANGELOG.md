# Release History

## 2.66.0-beta.1 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

### Other Changes

## 2.65.0 (2026-12-23)


### Breaking Changes

#### `models.ProxyResourceVirtualNetworkApplianceCapabilityProperties` was removed

#### `models.Nat64Capability` was modified

* `withProperties(models.VirtualNetworkApplianceCapabilityProperties)` was removed

#### `models.PLGatewayFastpathCapability` was modified

* `withProperties(models.VirtualNetworkApplianceCapabilityProperties)` was removed

#### `models.PLGatewayCapability` was modified

* `withProperties(models.VirtualNetworkApplianceCapabilityProperties)` was removed

#### `models.PLIPForwardersCapability` was modified

* `withProperties(models.VirtualNetworkApplianceCapabilityProperties)` was removed

### Features Added

- Package API version: Microsoft.Network to `2026-07-01`.
* `models.NspCreateMode` was added

#### `models.ApplicationGatewayBackendSettings` was modified

* `validateCertChainAndExpiry()` was added
* `validateSni()` was added
* `withPickServerNameIndicationFromBackendAddress(java.lang.Boolean)` was added
* `withValidateSni(java.lang.Boolean)` was added
* `pickServerNameIndicationFromBackendAddress()` was added
* `withValidateCertChainAndExpiry(java.lang.Boolean)` was added

#### `models.ApplicationGatewayOnDemandProbe` was modified

* `serverNameIndication()` was added
* `pickServerNameIndicationFromBackendSettings()` was added
* `withServerNameIndication(java.lang.String)` was added
* `withPickServerNameIndicationFromBackendSettings(java.lang.Boolean)` was added

#### `models.HubIpAddresses` was modified

* `publicIPv6s()` was added
* `withPublicIPv6s(models.HubPublicIpAddresses)` was added
* `withPrivateIPv6Address(java.lang.String)` was added
* `privateIPv6Address()` was added

## 2.64.1 (2026-12-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-resources` from `2.56.1` to version `2.56.2`.

## 2.64.0 (2026-11-18)

- Package api-version Microsoft.Network: 2026-05-01, Microsoft.Compute: 2018-10-01.

### Features Added

* `models.ApplicationGatewayDeploymentTier` was added

* `models.NetworkVirtualApplianceLoadDistribution` was added

* `models.NetworkVirtualApplianceLoadBalancerConfiguration` was added

#### `models.InboundSecurityRules` was modified

* `withLoadBalancerConfiguration(models.NetworkVirtualApplianceLoadBalancerConfiguration)` was added
* `loadBalancerConfiguration()` was added

## 2.63.1 (2026-11-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-resources` from `2.55.0` to version `2.56.1`.

## 2.62.0 (2026-10-09)

- Package api-version Microsoft.Network: 2026-03-01, Microsoft.Compute: 2018-10-01.

### Features Added

* `models.DdosMitigationRulePropertiesFormat` was added

* `models.ExpressRouteLagAuthorizationUseStatus` was added

* `models.DdosUdpDefaultMitigations` was added

* `models.VirtualNetworkApplianceCapabilityKind` was added

* `models.DdosTcpPerSourceRateLimitPolicy` was added

* `models.DdosSourcePolicyOverride` was added

* `models.Nat64Capability` was added

* `models.DdosSourceMatchConditions` was added

* `models.PLGatewayFastpathCapability` was added

* `models.ExpressRouteLagAuthorizationPropertiesFormat` was added

* `models.DdosGeoMatch` was added

* `models.DdosTcpPerSourceConnectionRateLimitPolicy` was added

* `models.DdosTcpDefaultMitigations` was added

* `models.DdosMitigationTrafficScope` was added

* `models.PLGatewayCapability` was added

* `models.PLIPForwardersCapability` was added

* `models.DdosSourcePolicyActionType` was added

* `models.ProxyResourceVirtualNetworkApplianceCapabilityProperties` was added

* `models.VirtualNetworkApplianceCapabilityProperties` was added

* `models.DdosSourcePolicyAction` was added

* `models.DdosUdpPerSourceRateLimitPolicy` was added

* `models.VirtualNetworkApplianceCapabilityIpVersion` was added

* `models.DdosContinent` was added

* `models.DdosMitigationRule` was added

#### `models.ExpressRouteLagPropertiesFormat` was modified

* `withAuthorizations(java.util.List)` was added
* `authorizations()` was added

## 2.61.2 (2026-10-08)

- Package api-version Microsoft.Network: 2026-01-01, Microsoft.Compute: 2018-10-01.

### Bugs Fixed

- Fixed VMSS public IP address get and list operations to use the Compute API version `2018-10-01` instead of the Network API version.

## 2.61.1 (2026-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-resources` from `2.54.3` to version `2.54.4`.

## 2.61.0 (2026-09-15)

- Package api-version Microsoft.Network: 2026-01-01, Microsoft.Compute: 2018-10-01.

### Breaking Changes

#### `models.EnableOnlyIpv6PeeringState` was removed

### Features Added

* `models.AuthenticationPolicyUpdateParameters` was added

* `models.ApplicationGatewayAdvancedRoutingCondition` was added

* `models.SessionRecordingIdentityType` was added

* `models.ApplicationGatewayAdvancedRoutingMapPropertiesFormat` was added

* `models.PeeringHealth` was added

* `models.MigrateExpressRouteCircuitRequest` was added

* `models.ApplicationGatewayAdvancedRoutingRule` was added

* `models.ApplicationGatewayAdvancedRoutingConditionType` was added

* `models.BastionHostUpdate` was added

* `models.PeeringStats` was added

* `models.AuthenticationPolicyPropertiesFormat` was added

* `models.ApprovalReference` was added

* `models.AuthenticationProviderProperties` was added

* `models.OnUnauthenticatedRequest` was added

* `models.SessionRecordingIdentity` was added

* `models.PortMigrationInfo` was added

* `models.SourcePortStats` was added

* `models.ApplicationGatewayWafRuleParanoiaLevel` was added

* `models.UserTrustProviderType` was added

* `models.ApplicationGatewayAdvancedRoutingPropertyValueMatcher` was added

* `models.BastionSessionRecordingConfiguration` was added

* `models.ApplicationGatewayAdvancedRoutingMap` was added

* `models.Metric` was added

* `models.ApplicationGatewayAdvancedRoutingRulePropertiesFormat` was added

* `models.ApplicationGatewayAuthConfig` was added

* `models.PortMapping` was added

* `models.MigrateExpressRouteCircuitHealthCheckDetails` was added

* `models.ApplicationGatewayAdvancedRoutingConditionSetPropertiesFormat` was added

* `models.WebApplicationFirewallPolicyTier` was added

* `models.MigrateExpressRouteCircuitValidateAndHealthCheckRequest` was added

* `models.ApplicationGatewayAdvancedRoutingConditionSet` was added

#### `models.ApplicationGatewayFirewallRule` was modified

* `paranoiaLevel()` was added

#### `models.NetworkRule` was modified

* `sourceGeoLocations()` was added
* `withDestinationGeoLocations(java.util.List)` was added
* `withSourceGeoLocations(java.util.List)` was added
* `destinationGeoLocations()` was added

#### `models.IpamPoolUpdateProperties` was modified

* `withMaxAllocationSize(java.lang.String)` was added
* `minAllocationSize()` was added
* `maxAllocationSize()` was added
* `withMinAllocationSize(java.lang.String)` was added

#### `models.ApplicationGatewaySkuName` was modified

* `BASIC_V2` was added
* `BASIC_WAF_V2` was added

#### `models.IpamPoolProperties` was modified

* `maxAllocationSize()` was added
* `minAllocationSize()` was added
* `withMaxAllocationSize(java.lang.String)` was added
* `withMinAllocationSize(java.lang.String)` was added

#### `models.ExpressRouteLagPropertiesFormat` was modified

* `circuits()` was added

#### `models.ApplicationGatewayFirewallRuleSet` was modified

* `displayName()` was added

#### `models.ApplicationGatewayFirewallManifestRuleSet` was modified

* `displayName()` was added

#### `models.ApplicationGatewayTier` was modified

* `BASIC_V2` was added
* `BASIC_WAF_V2` was added

#### `models.PrivateLinkServiceConnection` was modified

* `approvalReference()` was added
* `withApprovalReference(models.ApprovalReference)` was added

#### `models.ApplicationGatewayRequestRoutingRuleType` was modified

* `ADVANCED_ROUTING` was added

#### `models.VirtualNetworkGatewayMigrationType` was modified

* `UPGRADE_GATEWAY_TO_DUAL_STACK` was added
* `MIGRATE_GATEWAY_FOR_POINT_TO_SITE_PROFILE` was added

## 2.60.1 (2026-08-18)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-resources` from `2.54.2` to version `2.54.3`.

## 2.60.0 (2026-08-14)

- Package api-version Microsoft.Network: 2025-09-01, Microsoft.Compute: 2018-10-01.

### Features Added

* `models.AddressPrefixSetPropertiesFormat` was added

* `models.FirstPartyServiceTagPropertiesFormat` was added

* `models.ExpressRouteLagBillingType` was added

* `models.ExpressRouteLagLinkPropertiesFormat` was added

* `models.GenerateExpressRouteLagsLOARequest` was added

* `models.ExpressRouteLagLacpTimer` was added

* `models.NetworkVirtualAppliancePrepareMigrationRequest` was added

* `models.GatewayEffectiveRoute` was added

* `models.ExpressRouteLagUpdateTagsOrIdentityRequest` was added

* `models.StorageAccountSettings` was added

* `models.FirewallPolicyKubeSelectorGroupProperties` was added

* `models.NetworkVirtualApplianceCommitMigrationRequest` was added

* `models.NetworkVirtualApplianceMigrationStatus` was added

* `models.NetworkVirtualApplianceCommitMigrationProperties` was added

* `models.MoveIpConfigurationItem` was added

* `models.ExpressRouteDiagnosticsSettings` was added

* `models.NetworkVirtualApplianceExecuteMigrationRequest` was added

* `models.ConnectionAnalyzerEndpointType` was added

* `models.ConnectionAnalyzerEndpoint` was added

* `models.LoadBalancerMode` was added

* `models.DiagnosticOperationResult` was added

* `models.MoveIpConfigurationResourceReference` was added

* `models.OutputSettings` was added

* `models.MigrationType` was added

* `models.ExpressRouteLagEncapsulation` was added

* `models.ExpressRouteLagPropertiesFormat` was added

* `models.ProtocolSettings` was added

* `models.ExpressRouteLagMemberPropertiesFormat` was added

* `models.GatewayEffectiveRouteNextHopType` was added

* `models.DiagnosticOperation` was added

* `models.MoveIpConfigurationsRequest` was added

* `models.ConnectionAnalyzerProperties` was added

* `models.ConnectivityCheckSettings` was added

* `models.NetworkVirtualAppliancePrepareMigrationProperties` was added

* `models.EnableOnlyIpv6PeeringState` was added

* `models.KubeLabelSelector` was added

* `models.DiagnosticOperationsSettings` was added

* `models.NetworkVirtualApplianceExecuteMigrationProperties` was added

* `models.LabelSelectorOperator` was added

* `models.LabelSelectorExpression` was added

* `models.ConnectionAnalyzerStatus` was added

* `models.ResiliencyLevel` was added

#### `models.NetworkRule` was modified

* `sourceKubeSelectorGroups()` was added
* `withSourceKubeSelectorGroups(java.util.List)` was added

#### `models.ServiceProviderProvisioningState` was modified

* `DE_PROVISIONED` was added

#### `models.ApplicationGatewayGlobalConfiguration` was modified

* `withDisableDefaultServerHeaderInResponse(java.lang.Boolean)` was added
* `disableDefaultServerHeaderInResponse()` was added

#### `models.LoadBalancerSkuName` was modified

* `SERVICE` was added

#### `models.ExpressRouteCircuitSkuTier` was modified

* `MULTI_CLOUD` was added

#### `models.ApplicationRule` was modified

* `withSourceKubeSelectorGroups(java.util.List)` was added
* `sourceKubeSelectorGroups()` was added

#### `models.VirtualApplianceNicProperties` was modified

* `publicIpAddressV6()` was added
* `privateIpAddressV6()` was added

#### `models.IpTag` was modified

* `withFirstPartyServiceTagId(java.lang.String)` was added
* `firstPartyServiceTagId()` was added

## 2.59.1 (2026-07-07)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-resources` from `2.54.1` to version `2.54.2`.

## 2.58.3 (2026-07-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-resources` from `2.54.1` to version `2.54.2`.


## 2.59.0 (2026-06-29)

### Other Changes

- Updated `api-version` to `2025-07-01`.

## 2.58.2 (2026-05-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-resources` from `2.54.0` to version `2.54.1`.

## 2.58.1 (2026-03-30)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-resources` from `2.53.6` to version `2.54.0`.


## 2.58.0 (2026-02-14)

### Breaking Changes

- Removed `ADVANCED`, `BASIC`, and `STANDARD` from `FirewallPolicyIntrusionDetectionProfileType` to align with the service model.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2025-05-01`.

## 2.57.1 (2026-01-29)

### Other Changes

#### Dependency Updates

- Upgraded core dependencies.

## 2.57.0 (2025-11-19)

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2025-03-01`.

## 2.56.0 (2025-11-12)

### Features Added

- Added `STANDARD_V2` to `PublicIPSkuType`.

### Bugs Fixed

- Fixed the bug that `list()` in `LocalNetworkGateways`, `VirtualNetworkGateways`, `VirtualNetworkGatewayConnections` only return resources from 1 resource group.
- Improved `VirtualNetworkGateway` to create Public IP Address with Standard SKU (unless the gateway is Basic SKU).
- Improved `PublicIpAddress` to set the public IP allocation method to Static (unless the Public IP Address is Basic SKU).

## 2.55.0 (2025-11-06)

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2025-01-01`.

## 2.54.1 (2025-10-27)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.54.0 (2025-10-13)

### Bugs Fixed

- Fixed a bug that `ApplicationGateway.availabilityZones()` throws exception.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2024-10-01`.

## 2.53.4 (2025-09-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.53.3 (2025-09-15)

### Bugs Fixed

- Fixed a bug that `NetworkSecurityGroup.listAssociatedSubnets` returns a list of `null`.

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.53.2 (2025-08-27)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.53.1 (2025-08-05)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.53.0 (2025-07-25)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.52.0 (2025-06-27)

### Features Added

- Supported `listByResourceGroup(String, Context)`, `getPrimaryNetworkInterface(Context)`, `beginDeleteByResourceGroup` and `beginDeleteById` in `NetworkInterfaces`.
- Supported `getByResourceGroup(String, String, Context)` in `ApplicationSecurityGroups`.
- Supported `getByResourceGroup(String, String, Context)` in `NetworkSecurityGroups`.
- Supported `getByResourceGroup(String, String, Context)` in `Networks`.
- Supported `listAssociatedApplicationSecurityGroups(Context)` in `NicIpConfigurationBase`.

## 2.51.0 (2025-05-26)

### Breaking Changes

- Removed `query` from `ConnectionMonitor`. Its functionality is now provided by Log Analytics service.
- Removed `start` from `ConnectionMonitor`. It'll be started upon creation, hence no need for an explicit start. Once `stop`ed, one could do a `createOrUpdate` with same creation parameters for a restart.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2024-07-01`.

## 2.50.0 (2025-04-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.49.0 (2025-03-28)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.48.0 (2025-02-28)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.47.0 (2025-01-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.46.0 (2024-12-23)

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2024-05-01`.

## 2.45.0 (2024-11-28)

### Bugs Fixed

- Fixed bug that "Microsoft.Network/bastionHosts" resource causes exception on `listNetworkInterfaceIPConfigurations` method in `Subnet` class.

## 2.44.0 (2024-10-25)

### Features Added

- Supported `addressPrefixes` for `Subnet`.

## 2.43.0 (2024-09-27)

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2024-03-01`.

## 2.42.0 (2024-08-23)

### Other Changes

- Replaced `Jackson` with `azure-json` for serialization/deserialization.

## 2.41.0 (2024-07-25)

### Breaking Changes

- Removed superclass `SubResource` from model class `FirewallPacketCaptureParameters`.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2024-01-01`.

## 2.40.0 (2024-06-24)

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2023-11-01`.

## 2.39.0 (2024-05-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.38.0 (2024-04-16)

### Features Added

- Supported setting `DeleteOptions` for public IP addresses associated with `NetworkInterface`.

## 2.37.0 (2024-03-22)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.36.0 (2024-02-29)

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2023-09-01`.

## 2.35.0 (2024-01-26)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.34.0 (2023-12-22)

### Breaking Changes

- Removed class `RoutingConfigurationNfv`. Please used class `RoutingConfiguration`.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2023-06-01`.

## 2.33.0 (2023-11-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.32.0 (2023-10-27)

### Features Added

- Supported `withHostNameFromBackendHttpSettings` for `ApplicationGatewayProbe` under `ApplicationGateway`.

## 2.31.0 (2023-09-28)

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2023-05-01`.

## 2.30.0 (2023-08-25)

### Features Added

- Supported `backends` for `LoadBalancingRule`.
- Supported `withSslPolicy` for `ApplicationGateway`.

### Breaking Changes

- Now `ApplicationGateway` will be created with `BASIC` sku and tier if not specified.
- No new subscriptions for V1 deployments: July 1,2023 onwards - Application Gateway V1 is no longer available for 
  deployment on subscriptions with out V1 gateways(Refer to 
  [FAQ](https://learn.microsoft.com/azure/application-gateway/retirement-faq#what-is-the-definition-of-a-new-customer-on-application-gateway-v1-sku) 
  for details) from July 1 2023 onwards.
- No new V1 deployments: August 28, 2024 - V1 creation will be stopped completely for all customers 28 August 2024 onwards.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2023-04-01`.

## 2.29.0 (2023-07-28)

### Bugs Fixed

- Fixed a bug that `priority` wasn't set for path-based request routing rules when creating V2 Application Gateways.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2023-02-01`.

## 2.28.0 (2023-06-25)

### Features Added

- Supported `WebApplicationFirewallPolicy` for Web Application Firewall Policy.
- Supported associating `ApplicationGateway` with `WebApplicationFirewallPolicy`.
- Deprecated `withWebApplicationFirewall` in `ApplicationGateway` since no further investments will be made on legacy 
  WAF configuration.

## 2.27.0 (2023-05-25)

### Features Added

- Supported `withNatGateway` in `Subnet`.

### Breaking Changes

- Removed `DRAIN` from class `LoadBalancerBackendAddressAdminState`.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2022-11-01`.

## 2.26.0 (2023-04-21)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.25.0 (2023-03-24)

### Bugs Fixed

- Fixed a bug that `listAvailablePrivateIPAddresses` in `Subnet` throws NPE when user has no permission.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2022-09-01`.

## 2.24.0 (2023-02-17)

### Bugs Fixed

- Fixed a bug that updating source/destination of `NetworkSecurityGroup` rules would fail when from application security group to ip addresses/service tags.

## 2.23.0 (2023-01-27)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.22.0 (2022-12-23)

### Other Changes

- Remove validation for properties `selector` and `selectorMatchOperator` from `ApplicationGatewayFirewallExclusion` to support `Equals any` operator.

#### Dependency Updates

- Updated `api-version` to `2022-07-01`.

## 2.21.0 (2022-11-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.20.0 (2022-10-26)

### Features Added

- Introduced new top-level properties on the Public Ip Resource which allows customers to enable DDoS Protection as for a new feature called DDoS Per-IP SKU.

### Breaking Changes

- Removed properties from Legacy Custom Policy Resource. The feature was never released to customer.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2022-05-01`.

## 2.19.0 (2022-09-23)

### Breaking Changes

- Since `2.10.0` (`api-version`:`2021-05-01`), `PublicIpAddress` of `Basic` Sku no longer supported configuring with Availability Zone.

## 2.18.0 (2022-08-26)

### Features Added

- Supported setting default `WebApplicationFirewall` when selected `ApplicationGatewayTier` is `ApplicationGatewayTier.WAF_v2`.

### Breaking Changes

- Rename class `ExplicitProxySettings` to `ExplicitProxy`.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2022-01-01`.

## 2.17.0 (2022-07-25)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.16.0 (2022-06-24)

### Features Added

- Supported `priority` in `ApplicationGatewayRequestRoutingRule`.

### Breaking Changes

- Renamed class `OrderByOrder` to `FirewallPolicyIdpsQuerySortOrder`.
- Renamed class `SingleQueryResultDirection` to `FirewallPolicyIdpsSignatureDirection`.
- Renamed class `SingleQueryResultMode` to `FirewallPolicyIdpsSignatureMode`.
- Renamed class `SingleQueryResultSeverity` to `FirewallPolicyIdpsSignatureSeverity`.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2021-08-01`.

## 2.15.0 (2022-05-25)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.14.0 (2022-04-11)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.13.0 (2022-03-11)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.12.0 (2022-02-14)

### Features Added

- Supported wildcard hostname in `ApplicationGateway` listener.
- Supported `withHostnames()` and `hostnames()` in `HasHostname`.

## 2.11.0 (2022-01-17)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources

## 2.10.0 (2021-11-22)

### Features Added

- Supported `getByVirtualMachineScaleSetInstanceIdAsync()` in `NetworkInterfaces`.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2021-05-01`.

## 2.9.0 (2021-10-21)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources

## 2.8.0 (2021-09-15)

### Dependency Updates

- Updated `api-version` to `2021-03-01`.

### Features Added

- Supported `LoadBalancerOutboundRule` for `LoadBalancer`.

### Breaking Changes

- Removed unused class `NetworkOperationStatus`, `VirtualHubEffectiveRoute`.

## 2.7.0 (2021-08-12)

### Dependency Updates

- Updated core dependency from resources

## 2.6.0 (2021-06-18)

- Updated `api-version` to `2021-02-01`
- Supported multiple `ApplicationSecurityGroup` in rules of `NetworkSecurityGroup`.

## 2.5.0 (2021-05-28)
- Updated `api-version` to `2020-11-01`
- Supported `NetworkProfile`

## 2.4.0 (2021-04-28)

- Refreshed `api-version` `2020-08-01`
- Supported configure `ApplicationSecurityGroup` for `NetworkInterface`

## 2.3.0 (2021-03-30)

- Supported `PrivateEndpoint` and `PrivateDnsZone`

## 2.2.0 (2021-02-24)

- Updated `api-version` to `2020-08-01`
- Removed field `GCM_AES_128` and `GCM_AES_256` from class `ExpressRouteLinkMacSecCipher`
- Changed return type from `Integer` to `Long` for `ConnectionStateSnapshot::avgLatencyInMs()`, `ConnectionStateSnapshot::maxLatencyInMs()`, `ConnectionStateSnapshot::minLatencyInMs()`, `ConnectionStateSnapshot::probesFailed()`, `ConnectionStateSnapshot::probesSent()`
- Changed return type from `Integer` to `Long` for `HopLink::roundTripTimeAvg()`, `HopLink::roundTripTimeMax()`, `HopLink::roundTripTimeMin()`
- Changed return type from `Integer` to `Long` for `PacketCaptureParameters::bytesToCapturePerPacket()`, `PacketCaptureParameters::totalBytesPerSession()`
- Changed return type from `int` to `long` for `PacketCapture::bytesToCapturePerPacket()`, `PacketCapture::totalBytesPerSession()`
- Changed return type from `Resource` to `String` for `EffectiveRoutesParameters::resourceId()`

## 2.1.0 (2020-11-24)

- Updated core dependency from resources

## 2.0.0 (2020-10-19)

- Updated core dependency from resources

## 2.0.0-beta.4 (2020-09-02)

- Supported beginCreate/beginDelete for PublicIpAddress and NetworkInterface
