# Local JMH and reporting

Use the target package's native benchmark instructions if available. For a standalone scenario, compile
the same benchmark source separately against each revision. Never add JMH to a shipping dependency list.
Blob Arrow has a [dedicated runner](blob-arrow.md); the manual commands below are for other standalone scenarios.

## Standalone scenario

For each disposable checkout set `$module` to the absolute module directory and `$out` to a new external
directory unique to the revision. Set `$source` to the absolute path to the skill's Java benchmark asset.
Use the selected JDK for Maven, compilation and execution. Check exit codes after every command.

1. From the checkout root, run `mvn -ntp -f "$module\pom.xml" clean compile dependency:build-classpath
   "-DincludeScope=runtime" "-Dmdep.outputFile=$out\runtime.txt"`. Resolve any missing local prerequisites
   from the same revision. Do not overwrite a user's installed SDK to switch revisions.
2. Obtain the JMH test dependencies via `mvn -ntp -f sdk\core\azure-core\pom.xml dependency:build-classpath
   "-DincludeScope=test" "-Dmdep.outputFile=$out\tools.txt"`. Use the same pinned tool versions on both sides.
   Include only JMH core, its annotation processor, jopt-simple and commons-math3 from that list.
3. In PowerShell 7 compile with explicit annotation processing. Set `$filter` to the exact benchmark selector.
   Check that `-l` lists the expected method.

```powershell
$sep = [IO.Path]::PathSeparator
$tools = (Get-Content "$out\tools.txt" -Raw).Trim().Split($sep) |
    Where-Object { [IO.Path]::GetFileName($_) -match '^(jmh-core|jmh-generator-annprocess|jopt-simple|commons-math3)-\d.*\.jar$' }
$runtime = (Get-Content "$out\runtime.txt" -Raw).Trim()
$classes = Join-Path $out 'classes'
$cp = @($classes, "$module\target\classes", $runtime, ($tools -join $sep)) -join $sep
javac -cp $cp -processor org.openjdk.jmh.generators.BenchmarkProcessor -d $classes $source
if ($LASTEXITCODE) { throw 'Benchmark compilation failed' }
java -cp $cp org.openjdk.jmh.Main -l $filter
```

4. Run with the working directory and fixture paths required by the scenario. Example for the default comparison:

```powershell
java -cp $cp org.openjdk.jmh.Main $filter -foe true -f 3 -wi 5 -w 1s -i 10 -r 1s -t 1 -rf json -rff "$out\results.json"
```

Use the confirmed settings instead of the example when they differ. For profiling check `-lprof` first,
then use `-prof gc` or `-prof jfr` in a separate run with a separate destination. Keep JFR files outside
the user checkout. JDK Mission Control is optional. Do not time fixture generation, build steps or assertions.

## Report

- For paired runs take time only from the unprofiled pass and allocation only from `gc.alloc.rate.norm`
  (B/op) in the GC pass. Match by revision, repetition, benchmark and parameters, not array position.
  Show separate editable Excel charts for time and bytes per operation. Include `gc.alloc.rate` (MB/sec),
  `gc.count` and `gc.time` (ms) as context with their reported units; missing is not zero. GC totals
  depend on measurement duration; allocation rate also depends on throughput. Neither measures peak memory.

- Save the confirmed inputs, skill version, actual SHAs, fixture and harness hashes, JVM, flags, host,
  profiler, timestamps, commands, raw results and run links. Keep all output outside the repository.
  For report-only mode load existing results without running Git builds, benchmarks or pipelines.
- Match operation, units, parameters and environment before comparing. For time or allocation, savings =
  `1 - candidate / baseline`; for throughput, gain = `candidate / baseline - 1`. Mark missing or zero
  baselines unavailable. Report absolute values, JMH uncertainty and variability when available.
  Distinguish single-thread costs from concurrency and never pool profiled and unprofiled scores.
- Write a Markdown summary and machine-readable JSON. For Excel, use the spreadsheet skill when available
  to generate a disposable workbook in the session directory. Show separate native charts for throughput,
  time and allocations, plus raw data, configuration, version and source links. Verify formulas and links.
  Do not commit spreadsheets, templates or spreadsheet dependencies. Report any unavailable output.
