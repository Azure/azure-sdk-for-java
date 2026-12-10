```java
maven {
    parent : com.azure:azure-client-sdk-parent:1.7.0
    properties : com.azure:azure-maps-timezone:1.0.0
    configuration {
        jacoco {
            min-line-coverage : 0.4
            min-branch-coverage : 0.2
        }
    }
    name : Azure Maps SDK Timezone Client Library
    description : This package contains Microsoft Azure SDK for Timezone Management SDK. For documentation on how to use this package, please see https://aka.ms/azsdk/java/mgmt. Azure Maps Time Zone REST APIs. Package tag 1.0-preview.
    dependencies {
        // compile scope
        com.azure:azure-json 1.5.1
        com.azure:azure-core 1.62.0
        com.azure:azure-core-http-netty 1.18.0
    }
}
module com.azure.maps.timezone {
    requires transitive com.azure.core;
    exports com.azure.maps.timezone;
    exports com.azure.maps.timezone.models;
    opens com.azure.maps.timezone.implementation to com.azure.core;
    opens com.azure.maps.timezone.models to com.azure.core;
    opens com.azure.maps.timezone.implementation.models to com.azure.core;
}
package com.azure.maps.timezone {
    @ServiceClient(builder = TimeZoneClientBuilder, isAsync = true)
    public final class TimeZoneAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        public Mono<List<IanaId>> convertWindowsTimezoneToIana(String windowsTimezoneId, String windowsTerritoryCode)
        public Mono<Response<List<IanaId>>> convertWindowsTimezoneToIanaWithResponse(String windowsTimezoneId, String windowsTerritoryCode)
        public Mono<List<IanaId>> getIanaTimezoneIds()
        public Mono<Response<List<IanaId>>> getIanaTimezoneIdsWithResponse()
        public Mono<TimeZoneIanaVersionResult> getIanaVersion()
        public Mono<Response<TimeZoneIanaVersionResult>> getIanaVersionWithResponse()
        public Mono<TimeZoneResult> getTimezoneByCoordinates(TimeZoneCoordinateOptions options)
        public Mono<Response<TimeZoneResult>> getTimezoneByCoordinatesWithResponse(TimeZoneCoordinateOptions options)
        public Mono<TimeZoneResult> getTimezoneById(TimeZoneIdOptions options)
        public Mono<Response<TimeZoneResult>> getTimezoneByIdWithResponse(TimeZoneIdOptions options)
        public Mono<List<TimeZoneWindows>> getWindowsTimezoneIds()
        public Mono<Response<List<TimeZoneWindows>>> getWindowsTimezoneIdsWithResponse()
    }
    @ServiceClient(builder = TimeZoneClientBuilder)
    public final class TimeZoneClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        public List<IanaId> convertWindowsTimezoneToIana(String windowsTimezoneId, String windowsTerritoryCode)
        public Response<List<IanaId>> convertWindowsTimezoneToIanaWithResponse(String windowsTimezoneId, String windowsTerritoryCode, Context context)
        public List<IanaId> getIanaTimezoneIds()
        public Response<List<IanaId>> getIanaTimezoneIdsWithResponse(Context context)
        public TimeZoneIanaVersionResult getIanaVersion()
        public Response<TimeZoneIanaVersionResult> getIanaVersionWithResponse(Context context)
        public TimeZoneResult getTimezoneByCoordinates(TimeZoneCoordinateOptions options)
        public Response<TimeZoneResult> getTimezoneByCoordinatesWithResponse(TimeZoneCoordinateOptions options, Context context)
        public TimeZoneResult getTimezoneById(TimeZoneIdOptions options)
        public Response<TimeZoneResult> getTimezoneByIdWithResponse(TimeZoneIdOptions options, Context context)
        public List<TimeZoneWindows> getWindowsTimezoneIds()
        public Response<List<TimeZoneWindows>> getWindowsTimezoneIdsWithResponse(Context context)
        // Non-Service Methods:
        public TimeZoneResult getTimezoneById(String timezoneId)
    }
    @ServiceClientBuilder(serviceClients = { TimeZoneClient, TimeZoneAsyncClient })
    public final class TimeZoneClientBuilder implements AzureKeyCredentialTrait<TimeZoneClientBuilder> , AzureSasCredentialTrait<TimeZoneClientBuilder> , TokenCredentialTrait<TimeZoneClientBuilder> , HttpTrait<TimeZoneClientBuilder> , ConfigurationTrait<TimeZoneClientBuilder> , EndpointTrait<TimeZoneClientBuilder> {
        public TimeZoneClientBuilder()
        @Override public TimeZoneClientBuilder addPolicy(HttpPipelinePolicy customPolicy)
        @Override public TimeZoneClientBuilder clientOptions(ClientOptions clientOptions)
        @Override public TimeZoneClientBuilder configuration(Configuration configuration)
        @Override public TimeZoneClientBuilder credential(TokenCredential tokenCredential)
        @Override public TimeZoneClientBuilder credential(AzureKeyCredential keyCredential)
        @Override public TimeZoneClientBuilder credential(AzureSasCredential sasCredential)
        @Override public TimeZoneClientBuilder endpoint(String endpoint)
        @Override public TimeZoneClientBuilder httpClient(HttpClient httpClient)
        @Override public TimeZoneClientBuilder httpLogOptions(HttpLogOptions httpLogOptions)
        @Override public TimeZoneClientBuilder pipeline(HttpPipeline pipeline)
        @Override public TimeZoneClientBuilder retryOptions(RetryOptions retryOptions)
        public TimeZoneClientBuilder retryPolicy(RetryPolicy retryPolicy)
        public TimeZoneClientBuilder serviceVersion(TimeZoneServiceVersion version)
        public TimeZoneClientBuilder timezoneClientId(String timezoneClientId)
        public TimeZoneAsyncClient buildAsyncClient()
        public TimeZoneClient buildClient()
    }
    public enum TimeZoneServiceVersion implements ServiceVersion {
        V1_0("1.0");
        public static TimeZoneServiceVersion getLatest() // returns V1_0
        @Override public String getVersion()
    }
}
package com.azure.maps.timezone.models {
    @Immutable
    public final class CountryRecord implements JsonSerializable<CountryRecord> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getCode()
        @Generated public String getName()
    }
    @Immutable
    public final class IanaId implements JsonSerializable<IanaId> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getAlias()
        @Generated public Boolean isAlias()
        @Generated public Boolean getHasZone1970Location()
        @Generated public String getId()
    }
    @Immutable
    public final class ReferenceTime implements JsonSerializable<ReferenceTime> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public ZoneOffset getDaylightSavings()
        @Generated public String getPosixTz()
        @Generated public Integer getPosixTzValidYear()
        @Generated public ZoneOffset getStandardOffset()
        @Generated public OffsetDateTime getSunrise()
        @Generated public OffsetDateTime getSunset()
        @Generated public String getTag()
        @Generated public OffsetDateTime getWallTime()
    }
    @Immutable
    public final class TimeTransition implements JsonSerializable<TimeTransition> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public ZoneOffset getDaylightSavings()
        @Generated public ZoneOffset getStandardOffset()
        @Generated public String getTag()
        @Generated public OffsetDateTime getUtcEnd()
        @Generated public OffsetDateTime getUtcStart()
    }
    public final class TimeZoneCoordinateOptions {
        public TimeZoneCoordinateOptions(GeoPosition coordinates)
        public OffsetDateTime getDaylightSavingsTime()
        public TimeZoneCoordinateOptions setDaylightSavingsTime(OffsetDateTime daylightSavingsTimeFrom)
        public Integer getDaylightSavingsTimeLastingYears()
        public TimeZoneCoordinateOptions setDaylightSavingsTimeLastingYears(Integer daylightSavingsTimeLastingYears)
        public String getLanguage()
        public TimeZoneCoordinateOptions setLanguage(String acceptLanguage)
        public GeoPosition getPosition()
        public TimeZoneCoordinateOptions setPosition(GeoPosition coordinates)
        public OffsetDateTime getTimestamp()
        public TimeZoneCoordinateOptions setTimestamp(OffsetDateTime timeStamp)
        public TimeZoneOptions getTimezoneOptions()
        public TimeZoneCoordinateOptions setTimezoneOptions(TimeZoneOptions options)
    }
    @Immutable
    public final class TimeZoneIanaVersionResult implements JsonSerializable<TimeZoneIanaVersionResult> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getVersion()
    }
    @Fluent
    public final class TimeZoneId implements JsonSerializable<TimeZoneId> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public List<String> getAliases()
        @Generated public List<CountryRecord> getCountries()
        @Generated public String getId()
        @Generated public TimeZoneNames getNames()
        @Generated public TimeZoneId setNames(TimeZoneNames names)
        @Generated public ReferenceTime getReferenceTime()
        @Generated public GeoPosition getRepresentativePoint()
        @Generated public List<TimeTransition> getTimeTransitions()
    }
    public final class TimeZoneIdOptions {
        public TimeZoneIdOptions(String timezoneId)
        public OffsetDateTime getDaylightSavingsTime()
        public TimeZoneIdOptions setDaylightSavingsTime(OffsetDateTime daylightSavingsTimeFrom)
        public Integer getDaylightSavingsTimeLastingYears()
        public TimeZoneIdOptions setDaylightSavingsTimeLastingYears(Integer daylightSavingsTimeLastingYears)
        public String getLanguage()
        public TimeZoneIdOptions setLanguage(String acceptLanguage)
        public TimeZoneOptions getOptions()
        public TimeZoneIdOptions setOptions(TimeZoneOptions options)
        public OffsetDateTime getTimestamp()
        public TimeZoneIdOptions setTimestamp(OffsetDateTime timeStamp)
        public String getTimezoneId()
        public TimeZoneIdOptions setTimezoneId(String timezoneId)
    }
    @Immutable
    public final class TimeZoneNames implements JsonSerializable<TimeZoneNames> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getDaylight()
        @Generated public String getGeneric()
        @Generated public String getISO6391LanguageCode()
        @Generated public String getStandard()
    }
    public final class TimeZoneOptions extends ExpandableStringEnum<TimeZoneOptions> {
        @Generated public static final TimeZoneOptions NONE = fromString("none");
        @Generated public static final TimeZoneOptions ZONE_INFO = fromString("zoneInfo");
        @Generated public static final TimeZoneOptions TRANSITIONS = fromString("transitions");
        @Generated public static final TimeZoneOptions ALL = fromString("all");
        @Deprecated @Generated public TimeZoneOptions()
        @Generated public static TimeZoneOptions fromString(String name)
        @Generated public static Collection<TimeZoneOptions> values()
    }
    @Immutable
    public final class TimeZoneResult implements JsonSerializable<TimeZoneResult> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public OffsetDateTime getReferenceUtcTimestamp()
        @Generated public List<TimeZoneId> getTimeZones()
        @Generated public String getVersion()
    }
    @Fluent
    public final class TimeZoneWindows implements JsonSerializable<TimeZoneWindows> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public List<String> getIanaIds()
        @Generated public String getTerritory()
        @Generated public String getWindowsId()
    }
}
```
