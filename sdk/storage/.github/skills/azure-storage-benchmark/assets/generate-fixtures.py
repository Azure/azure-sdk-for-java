# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

"""Regenerate the synthetic benchmark fixtures with PyArrow 26.0.1."""

import argparse
import base64
import gzip
from pathlib import Path

import pyarrow as pa


def write_page(template, path, batches, start=0, marker=""):
    metadata = dict(template.schema.metadata or {})
    metadata[b"NextMarker"] = marker.encode("ascii")
    metadata[b"NumberOfRecords"] = str(sum(batches)).encode("ascii")
    schema = template.schema.with_metadata(metadata)
    sink = pa.BufferOutputStream()
    with pa.ipc.new_stream(sink, schema) as writer:
        for rows in batches:
            columns = list(template.take(pa.array([0] * rows, type=pa.int64())).columns)
            name_index = schema.get_field_index("Name")
            columns[name_index] = pa.array(
                [f"blob-{i}" for i in range(start, start + rows)], type=schema.field(name_index).type
            )
            batch = pa.RecordBatch.from_arrays(columns, schema=schema)
            writer.write_batch(batch)
            start += rows
    path.write_bytes(gzip.compress(sink.getvalue().to_pybytes(), mtime=0))


def write_fixtures(golden, output, decoders, listings):
    with pa.ipc.open_stream(base64.b64decode(golden.read_bytes())) as reader:
        template = reader.read_next_batch().slice(0, 1)
    output.mkdir(parents=True, exist_ok=True)
    for layout in decoders:
        batches = []
        for part in layout.split("+"):
            size, _, count = part.partition("x")
            batches.extend([int(size)] * int(count or "1"))
        write_page(template, output / f"{layout}-single.arrow.gz", batches)
    for listing in listings:
        rows, pages = map(int, listing.split("x"))
        prefix = listing if pages > 2 else str(rows)
        for i in range(pages):
            page = "single" if pages == 1 else "first" if i == 0 else "last" if i == pages - 1 else f"page{i+1}"
            marker = f"page{i+2}" if i + 1 < pages else ""
            write_page(template, output / f"{prefix}-{page}.arrow.gz", [rows], i * rows, marker)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("golden", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--decoders", default="5,5000")
    parser.add_argument("--listings", default="5x2,5000x2")
    args = parser.parse_args()
    write_fixtures(args.golden, args.output, list(filter(None, args.decoders.split(","))),
                   list(filter(None, args.listings.split(","))))
