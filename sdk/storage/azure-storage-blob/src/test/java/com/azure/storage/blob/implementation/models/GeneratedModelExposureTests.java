// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.models;

import com.azure.core.http.HttpHeaders;
import com.azure.core.util.ExpandableStringEnum;
import com.azure.storage.blob.implementation.accesshelpers.BlobItemConstructorProxy;
import com.azure.storage.blob.implementation.accesshelpers.BlobPropertiesConstructorProxy;
import com.azure.storage.blob.implementation.util.ModelHelper;
import com.azure.storage.blob.models.BlobProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Drift guard between code-generated models and the public models that wrap them through the accessor pattern.
 * <p>
 * Regenerating from a new swagger version can add a property to a generated model (for example a new response header)
 * that is parsed but never surfaced by the public model wrapping it. Every constructor proxy in
 * {@code implementation.accesshelpers} whose {@code create} method takes a single generated model is discovered
 * automatically. For each generated property, the test sets only that property on an otherwise empty generated model,
 * wraps it exactly as the proxy does, and checks that at least one public getter returns a different value.
 * A property that changes nothing must be listed in {@code INTENTIONALLY_UNEXPOSED} with a reason; stale entries also fail.
 */
public class GeneratedModelExposureTests {
    private static final String GENERATED_PACKAGE = BlobItemInternal.class.getPackage().getName();
    private static final Class<?> ACCESS_HELPER_ANCHOR = BlobItemConstructorProxy.class;
    private static final OffsetDateTime SAMPLE_TIME = OffsetDateTime.of(2020, 1, 2, 3, 4, 5, 0, ZoneOffset.UTC);

    /*
     * Generated properties that are deliberately not surfaced by a public model, keyed by "<generated> -> <public>".
     */
    private static final Map<String, Map<String, String>> INTENTIONALLY_UNEXPOSED = new HashMap<>();

    /*
     * Raw String properties that the public layer parses and that need a valid sample.
     */
    private static final Map<String, String> STRING_SAMPLE_OVERRIDES = new HashMap<>();

    /*
     * Proxies whose create parameter can't be built generically (for example an interface) must say how to build it.
     * Each entry maps the parameter type to the generated sources that feed it and how each source is adapted.
     */
    private static final Map<Class<?>, List<Adapter<?, ?>>> ADAPTERS = new HashMap<>();

    static {
        STRING_SAMPLE_OVERRIDES.put("getXMsImmutabilityPolicyMode", "unlocked");
        STRING_SAMPLE_OVERRIDES.put("getContentRange", "bytes 0-9/35");

        Map<String, String> getProperties = new HashMap<>();
        getProperties.put("getAcceptRanges", "Transport-level header, not a blob property.");
        getProperties.put("getDate", "Response timestamp, not a blob property.");
        getProperties.put("getXMsClientRequestId", "Request correlation header, not a blob property.");
        getProperties.put("getXMsVersion", "Service version echo, not a blob property.");
        getProperties.put("getXMsOrPolicyId",
            "Exposed as getObjectReplicationDestinationPolicyId(), which reads it from the x-ms-or-* header map.");
        INTENTIONALLY_UNEXPOSED.put("BlobsGetPropertiesHeaders -> BlobProperties", getProperties);

        Map<String, String> download = new HashMap<>();
        download.put("getXMsStructuredBody", "Consumed internally by structured message content validation.");
        download.put("getXMsStructuredContentLength", "Consumed internally by structured message content validation.");
        INTENTIONALLY_UNEXPOSED.put("BlobsDownloadHeaders -> BlobDownloadHeaders", download);

        Map<String, String> downloadProperties = new HashMap<>();
        downloadProperties.put("getAcceptRanges", "Transport-level header, not a blob property.");
        downloadProperties.put("getDate", "Response timestamp, not a blob property.");
        downloadProperties.put("getXMsClientRequestId", "Request correlation header, not a blob property.");
        downloadProperties.put("getXMsVersion", "Service version echo, not a blob property.");
        downloadProperties.put("getXMsContentCrc64", "CRC64 of the downloaded range, not a blob property.");
        downloadProperties.put("getXMsDownloadHint",
            "Data-locality routing hint for the download itself; exposed on BlobDownloadHeaders.");
        downloadProperties.put("getXMsStructuredBody", "Consumed internally by structured message content validation.");
        downloadProperties.put("getXMsStructuredContentLength",
            "Consumed internally by structured message content validation.");
        INTENTIONALLY_UNEXPOSED.put("BlobsDownloadHeaders -> BlobProperties", downloadProperties);

        ADAPTERS.put(BlobPropertiesInternal.class,
            Arrays.asList(new Adapter<>(BlobsGetPropertiesHeaders.class, BlobPropertiesInternalGetProperties::new),
                new Adapter<>(BlobsDownloadHeaders.class, GeneratedModelExposureTests::downloadProperties)
                    // Download-derived properties read some headers only for ranged responses.
                    .withStartingState(headers -> headers.setContentRange("bytes 0-9/35"))));
    }

    static Stream<WrapperCase<?, ?>> wrapperCases() throws IOException, ReflectiveOperationException {
        List<WrapperCase<?, ?>> cases = new ArrayList<>();
        for (Method create : discoverWrappingProxies()) {
            Class<?> parameterType = create.getParameterTypes()[0];
            if (ADAPTERS.containsKey(parameterType)) {
                for (Adapter<?, ?> adapter : ADAPTERS.get(parameterType)) {
                    cases.add(adapter.toCase(create));
                }
            } else {
                cases.add(WrapperCase.direct(create));
            }
        }
        cases.sort(Comparator.comparing(WrapperCase::toString));
        return cases.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("wrapperCases")
    public <G, P> void everyGeneratedPropertyIsExposedOrIntentionallyUnexposed(WrapperCase<G, P> wrapperCase)
        throws ReflectiveOperationException {
        Map<String, String> remainingIgnores
            = new HashMap<>(INTENTIONALLY_UNEXPOSED.getOrDefault(wrapperCase.toString(), Collections.emptyMap()));

        List<String> unexposed = new ArrayList<>();
        List<String> staleIgnores = new ArrayList<>();
        for (Method getter : propertyGetters(wrapperCase.generatedType)) {
            Method setter = setterFor(wrapperCase.generatedType, getter);
            Object sample = sampleValue(setter.getGenericParameterTypes()[0], getter.getName(), 0);

            // A property is exposed if setting it changes the public output from any starting state.
            boolean exposed = false;
            for (Consumer<G> startingState : wrapperCase.startingStates) {
                G baselineModel = wrapperCase.newEmpty();
                startingState.accept(baselineModel);
                G model = wrapperCase.newEmpty();
                startingState.accept(model);
                setter.invoke(model, sample);
                if (returnsChangedValue(snapshot(wrapperCase, baselineModel), snapshot(wrapperCase, model))) {
                    exposed = true;
                    break;
                }
            }

            boolean ignored = remainingIgnores.remove(getter.getName()) != null;
            if (!exposed && !ignored) {
                unexposed.add(getter.getName());
            } else if (exposed && ignored) {
                staleIgnores.add(getter.getName() + " (now exposed)");
            }
        }
        remainingIgnores.keySet().forEach(missing -> staleIgnores.add(missing + " (no longer generated)"));

        if (!unexposed.isEmpty()) {
            fail(wrapperCase + ": generated properties " + unexposed + " are not surfaced by any public getter. "
                + "Expose them through the public model, or add them to INTENTIONALLY_UNEXPOSED with a reason.");
        }
        assertTrue(staleIgnores.isEmpty(), wrapperCase + ": stale INTENTIONALLY_UNEXPOSED entries " + staleIgnores);
    }

    @Test
    public void downloadRangeMustReturnAValueToCountAsExposed() {
        WrapperCase<BlobsDownloadHeaders, BlobProperties> wrapperCase
            = new WrapperCase<>(BlobsDownloadHeaders.class, BlobProperties.class,
                headers -> BlobPropertiesConstructorProxy.create(downloadProperties(headers)), Collections.emptyList());

        BlobsDownloadHeaders headers = wrapperCase.newEmpty();
        Map<String, Object> baseline = snapshot(wrapperCase, headers);
        Map<String, Object> invalid = snapshot(wrapperCase, headers.setContentRange("invalid"));
        assertFalse(returnsChangedValue(baseline, invalid), "Changing the exception is not exposure");

        Map<String, Object> valid
            = snapshot(wrapperCase, headers.setContentRange(STRING_SAMPLE_OVERRIDES.get("getContentRange")));
        assertEquals(35L, valid.get("getBlobSize"));
        assertTrue(returnsChangedValue(baseline, valid));
        assertFalse(returnsChangedValue(valid, invalid), "Losing a readable value is not exposure");
    }

    @Test
    public void intentionallyUnexposedEntriesMatchDiscoveredCases() throws IOException, ReflectiveOperationException {
        List<String> discovered = wrapperCases().map(WrapperCase::toString).collect(Collectors.toList());
        List<String> unknown = INTENTIONALLY_UNEXPOSED.keySet()
            .stream()
            .filter(key -> !discovered.contains(key))
            .sorted()
            .collect(Collectors.toList());
        assertTrue(unknown.isEmpty(), "INTENTIONALLY_UNEXPOSED has entries for unknown wrapper cases " + unknown
            + "; discovered cases are " + discovered);
    }

    /*
     * Finds every public static single-argument create method in the access helper package whose argument is a
     * generated model. Proxies that take individual values copy fields by design and are out of scope.
     */
    private static List<Method> discoverWrappingProxies() throws IOException, ReflectiveOperationException {
        List<Method> proxies = new ArrayList<>();
        for (Class<?> helper : classesInPackageOf(ACCESS_HELPER_ANCHOR)) {
            for (Method method : helper.getDeclaredMethods()) {
                if ("create".equals(method.getName())
                    && Modifier.isStatic(method.getModifiers())
                    && Modifier.isPublic(method.getModifiers())
                    && method.getParameterCount() == 1
                    && GENERATED_PACKAGE.equals(method.getParameterTypes()[0].getPackage().getName())) {
                    proxies.add(method);
                }
            }
        }
        if (proxies.isEmpty()) {
            fail("No wrapping constructor proxies discovered in " + ACCESS_HELPER_ANCHOR.getPackage().getName());
        }
        return proxies;
    }

    private static List<Class<?>> classesInPackageOf(Class<?> anchor) throws IOException, ClassNotFoundException {
        Path root;
        try {
            root = Paths.get(anchor.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (URISyntaxException e) {
            throw new IOException(e);
        }
        String packageName = anchor.getPackage().getName();
        Path packageDir = root.resolve(packageName.replace('.', '/'));
        if (!Files.isDirectory(packageDir)) {
            throw new IllegalStateException("Expected compiled classes in a directory, found " + root);
        }

        List<Class<?>> classes = new ArrayList<>();
        try (Stream<Path> files = Files.list(packageDir)) {
            for (Path file : files.collect(Collectors.toList())) {
                String fileName = file.getFileName().toString();
                if (fileName.endsWith(".class") && !fileName.contains("$")) {
                    classes.add(Class.forName(packageName + "." + fileName.substring(0, fileName.length() - 6)));
                }
            }
        }
        return classes;
    }

    private static <G, P> Map<String, Object> snapshot(WrapperCase<G, P> wrapperCase, G model) {
        P wrapped = wrapperCase.wrap(model);
        Map<String, Object> values = new TreeMap<>();
        for (Method getter : propertyGetters(wrapperCase.publicType)) {
            try {
                values.put(getter.getName(), canonicalize(getter.invoke(wrapped), 0));
            } catch (InvocationTargetException e) {
                // An incomplete model may make a getter throw. Only record successful reads.
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return values;
    }

    private static boolean returnsChangedValue(Map<String, Object> baseline, Map<String, Object> sampled) {
        return sampled.entrySet()
            .stream()
            .anyMatch(read -> !Objects.equals(baseline.get(read.getKey()), read.getValue()));
    }

    private static BlobPropertiesInternalDownload downloadProperties(BlobsDownloadHeaders headers) {
        return new BlobPropertiesInternalDownload(ModelHelper.populateBlobDownloadHeaders(headers, null));
    }

    private static List<Method> propertyGetters(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
            .filter(m -> Modifier.isPublic(m.getModifiers()) && !Modifier.isStatic(m.getModifiers()))
            .filter(m -> m.getParameterCount() == 0 && m.getReturnType() != void.class)
            .filter(m -> m.getName().startsWith("get") || m.getName().startsWith("is") || m.getName().startsWith("has"))
            .sorted(Comparator.comparing(Method::getName))
            .collect(Collectors.toList());
    }

    private static Method setterFor(Class<?> type, Method getter) throws NoSuchMethodException {
        String property = getter.getName().substring(getter.getName().startsWith("is") ? 2 : 3);
        try {
            return type.getMethod("set" + property, getter.getReturnType());
        } catch (NoSuchMethodException e) {
            // Some generated boolean properties keep the "Is" prefix on the setter, for example setIsSealed.
            return type.getMethod("setIs" + property, getter.getReturnType());
        }
    }

    private static Object sampleValue(Type genericType, String getterName, int depth)
        throws ReflectiveOperationException {
        Class<?> type = rawType(genericType);
        if (type == String.class) {
            return STRING_SAMPLE_OVERRIDES.getOrDefault(getterName, "sample-" + getterName);
        } else if (type == OffsetDateTime.class) {
            return SAMPLE_TIME;
        } else if (type == Long.class || type == long.class) {
            return 12345L;
        } else if (type == Integer.class || type == int.class) {
            return 123;
        } else if (type == Boolean.class || type == boolean.class) {
            return Boolean.TRUE;
        } else if (type == byte[].class) {
            return new byte[] { 1, 2, 3 };
        } else if (Map.class.isAssignableFrom(type)) {
            // Shaped like a source-side x-ms-or-{policy}_{rule} entry so the object replication parser accepts it.
            return Collections.singletonMap("policy1_rule1", "complete");
        } else if (List.class.isAssignableFrom(type) && genericType instanceof ParameterizedType) {
            Type elementType = ((ParameterizedType) genericType).getActualTypeArguments()[0];
            return Collections.singletonList(sampleValue(elementType, getterName, depth + 1));
        } else if (type.isEnum()) {
            return type.getEnumConstants()[0];
        } else if (ExpandableStringEnum.class.isAssignableFrom(type)) {
            return type.getMethod("fromString", String.class).invoke(null, "sample-" + getterName);
        } else if (GENERATED_PACKAGE.equals(type.getPackage().getName()) && depth < 3) {
            // A nested generated model, fully populated so that its wrapper has something to surface.
            Object nested = newInstance(type);
            for (Method nestedGetter : propertyGetters(type)) {
                Method setter = setterFor(type, nestedGetter);
                setter.invoke(nested,
                    sampleValue(setter.getGenericParameterTypes()[0], nestedGetter.getName(), depth + 1));
            }
            return nested;
        }
        throw new IllegalStateException("No sample value for type " + genericType.getTypeName() + " used by "
            + getterName + "; add one to GeneratedModelExposureTests.sampleValue.");
    }

    private static Class<?> rawType(Type type) {
        return type instanceof ParameterizedType ? (Class<?>) ((ParameterizedType) type).getRawType() : (Class<?>) type;
    }

    private static Object newInstance(Class<?> type) throws ReflectiveOperationException {
        try {
            return type.getConstructor().newInstance();
        } catch (NoSuchMethodException e) {
            return type.getConstructor(HttpHeaders.class).newInstance(new HttpHeaders());
        }
    }

    /*
     * Converts a getter's result into a value with stable equality. Public getters may return a fresh instance of a
     * type without equals (for example BlobImmutabilityPolicy), which is compared through its own getters instead.
     */
    private static Object canonicalize(Object value, int depth)
        throws InvocationTargetException, IllegalAccessException {
        if (value == null
            || value instanceof String
            || value instanceof Number
            || value instanceof Boolean
            || value instanceof Enum
            || value instanceof ExpandableStringEnum
            || value instanceof OffsetDateTime) {
            return value;
        } else if (value instanceof byte[]) {
            return Arrays.toString((byte[]) value);
        } else if (value instanceof Map) {
            Map<String, Object> canonical = new TreeMap<>();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                canonical.put(String.valueOf(entry.getKey()), canonicalize(entry.getValue(), depth + 1));
            }
            return canonical;
        } else if (value instanceof Collection) {
            List<Object> canonical = new ArrayList<>();
            for (Object element : (Collection<?>) value) {
                canonical.add(canonicalize(element, depth + 1));
            }
            return canonical;
        } else if (declaresEquals(value.getClass()) || depth > 3) {
            return value;
        }

        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("@type", value.getClass().getName());
        for (Method getter : propertyGetters(value.getClass())) {
            fields.put(getter.getName(), canonicalize(getter.invoke(value), depth + 1));
        }
        return fields;
    }

    private static boolean declaresEquals(Class<?> type) {
        try {
            return type.getMethod("equals", Object.class).getDeclaringClass() != Object.class;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    private static Object invoke(Method create, Object argument) {
        try {
            return create.invoke(null, argument);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * How a proxy whose parameter can't be built generically is fed from one generated source.
     */
    static final class Adapter<G, I> {
        private final Class<G> generatedType;
        private final Function<G, I> adapt;
        private final List<Consumer<G>> startingStates = new ArrayList<>(Collections.singletonList(model -> {
        }));

        Adapter(Class<G> generatedType, Function<G, I> adapt) {
            this.generatedType = generatedType;
            this.adapt = adapt;
        }

        /*
         * Adds a starting state, besides the empty model, from which each property is also checked. Use it when the
         * public layer reads a property only in combination with another one.
         */
        Adapter<G, I> withStartingState(Consumer<G> startingState) {
            startingStates.add(startingState);
            return this;
        }

        WrapperCase<G, Object> toCase(Method create) {
            return new WrapperCase<>(generatedType, create.getReturnType(),
                generated -> invoke(create, adapt.apply(generated)), startingStates);
        }
    }

    /**
     * One generated model wrapped into one public model.
     */
    static final class WrapperCase<G, P> {
        private final Class<G> generatedType;
        private final Class<P> publicType;
        private final Function<G, P> wrap;
        private final List<Consumer<G>> startingStates;

        @SuppressWarnings("unchecked")
        WrapperCase(Class<G> generatedType, Class<?> publicType, Function<G, ?> wrap,
            List<Consumer<G>> startingStates) {
            this.generatedType = generatedType;
            this.publicType = (Class<P>) publicType;
            this.wrap = (Function<G, P>) wrap;
            this.startingStates = startingStates;
        }

        @SuppressWarnings("unchecked")
        static WrapperCase<Object, Object> direct(Method create) {
            Class<Object> generatedType = (Class<Object>) create.getParameterTypes()[0];
            if (generatedType.isInterface() || Modifier.isAbstract(generatedType.getModifiers())) {
                throw new IllegalStateException(create.getDeclaringClass().getSimpleName() + ".create takes "
                    + generatedType.getSimpleName() + ", which can't be built generically. Register how to build it "
                    + "in GeneratedModelExposureTests.ADAPTERS.");
            }
            return new WrapperCase<>(generatedType, create.getReturnType(), generated -> invoke(create, generated),
                Collections.singletonList(model -> {
                }));
        }

        @SuppressWarnings("unchecked")
        G newEmpty() {
            try {
                return (G) newInstance(generatedType);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Can't create an empty " + generatedType.getName()
                    + "; it needs a public no-arg or HttpHeaders constructor, or an entry in ADAPTERS.", e);
            }
        }

        P wrap(G generated) {
            return wrap.apply(generated);
        }

        @Override
        public String toString() {
            return generatedType.getSimpleName() + " -> " + publicType.getSimpleName();
        }
    }
}
