# Release History

## 1.0.0-beta.1 (Unreleased)

### Bugs Fixed

- Fixed `RepeatingInputStream` single-byte reads to advance the stream position, reach EOF, and honor the existing read-limit boundary.
