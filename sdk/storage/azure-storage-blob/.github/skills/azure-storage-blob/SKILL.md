---
name: azure-storage-blob
description: 'Test guidance for azure-storage-blob: use WireTapHttpClient to fake or observe HTTP traffic in unit tests. WHEN: write azure-storage-blob test; mock HttpClient in azure-storage-blob tests; fake azure-storage-blob service response; assert azure-storage-blob request headers; offline azure-storage-blob test.'
---

# azure-storage-blob -- Package Skill

## Common Pitfalls

- **Don't hand-roll request capture.** To see what a client sent, use `WireTapHttpClient`
  (`sdk/storage/azure-storage-common/src/test-shared/java/com/azure/storage/common/test/shared/http/WireTapHttpClient.java`,
  on the test classpath through the `azure-storage-common` test jar). Don't write an `AtomicReference<HttpRequest>` or a
  custom `HttpClient` that records requests; reviewers ask for `WireTapHttpClient` instead.
- **`getLastRequest()` keeps only the last request.** For operations that send several requests (retries, session
  creation, chunked transfers), use `getRequestCount()` or the constructor that takes a `Consumer<HttpRequest>`.
- **Account-level requests have an empty URL path, not `/`.** A fake service must not assume
  `request.getUrl().getPath()` starts with `/`; for example, `listBlobContainers` arrives with path `""` and query
  `comp=list`.
- **`listBlobs` requests Apache Arrow by default.** A fake that answers `comp=list` with XML only exercises the XML
  fallback. Arrow parsing is covered by `BlobListArrowGoldenDecodeTests` and the fixtures in `src/test/resources/arrow/`.

## Faking HTTP in Tests

| Goal | Use |
|---|---|
| Offline test against a fake service | `new WireTapHttpClient(request -> Mono.just(respond(request)))`, then assert on `getLastRequest()` |
| See the final headers a recorded or live test sends, after every pipeline policy | `new WireTapHttpClient(getHttpClient(), request -> { ... })` |
| A test where no request should be sent (builder validation) | `NoOpHttpClient` |

For an existing offline example, see `SessionTests.bearerFallbackTransport` in
`src/test/java/com/azure/storage/blob/implementation/util/SessionTests.java`: it wraps a fake transport returning
`MockHttpResponse` in `WireTapHttpClient`.

Keep a custom transport only when the test must control *when* a response completes (the `Sinks`-based in-flight tests
in `ContainerSessionProviderCacheTests`) or must inspect *responses* rather than requests (`BuilderHelperTests`).
