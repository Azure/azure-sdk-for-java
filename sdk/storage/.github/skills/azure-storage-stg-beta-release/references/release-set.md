## Canonical release set

The current coordinated Storage beta release set is:

```text
com.azure:azure-storage-blob
com.azure:azure-storage-blob-batch
com.azure:azure-storage-blob-changefeed
com.azure:azure-storage-blob-cryptography
com.azure:azure-storage-blob-nio
com.azure:azure-storage-common
com.azure:azure-storage-file-datalake
com.azure:azure-storage-file-share
com.azure:azure-storage-internal-avro
com.azure:azure-storage-queue
```

Treat this as a baseline, not an excuse to ignore the current repository. Before
editing, compare it with:

- the Storage entries in `eng/versioning/version_client.txt`
- the artifacts offered by the current Storage release pipeline
- the most recent coordinated Storage beta release PR

If the repository or pipeline added or removed a releasable package, stop and
show the difference before changing the release set.

`azure-storage-internal-avro` has a `CHANGELOG.md` but normally no public README
dependency snippet. `azure-storage-blob-changefeed` and
`azure-storage-blob-nio` use long-running `12.0.0-beta.<N>` version lines and
must not be versioned with the same rule as the stable-track packages.
