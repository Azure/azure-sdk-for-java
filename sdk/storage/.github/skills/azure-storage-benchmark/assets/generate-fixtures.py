# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

"""Regenerate the synthetic benchmark fixtures with PyArrow 26.0.1."""

import argparse
import base64
import gzip
from pathlib import Path

import pyarrow as pa


def write_fixtures(golden: Path, output: Path) -> None:
    with pa.ipc.open_stream(base64.b64decode(golden.read_bytes())) as reader:
        template = reader.read_next_batch().slice(0, 1)

    output.mkdir(parents=True, exist_ok=True)
    for rows in (5, 5000):
        repeated = template.take(pa.array([0] * rows))
        for page in ("single", "first", "last"):
            start = rows if page == "last" else 0
            metadata = dict(template.schema.metadata or {})
            metadata[b"NextMarker"] = b"page2" if page == "first" else b""
            metadata[b"NumberOfRecords"] = str(rows).encode("ascii")
            schema = template.schema.with_metadata(metadata)
            columns = list(repeated.columns)
            name_index = schema.get_field_index("Name")
            columns[name_index] = pa.array(
                [f"blob-{i}" for i in range(start, start + rows)], type=schema.field(name_index).type
            )
            batch = pa.RecordBatch.from_arrays(columns, schema=schema)
            sink = pa.BufferOutputStream()
            with pa.ipc.new_stream(sink, schema) as writer:
                writer.write_batch(batch)
            payload = sink.getvalue().to_pybytes()
            (output / f"{rows}-{page}.arrow.gz").write_bytes(gzip.compress(payload, mtime=0))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("golden", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    write_fixtures(args.golden, args.output)
