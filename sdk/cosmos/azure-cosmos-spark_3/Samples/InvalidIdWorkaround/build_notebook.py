#!/usr/bin/env python3
# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

"""Generate the output-free notebook from the Databricks Scala source."""

import argparse
import json
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Fail if the notebook is out of date")
    parser.add_argument("--compile-dir", type=Path, help="Write the standalone Scala target to this scratch directory")
    args = parser.parse_args()
    root = Path(__file__).resolve().parent
    source = (root / "CosmosInvalidIdWorkaround.scala").read_text(encoding="utf-8")
    blocks = source.replace("// Databricks notebook source\n", "", 1).split("// COMMAND ----------\n")
    cells = []
    compile_parts = []
    for block in blocks:
        lines = block.strip("\n").splitlines()
        if not lines:
            continue
        if lines[0].strip() == "// MAGIC %md":
            text = "\n".join(line.removeprefix("// MAGIC ").removeprefix("// MAGIC") for line in lines[1:])
            cell = {"cell_type": "markdown", "metadata": {}, "source": text.splitlines(keepends=True)}
        else:
            text = "\n".join(lines) + "\n"
            cell = {
                "cell_type": "code",
                "execution_count": None,
                "metadata": {},
                "outputs": [],
                "source": text.splitlines(keepends=True),
            }
            if "object CosmosInvalidIdWorkaround {" in text:
                compile_parts.append(text)
        cell["id"] = f"cell-{len(cells)}"
        cells.append(cell)
    assert len(compile_parts) == 1, "Expected exactly one implementation cell"
    assert any("val RUN_LIVE_DEMO = false" in "".join(c["source"]) for c in cells)
    notebook = {
        "nbformat": 4,
        "nbformat_minor": 5,
        "metadata": {
            "kernelspec": {"display_name": "Scala (Spark)", "language": "scala", "name": "scala"},
            "language_info": {"name": "scala", "version": "2.12"},
        },
        "cells": cells,
    }
    output = root / "CosmosInvalidIdWorkaround.ipynb"
    if args.check:
        if json.loads(output.read_text(encoding="utf-8")) != notebook:
            raise SystemExit("Notebook differs from Scala source; run build_notebook.py")
    else:
        output.write_text(json.dumps(notebook, indent=2) + "\n", encoding="utf-8")
    if args.compile_dir:
        args.compile_dir.mkdir(parents=True, exist_ok=True)
        (args.compile_dir / "NotebookCheck.scala").write_text(compile_parts[0], encoding="utf-8")
    print(f"Notebook {'checked' if args.check else 'generated'}: {len(cells)} cells, live disabled, no outputs.")


if __name__ == "__main__":
    main()
