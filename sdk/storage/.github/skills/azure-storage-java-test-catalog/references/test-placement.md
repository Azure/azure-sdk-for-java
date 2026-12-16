# Test placement

- **Existing files are the default.** Read the tests for the owning operation
  and client, including their sync/async counterparts and setup/cleanup.
  Service-backed tests normally belong in the established API test files:
  for example, Blob `BlobApiTests` / `BlobAsyncApiTests`, Data Lake
  `FileApiTest` / `FileAsyncApiTests`, or the existing service, container,
  file-system, directory, specialized-blob, and lease API test classes.
  Follow the actual names; not every file ends in `ApiTests`.
- **A cross-cutting option is not a reason for a new file.** Put related cases
  beside the existing operation/client coverage. A scenario that starts with
  service-client configuration and exercises derived clients can belong in
  the existing `ServiceApiTests` / `ServiceAsyncApiTests`. Do not copy a .NET
  feature-specific test-class layout into Java, or treat an older dedicated
  Java feature class as sufficient justification for another one.
- **New files are exceptions, commonly for isolated mocks.** First look for an
  existing builder, unit, or wiring test home. A separate class is appropriate
  when its fake transport or specialized fixture needs isolation and no
  existing file fits. Document which existing files were considered and the
  concrete incompatibility; convenience or feature naming is not enough.
  Mocking alone is not sufficient: use an existing builder/unit test class
  when it can own the fake transport and propagation assertions. Keep
  service-backed cases out of a mock-only class.
- **Reuse helpers, not new scaffolding.** Keep shared assertions and argument
  sources in the existing test base or established test utility when needed
  by several classes. Do not retain an otherwise empty feature test class
  just to host helpers or preserve a recording name.
- **Account for recordings before moving tests.** Class/method names,
  parameterized case order, and setup calls can determine fixture paths and
  recorded resource-variable consumption. Record the old-to-new mapping and
  follow the [recording workflow](../../azure-storage-test-recording/SKILL.md).
  Preserve every case and assertion; do not re-record unchanged interactions
  merely to accommodate a move.
