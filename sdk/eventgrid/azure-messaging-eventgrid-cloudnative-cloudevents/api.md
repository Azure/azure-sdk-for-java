```java
maven {
    parent : com.azure:azure-client-sdk-parent:1.7.0
    properties : com.azure:azure-messaging-eventgrid-cloudnative-cloudevents:1.0.0-beta.2
    name : Microsoft Azure SDK for Event Grid cloud native cloud events
    description : This package contains Microsoft Azure EventGrid Cloud Native Cloud Events SDK.
    dependencies {
        // compile scope
        com.azure:azure-core 1.62.0
        com.azure:azure-messaging-eventgrid 4.33.0-beta.1
        io.cloudevents:cloudevents-api 2.2.0
    }
}
module com.azure.messaging.eventgrid.cloudnative.cloudevents {
    requires transitive com.azure.messaging.eventgrid;
    requires transitive io.cloudevents.api;
    exports com.azure.messaging.eventgrid.cloudnative.cloudevents;
}
package com.azure.messaging.eventgrid.cloudnative.cloudevents {
    public final class EventGridCloudNativeEventPublisher {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static String apiReviewSmokeTest()
        public static void sendEvent(EventGridPublisherClient<com.azure.core.models.CloudEvent> syncClient, CloudEvent event)
        public static Mono<Void> sendEventAsync(EventGridPublisherAsyncClient<com.azure.core.models.CloudEvent> asyncClient, CloudEvent event)
        public static void sendEvents(EventGridPublisherClient<com.azure.core.models.CloudEvent> syncClient, Iterable<CloudEvent> events)
        public static Mono<Void> sendEventsAsync(EventGridPublisherAsyncClient<com.azure.core.models.CloudEvent> asyncClient, Iterable<CloudEvent> events)
        public static Response<Void> sendEventsWithResponse(EventGridPublisherClient<com.azure.core.models.CloudEvent> syncClient, Iterable<CloudEvent> events, Context context)
        public static Mono<Response<Void>> sendEventsWithResponseAsync(EventGridPublisherAsyncClient<com.azure.core.models.CloudEvent> asyncClient, Iterable<CloudEvent> events)
    }
}
```
