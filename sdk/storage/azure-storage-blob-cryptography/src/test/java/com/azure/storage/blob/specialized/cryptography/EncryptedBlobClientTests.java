// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.specialized.cryptography;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.http.NoOpHttpClient;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Context;
import com.azure.core.util.FluxUtil;
import com.azure.json.JsonProviders;
import com.azure.json.JsonWriter;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobClientBuilder;
// TODO: Re-enable when getLayout is made public.
// import com.azure.storage.blob.implementation.util.BlobLayoutRange;
import com.azure.storage.blob.models.BlobRange;
import com.azure.storage.blob.models.BlobRequestConditions;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.implementation.util.BlobGetLayoutOptions;
import com.azure.storage.blob.options.BlobDownloadToFileOptions;
import com.azure.storage.blob.options.BlobInputStreamOptions;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import com.azure.storage.blob.options.BlobUploadFromFileOptions;
import com.azure.storage.blob.options.BlockBlobOutputStreamOptions;
import com.azure.storage.blob.specialized.BlobInputStream;
import com.azure.storage.common.ParallelTransferOptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
// TODO: Re-enable when getLayout is made public.
// import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static com.azure.storage.common.test.shared.StorageCommonTestUtils.convertInputStreamToByteArray;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

public class EncryptedBlobClientTests {
    private static final String ENDPOINT = "https://account.blob.core.windows.net";
    private static final String ETAG = "0x8DABC";
    private static final byte[] LAYOUT_BODY = ("<?xml version=\"1.0\" encoding=\"utf-8\"?>"
        + "<BlobLayout><Ranges><Range Start=\"0\" End=\"99\" EndpointIndex=\"0\" /></Ranges>"
        + "<Endpoints><Endpoint Index=\"0\" Value=\"https://host-a:443\" /></Endpoints></BlobLayout>")
            .getBytes(StandardCharsets.UTF_8);
    private static final String REQUIRES_ENCRYPTION_MESSAGE
        = "'requiresEncryption' set to true but downloaded data is not encrypted.";
    private static final byte[] PLAINTEXT
        = "plaintext blob content without client-side encryption metadata".getBytes(StandardCharsets.UTF_8);
    private static final BlobRange RANGE = new BlobRange(4, 16L);
    private static final String OUTPUT_FILE = "download.bin";

    @Test
    void applyETagLockCreatesConditionsAndQuotesETag() {
        BlobRequestConditions conditions = EncryptedBlobClient.applyETagLock(null, "0x8DABC");

        assertEquals("\"0x8DABC\"", conditions.getIfMatch());
    }

    @Test
    void applyETagLockReusesConditionsAndPreservesOtherValues() {
        BlobRequestConditions conditions = new BlobRequestConditions().setLeaseId("lease-id");

        BlobRequestConditions result = EncryptedBlobClient.applyETagLock(conditions, "\"0x8DABC\"");

        assertSame(conditions, result);
        assertEquals("\"0x8DABC\"", result.getIfMatch());
        assertEquals("lease-id", result.getLeaseId());
    }

    @Test
    void syncDownloadSendsQuotedETagLock() {
        ETagCapturingHttpClient httpClient = new ETagCapturingHttpClient();
        EncryptedBlobClient client = createBuilder(httpClient).buildEncryptedBlobClient();

        client.downloadContent();

        assertEquals("\"" + ETAG + "\"", httpClient.downloadIfMatch.get());
    }

    @Test
    void asyncDownloadSendsQuotedETagLockWhenConditionsAreOmitted() {
        ETagCapturingHttpClient httpClient = new ETagCapturingHttpClient();
        EncryptedBlobAsyncClient client = createBuilder(httpClient).buildEncryptedBlobAsyncClient();

        client.downloadContent().block();

        assertEquals("\"" + ETAG + "\"", httpClient.downloadIfMatch.get());
    }

    @Test
    void encryptedDownloadFromCopiedBlobClientStillDecrypts() throws IOException {
        byte[] plaintext = "encrypted download".getBytes(StandardCharsets.UTF_8);
        FakeKey key = new FakeKey("keyId", new byte[256]);
        EncryptedBlob encryptedBlob
            = Objects.requireNonNull(createBuilder(new NoOpHttpClient(), key).buildEncryptedBlobAsyncClient()
                .encryptBlob(Flux.just(ByteBuffer.wrap(plaintext)))
                .block());
        byte[] ciphertext = Objects
            .requireNonNull(FluxUtil.collectBytesInByteBufferStream(encryptedBlob.getCiphertextFlux()).block());

        String encryptionData = serialize(encryptedBlob.getEncryptionData());

        BlobClient blobClient = new BlobClientBuilder().endpoint(ENDPOINT)
            .containerName("container")
            .blobName("blob")
            .httpClient(new FakeBlobHttpClient(ciphertext, encryptionData, encryptionData))
            .buildClient();
        EncryptedBlobClient encryptedBlobClient
            = new EncryptedBlobClientBuilder(EncryptionVersion.V2).blobClient(blobClient)
                .key(key, "keyWrapAlgorithm")
                .buildEncryptedBlobClient();

        assertArrayEquals(plaintext, encryptedBlobClient.downloadContent().toBytes());
    }

    @ParameterizedTest
    @MethodSource("uploadPathSupplier")
    void uploadDoesNotModifyCallerMetadata(String name, UploadPath uploadPath, @TempDir Path directory)
        throws Exception {
        InMemoryBlobHttpClient httpClient = new InMemoryBlobHttpClient();
        EncryptedBlobClientBuilder builder = createBuilder(httpClient);
        Path file = Files.write(directory.resolve("upload.bin"), PLAINTEXT);
        Map<String, String> metadata = new HashMap<>(Collections.singletonMap("app", "demo"));

        // An unmodifiable view fails the upload if anything is written to the caller's map.
        uploadPath.upload(builder, file, Collections.unmodifiableMap(metadata));

        assertEquals(Collections.singletonMap("app", "demo"), metadata);
        HttpHeaders uploaded = httpClient.getUploadedMetadata("blob");
        assertEquals("demo", uploaded.getValue(HttpHeaderName.fromString("x-ms-meta-app")));
        assertNotNull(uploaded.getValue(CryptographyConstants.ENCRYPTION_METADATA_HEADER));
        assertArrayEquals(PLAINTEXT, builder.buildEncryptedBlobClient().downloadContent().toBytes());
    }

    private static Stream<Arguments> uploadPathSupplier() {
        return Stream.of(
            Arguments.of("sync uploadWithResponse",
                (UploadPath) (builder, file, metadata) -> builder.buildEncryptedBlobClient()
                    .uploadWithResponse(
                        new BlobParallelUploadOptions(BinaryData.fromBytes(PLAINTEXT)).setMetadata(metadata), null,
                        Context.NONE)),
            Arguments.of("async uploadWithResponse",
                (UploadPath) (builder, file, metadata) -> builder.buildEncryptedBlobAsyncClient()
                    .uploadWithResponse(Flux.just(ByteBuffer.wrap(PLAINTEXT)), null, null, metadata, null, null)
                    .block()),
            Arguments.of("sync uploadFromFileWithResponse",
                (UploadPath) (builder, file, metadata) -> builder.buildEncryptedBlobClient()
                    .uploadFromFileWithResponse(new BlobUploadFromFileOptions(file.toString()).setMetadata(metadata),
                        null, Context.NONE)),
            Arguments.of("getBlobOutputStream", (UploadPath) (builder, file, metadata) -> {
                try (OutputStream outputStream = builder.buildEncryptedBlobClient()
                    .getBlobOutputStream(new BlockBlobOutputStreamOptions().setMetadata(metadata))) {
                    outputStream.write(PLAINTEXT);
                }
            }));
    }

    @Test
    void overlappingUploadsSharingMetadataCanBeDecrypted() {
        InMemoryBlobHttpClient httpClient = new InMemoryBlobHttpClient();
        EncryptedBlobClientBuilder builder = createBuilder(httpClient);
        EncryptedBlobAsyncClient first = builder.blobName("first").buildEncryptedBlobAsyncClient();
        EncryptedBlobAsyncClient second = builder.blobName("second").buildEncryptedBlobAsyncClient();
        Map<String, String> metadata = new ConcurrentHashMap<>(Collections.singletonMap("app", "demo"));
        byte[] secondPlaintext = "second blob".getBytes(StandardCharsets.UTF_8);

        // The plaintext is read after the encryption data is generated but before the blob is sent, so this runs the
        // whole second upload in the middle of the first one.
        Flux<ByteBuffer> firstData = second
            .uploadWithResponse(
                new BlobParallelUploadOptions(BinaryData.fromBytes(secondPlaintext)).setMetadata(metadata))
            .thenMany(Flux.just(ByteBuffer.wrap(PLAINTEXT)));

        StepVerifier.create(first.uploadWithResponse(new BlobParallelUploadOptions(firstData).setMetadata(metadata)))
            .expectNextCount(1)
            .verifyComplete();

        assertArrayEquals(secondPlaintext, second.downloadContent().block().toBytes());
        assertArrayEquals(PLAINTEXT, first.downloadContent().block().toBytes());
    }

    @ParameterizedTest
    @MethodSource("existingEncryptionDataSupplier")
    void uploadReplacesExistingEncryptionData(Map<String, String> metadata, List<String> existingKeys)
        throws IOException {
        InMemoryBlobHttpClient httpClient = new InMemoryBlobHttpClient();
        FakeKey key = new FakeKey("keyId", new byte[256]);
        EncryptedBlobClient client = createBuilder(httpClient, key).buildEncryptedBlobClient();
        String existingEncryptionData = serialize(encrypt(EncryptionVersion.V2, key).getEncryptionData());
        existingKeys.forEach(existingKey -> metadata.put(existingKey, existingEncryptionData));
        Map<String, String> originalMetadata = new HashMap<>(metadata);

        client.uploadWithResponse(new BlobParallelUploadOptions(BinaryData.fromBytes(PLAINTEXT)).setMetadata(metadata),
            null, Context.NONE);

        assertArrayEquals(PLAINTEXT, client.downloadContent().toBytes());
        // The name in the caller's map isn't kept, as some readers only find the encryption data by its exact name.
        assertEquals(Collections.singleton("encryptiondata"), client.getProperties().getMetadata().keySet());
        assertEquals(originalMetadata, metadata);
    }

    private static Stream<Arguments> existingEncryptionDataSupplier() {
        // Metadata names are case-insensitive, so other tools may have changed the case of the existing key.
        return Stream
            .of(Collections.singletonList("encryptiondata"), Collections.singletonList("Encryptiondata"),
                Collections.singletonList("EncryptionData"), Collections.singletonList("ENCRYPTIONDATA"),
                Arrays.asList("encryptiondata", "EncryptionData"), Arrays.asList("EncryptionData", "encryptiondata"))
            .flatMap(existingKeys -> Stream.of(Arguments.of(new HashMap<>(), existingKeys),
                Arguments.of(new LinkedHashMap<>(), existingKeys),
                Arguments.of(new TreeMap<>(String.CASE_INSENSITIVE_ORDER), existingKeys)));
    }

    // TODO: Delete when getLayout is made public; replaced by encryptedClientGetLayoutBypassesDecryption below.
    @Test
    void encryptedClientLayoutRequestBypassesDecryption() {
        EncryptedLayoutHttpClient httpClient = new EncryptedLayoutHttpClient();
        EncryptedBlobClient encryptedBlobClient = createBuilder(httpClient).buildEncryptedBlobClient();

        try (HttpResponse response = encryptedBlobClient.getHttpPipeline()
            .sendSync(new HttpRequest(HttpMethod.GET, encryptedBlobClient.getBlobUrl() + "?comp=layout"),
                Context.NONE)) {
            assertArrayEquals(LAYOUT_BODY, response.getBodyAsByteArray().block());
        }
        assertTrue(httpClient.requestUrl.get().contains("comp=layout"));
    }

    // TODO: Delete when getLayout is made public; replaced by encryptedAsyncClientGetLayoutBypassesDecryption below.
    @Test
    void encryptedAsyncClientLayoutRequestBypassesDecryption() {
        EncryptedLayoutHttpClient httpClient = new EncryptedLayoutHttpClient();
        EncryptedBlobAsyncClient encryptedBlobClient = createBuilder(httpClient).buildEncryptedBlobAsyncClient();

        StepVerifier
            .create(encryptedBlobClient.getHttpPipeline()
                .send(new HttpRequest(HttpMethod.GET, encryptedBlobClient.getBlobUrl() + "?comp=layout"))
                .flatMap(response -> response.getBodyAsByteArray().doFinally(signal -> response.close())))
            .assertNext(body -> assertArrayEquals(LAYOUT_BODY, body))
            .verifyComplete();

        assertTrue(httpClient.requestUrl.get().contains("comp=layout"));
    }

    // TODO: Delete when getLayout is made public.
    @ParameterizedTest
    @ValueSource(classes = { EncryptedBlobClient.class, EncryptedBlobAsyncClient.class })
    void encryptedClientsDoNotExposeGetLayout(Class<?> clientClass) {
        assertThrows(NoSuchMethodException.class, () -> clientClass.getMethod("getLayout", BlobGetLayoutOptions.class));
        assertThrows(NoSuchMethodException.class,
            () -> clientClass.getMethod("getLayout", BlobGetLayoutOptions.class, Context.class));
    }

    // TODO: Re-enable when getLayout is made public.
    // @Test
    // void encryptedClientGetLayoutBypassesDecryption() {
    //     EncryptedLayoutHttpClient httpClient = new EncryptedLayoutHttpClient();
    //     EncryptedBlobClient encryptedBlobClient = createBuilder(httpClient).buildEncryptedBlobClient();
    //
    //     BlobLayoutRange layoutRange
    //         = encryptedBlobClient.getLayout(null).stream().findFirst().orElseThrow(AssertionError::new);
    //
    //     assertEquals(URI.create("https://host-a:443"), layoutRange.getEndpoint());
    //     assertTrue(httpClient.requestUrl.get().contains("comp=layout"));
    // }

    // TODO: Re-enable when getLayout is made public.
    // @Test
    // void encryptedAsyncClientGetLayoutBypassesDecryption() {
    //     EncryptedLayoutHttpClient httpClient = new EncryptedLayoutHttpClient();
    //     EncryptedBlobAsyncClient encryptedBlobClient = createBuilder(httpClient).buildEncryptedBlobAsyncClient();
    //
    //     StepVerifier.create(encryptedBlobClient.getLayout(null).next())
    //         .assertNext(layoutRange -> assertEquals(URI.create("https://host-a:443"), layoutRange.getEndpoint()))
    //         .verifyComplete();
    //
    //     assertTrue(httpClient.requestUrl.get().contains("comp=layout"));
    // }

    @ParameterizedTest(name = "{0}")
    @MethodSource("downloadPathSupplier")
    void unencryptedBlobIsRejectedWhenEncryptionRequired(String name, BlobRange ignoredRange, DownloadPath path,
        @TempDir Path tempDir) {
        EncryptedBlobClientBuilder builder
            = createBuilder(new FakeBlobHttpClient(PLAINTEXT, null, null)).requiresEncryption(true);

        Throwable thrown = assertThrows(Throwable.class, () -> path.download(builder, tempDir));

        assertRequiresEncryptionFailure(thrown);
        assertTrue(Files.notExists(tempDir.resolve(OUTPUT_FILE)), "Plaintext must not be left on disk.");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("downloadPathSupplier")
    void unencryptedBlobIsReturnedWhenEncryptionNotRequired(String name, BlobRange range, DownloadPath path,
        @TempDir Path tempDir) throws Exception {
        EncryptedBlobClientBuilder builder = createBuilder(new FakeBlobHttpClient(PLAINTEXT, null, null));

        assertArrayEquals(slice(PLAINTEXT, range), path.download(builder, tempDir));
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("encryptedDownloadPathSupplier")
    void encryptedBlobIsDecryptedWhenEncryptionRequired(EncryptionVersion version, String name, BlobRange range,
        DownloadPath path, @TempDir Path tempDir) throws Exception {
        FakeKey key = new FakeKey("keyId", new byte[256]);
        EncryptedBlob encryptedBlob = encrypt(version, key);
        byte[] ciphertext = Objects
            .requireNonNull(FluxUtil.collectBytesInByteBufferStream(encryptedBlob.getCiphertextFlux()).block());
        String encryptionData = serialize(encryptedBlob.getEncryptionData());
        EncryptedBlobClientBuilder builder
            = createBuilder(new FakeBlobHttpClient(ciphertext, encryptionData, encryptionData), key, version)
                .requiresEncryption(true);

        assertArrayEquals(slice(PLAINTEXT, range), path.download(builder, tempDir));
    }

    @Test
    void rangedDownloadSurfacesServiceErrorWhenEncryptionRequired() {
        FakeBlobHttpClient httpClient = new FakeBlobHttpClient(PLAINTEXT, null, null).failDownloadsWith(412);

        BlobStorageException syncException = assertThrows(BlobStorageException.class,
            () -> createBuilder(httpClient).requiresEncryption(true)
                .buildEncryptedBlobClient()
                .downloadStreamWithResponse(new ByteArrayOutputStream(), RANGE, null, null, false, null, null));
        assertEquals(412, syncException.getStatusCode());

        BlobStorageException asyncException = assertThrows(BlobStorageException.class,
            () -> createBuilder(httpClient).requiresEncryption(true)
                .buildEncryptedBlobAsyncClient()
                .downloadStreamWithResponse(RANGE, null, null, false)
                .block());
        assertEquals(412, asyncException.getStatusCode());
    }

    @Test
    void rangedDownloadRejectsMissingEncryptionDataWhenPropertiesHadEncryptionData() throws IOException {
        FakeKey key = new FakeKey("keyId", new byte[256]);
        String encryptionData = serialize(encrypt(EncryptionVersion.V2, key).getEncryptionData());
        FakeBlobHttpClient httpClient = new FakeBlobHttpClient(PLAINTEXT, encryptionData, null);

        IllegalStateException required = assertThrows(IllegalStateException.class,
            () -> createBuilder(httpClient, key).requiresEncryption(true)
                .buildEncryptedBlobClient()
                .downloadStreamWithResponse(new ByteArrayOutputStream(), RANGE, null, null, false, null, null));
        assertEquals(REQUIRES_ENCRYPTION_MESSAGE, required.getMessage());

        IllegalStateException notRequired
            = assertThrows(IllegalStateException.class, () -> createBuilder(httpClient, key).buildEncryptedBlobClient()
                .downloadStreamWithResponse(new ByteArrayOutputStream(), RANGE, null, null, false, null, null));
        assertEquals("GetProperties found encryption data, but download request did not return encryption data.",
            notRequired.getMessage());
    }

    @Test
    void rangedDownloadRejectsUnexpectedEncryptionData() throws IOException {
        FakeKey key = new FakeKey("keyId", new byte[256]);
        String encryptionData = serialize(encrypt(EncryptionVersion.V2, key).getEncryptionData());
        FakeBlobHttpClient httpClient = new FakeBlobHttpClient(PLAINTEXT, null, encryptionData);

        IllegalStateException exception
            = assertThrows(IllegalStateException.class, () -> createBuilder(httpClient, key).buildEncryptedBlobClient()
                .downloadStreamWithResponse(new ByteArrayOutputStream(), RANGE, null, null, false, null, null));
        assertEquals("GetProperties did not find encryption data, but download request returned encryption data.",
            exception.getMessage());
    }

    private static Stream<Arguments> downloadPathSupplier() {
        ParallelTransferOptions smallBlocks = new ParallelTransferOptions().setBlockSizeLong(16L);
        return Stream.of(
            Arguments.of("sync downloadContent", null,
                (DownloadPath) (builder, dir) -> builder.buildEncryptedBlobClient().downloadContent().toBytes()),
            Arguments.of("sync downloadStream", null, (DownloadPath) (builder, dir) -> {
                ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
                builder.buildEncryptedBlobClient().downloadStream(outputStream);
                return outputStream.toByteArray();
            }), Arguments.of("sync ranged downloadStreamWithResponse", RANGE, (DownloadPath) (builder, dir) -> {
                ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
                builder.buildEncryptedBlobClient()
                    .downloadStreamWithResponse(outputStream, RANGE, null, null, false, null, null);
                return outputStream.toByteArray();
            }), Arguments.of("sync openInputStream", null, (DownloadPath) (builder, dir) -> {
                try (BlobInputStream inputStream = builder.buildEncryptedBlobClient().openInputStream()) {
                    return convertInputStreamToByteArray(inputStream);
                }
            }), Arguments.of("sync ranged openInputStream", RANGE, (DownloadPath) (builder, dir) -> {
                try (BlobInputStream inputStream = builder.buildEncryptedBlobClient()
                    .openInputStream(new BlobInputStreamOptions().setRange(RANGE))) {
                    return convertInputStreamToByteArray(inputStream);
                }
            }), Arguments.of("sync downloadToFile", null, (DownloadPath) (builder, dir) -> {
                Path file = dir.resolve(OUTPUT_FILE);
                builder.buildEncryptedBlobClient().downloadToFile(file.toString());
                return Files.readAllBytes(file);
            }), Arguments.of("sync ranged downloadToFile", RANGE, (DownloadPath) (builder, dir) -> {
                Path file = dir.resolve(OUTPUT_FILE);
                builder.buildEncryptedBlobClient()
                    .downloadToFileWithResponse(new BlobDownloadToFileOptions(file.toString()).setRange(RANGE), null,
                        null);
                return Files.readAllBytes(file);
            }), Arguments.of("sync chunked downloadToFile", null, (DownloadPath) (builder, dir) -> {
                Path file = dir.resolve(OUTPUT_FILE);
                builder.buildEncryptedBlobClient()
                    .downloadToFileWithResponse(
                        new BlobDownloadToFileOptions(file.toString()).setParallelTransferOptions(smallBlocks), null,
                        null);
                return Files.readAllBytes(file);
            }),
            Arguments.of("async downloadContent", null,
                (DownloadPath) (builder, dir) -> Objects
                    .requireNonNull(builder.buildEncryptedBlobAsyncClient().downloadContent().block())
                    .toBytes()),
            Arguments.of("async ranged downloadStreamWithResponse", RANGE,
                (DownloadPath) (builder, dir) -> builder.buildEncryptedBlobAsyncClient()
                    .downloadStreamWithResponse(RANGE, null, null, false)
                    .flatMap(response -> FluxUtil.collectBytesInByteBufferStream(response.getValue()))
                    .block()),
            Arguments.of("async downloadToFile", null, (DownloadPath) (builder, dir) -> {
                Path file = dir.resolve(OUTPUT_FILE);
                builder.buildEncryptedBlobAsyncClient().downloadToFile(file.toString()).block();
                return Files.readAllBytes(file);
            }), Arguments.of("async ranged downloadToFile", RANGE, (DownloadPath) (builder, dir) -> {
                Path file = dir.resolve(OUTPUT_FILE);
                builder.buildEncryptedBlobAsyncClient()
                    .downloadToFileWithResponse(new BlobDownloadToFileOptions(file.toString()).setRange(RANGE))
                    .block();
                return Files.readAllBytes(file);
            }), Arguments.of("async chunked downloadToFile", null, (DownloadPath) (builder, dir) -> {
                Path file = dir.resolve(OUTPUT_FILE);
                builder.buildEncryptedBlobAsyncClient()
                    .downloadToFileWithResponse(
                        new BlobDownloadToFileOptions(file.toString()).setParallelTransferOptions(smallBlocks))
                    .block();
                return Files.readAllBytes(file);
            }));
    }

    private static Stream<Arguments> encryptedDownloadPathSupplier() {
        return Stream.of(EncryptionVersion.V2, EncryptionVersion.V2_1)
            .flatMap(version -> downloadPathSupplier().map(arguments -> {
                Object[] values = arguments.get();
                return Arguments.of(version, values[0], values[1], values[2]);
            }));
    }

    private static void assertRequiresEncryptionFailure(Throwable thrown) {
        for (Throwable cause = thrown; cause != null; cause = cause.getCause()) {
            if (cause instanceof IllegalStateException && REQUIRES_ENCRYPTION_MESSAGE.equals(cause.getMessage())) {
                return;
            }
        }
        fail("Expected the requiresEncryption failure, but got: " + thrown, thrown);
    }

    private static byte[] slice(byte[] data, BlobRange range) {
        if (range == null) {
            return data;
        }
        return Arrays.copyOfRange(data, (int) range.getOffset(), (int) (range.getOffset() + range.getCount()));
    }

    private static EncryptedBlob encrypt(EncryptionVersion version, FakeKey key) {
        return Objects.requireNonNull(createBuilder(new NoOpHttpClient(), key, version).buildEncryptedBlobAsyncClient()
            .encryptBlob(Flux.just(ByteBuffer.wrap(PLAINTEXT)))
            .block());
    }

    private static EncryptedBlobClientBuilder createBuilder(HttpClient httpClient) {
        return createBuilder(httpClient, new FakeKey("keyId", new byte[256]));
    }

    private static EncryptedBlobClientBuilder createBuilder(HttpClient httpClient, FakeKey key) {
        return createBuilder(httpClient, key, EncryptionVersion.V2);
    }

    private static EncryptedBlobClientBuilder createBuilder(HttpClient httpClient, FakeKey key,
        EncryptionVersion version) {
        return new EncryptedBlobClientBuilder(version).endpoint(ENDPOINT)
            .containerName("container")
            .blobName("blob")
            .key(key, "keyWrapAlgorithm")
            .httpClient(httpClient);
    }

    private static String serialize(EncryptionData encryptionData) throws IOException {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            JsonWriter jsonWriter = JsonProviders.createWriter(outputStream)) {
            jsonWriter.writeJson(encryptionData).flush();
            return new String(outputStream.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static final class ETagCapturingHttpClient implements HttpClient {
        private final AtomicReference<String> downloadIfMatch = new AtomicReference<>();

        @Override
        public Mono<HttpResponse> send(HttpRequest request) {
            HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.ETAG, "\"" + ETAG + "\"")
                .set(HttpHeaderName.CONTENT_LENGTH, "0")
                .set(HttpHeaderName.fromString("x-ms-blob-type"), "BlockBlob");

            if (request.getHttpMethod() == HttpMethod.GET) {
                downloadIfMatch.set(request.getHeaders().getValue(HttpHeaderName.IF_MATCH));
            }

            return Mono.just(new MockHttpResponse(request, 200, headers, new byte[0]));
        }
    }

    @FunctionalInterface
    private interface DownloadPath {
        byte[] download(EncryptedBlobClientBuilder builder, Path directory) throws Exception;
    }

    /**
     * Serves a single blob, honoring ranged downloads. Get properties and download responses carry the given
     * encryption metadata independently, which simulates a blob overwritten between (or before) the two requests.
     */
    private static final class FakeBlobHttpClient implements HttpClient {
        private final byte[] content;
        private final String propertiesEncryptionData;
        private final String downloadEncryptionData;
        private int downloadErrorStatus;

        private FakeBlobHttpClient(byte[] content, String propertiesEncryptionData, String downloadEncryptionData) {
            this.content = content;
            this.propertiesEncryptionData = propertiesEncryptionData;
            this.downloadEncryptionData = downloadEncryptionData;
        }

        private FakeBlobHttpClient failDownloadsWith(int statusCode) {
            this.downloadErrorStatus = statusCode;
            return this;
        }

        @Override
        public Mono<HttpResponse> send(HttpRequest request) {
            HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.ETAG, "\"" + ETAG + "\"")
                .set(HttpHeaderName.fromString("x-ms-blob-type"), "BlockBlob");

            if (request.getHttpMethod() == HttpMethod.HEAD) {
                headers.set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(content.length));
                setEncryptionData(headers, propertiesEncryptionData);
                return Mono.just(new MockHttpResponse(request, 200, headers, new byte[0]));
            }

            if (downloadErrorStatus != 0) {
                byte[] error = ("<?xml version=\"1.0\" encoding=\"utf-8\"?><Error><Code>ConditionNotMet</Code>"
                    + "<Message>The condition specified using HTTP conditional header(s) is not met.</Message></Error>")
                        .getBytes(StandardCharsets.UTF_8);
                headers.set(HttpHeaderName.CONTENT_TYPE, "application/xml")
                    .set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(error.length))
                    .set(HttpHeaderName.fromString("x-ms-error-code"), "ConditionNotMet");
                return Mono.just(new MockHttpResponse(request, downloadErrorStatus, headers, error));
            }

            setEncryptionData(headers, downloadEncryptionData);
            String range = request.getHeaders().getValue(CryptographyConstants.RANGE_HEADER);
            if (range == null) {
                headers.set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(content.length));
                return Mono.just(new MockHttpResponse(request, 200, headers, content));
            }

            String[] bounds = range.substring("bytes=".length()).split("-", -1);
            int start = Integer.parseInt(bounds[0]);
            int end
                = bounds[1].isEmpty() ? content.length - 1 : Math.min(Integer.parseInt(bounds[1]), content.length - 1);
            byte[] body = Arrays.copyOfRange(content, start, end + 1);
            headers.set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(body.length))
                .set(HttpHeaderName.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + content.length);
            return Mono.just(new MockHttpResponse(request, 206, headers, body));
        }

        private static void setEncryptionData(HttpHeaders headers, String encryptionData) {
            if (encryptionData != null) {
                headers.set(CryptographyConstants.ENCRYPTION_METADATA_HEADER, encryptionData);
            }
        }
    }

    @FunctionalInterface
    private interface UploadPath {
        void upload(EncryptedBlobClientBuilder builder, Path file, Map<String, String> metadata) throws Exception;
    }

    /**
     * Stores blobs uploaded with a single request and serves them back with the metadata they were uploaded with.
     */
    private static final class InMemoryBlobHttpClient implements HttpClient {
        private final Map<String, byte[]> contents = new ConcurrentHashMap<>();
        private final Map<String, HttpHeaders> metadata = new ConcurrentHashMap<>();

        private HttpHeaders getUploadedMetadata(String blobName) {
            return metadata.get("/container/" + blobName);
        }

        @Override
        public Mono<HttpResponse> send(HttpRequest request) {
            String path = request.getUrl().getPath();
            HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.ETAG, "\"" + ETAG + "\"")
                .set(HttpHeaderName.fromString("x-ms-blob-type"), "BlockBlob");

            if (request.getHttpMethod() == HttpMethod.PUT) {
                return FluxUtil.collectBytesInByteBufferStream(request.getBody()).map(body -> {
                    HttpHeaders uploaded = new HttpHeaders();
                    request.getHeaders()
                        .stream()
                        .filter(header -> header.getName().startsWith("x-ms-meta-"))
                        .forEach(
                            header -> uploaded.set(HttpHeaderName.fromString(header.getName()), header.getValue()));
                    metadata.put(path, uploaded);
                    contents.put(path, body);
                    return new MockHttpResponse(request, 201, headers, new byte[0]);
                });
            }

            byte[] content = contents.get(path);
            headers.setAllHttpHeaders(metadata.get(path))
                .set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(content.length));
            return Mono.just(new MockHttpResponse(request, 200, headers,
                request.getHttpMethod() == HttpMethod.HEAD ? new byte[0] : content));
        }
    }

    private static final class EncryptedLayoutHttpClient implements HttpClient {
        private final AtomicReference<String> requestUrl = new AtomicReference<>();

        @Override
        public Mono<HttpResponse> send(HttpRequest request) {
            requestUrl.set(request.getUrl().toString());
            HttpHeaders headers
                = new HttpHeaders().set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(LAYOUT_BODY.length))
                    .set(HttpHeaderName.CONTENT_TYPE, "application/xml")
                    .set(CryptographyConstants.ENCRYPTION_METADATA_HEADER, "encryption metadata");
            return Mono.just(new MockHttpResponse(request, 200, headers, LAYOUT_BODY));
        }
    }
}
