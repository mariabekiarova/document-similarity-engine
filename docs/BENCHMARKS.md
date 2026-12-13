# Measuring DocSimilarity Engine with JMH

## Question and scope

How does elapsed time change when both documents double in size, or when more documents enter a batch? How much does each invocation allocate? This is one local measurement campaign on synthetic text. It measures Java operations in a warmed JVM. It excludes HTTP, Spring startup, JSON and network costs.

## Build and reproduce

[OpenJDK JMH](https://github.com/openjdk/jmh) generates a timing harness at compilation. The standalone [benchmark POM](../benchmarks/pom.xml) adds the application's Java source root and compiles only the six framework-independent packages plus [EngineBench](../benchmarks/src/main/java/com/mariabekiarova/docsimilarity/bench/EngineBench.java). Maven Shade assembles the CLI with JMH as the entry point. No dependency on an installed snapshot or Spring Boot's nested JAR layout is needed. The root Maven project has no benchmark module.

From the repository root in PowerShell with a JDK 21 installation, run the following commands in order. The first run downloads build dependencies. Keep the computer otherwise idle and compare like-for-like JVM and power settings.

```powershell
.\mvnw.cmd -ntp -f benchmarks/pom.xml clean package
java -jar benchmarks/target/benchmarks.jar -f 1 -wi 0 -i 1 -r 50ms -foe true -prof gc -o benchmarks/target/smoke.log
java -jar benchmarks/target/benchmarks.jar -foe true -prof gc -rf json -rff benchmarks/target/results.json -o benchmarks/target/run.log
```

The second command is only a smoke test. It checks all workloads with one 50 ms iteration and no warm-up. Only the third command supplies measured data. JMH writes the full JSON and log under `benchmarks/target`. Save them outside the checkout before cleaning if needed. Review any raw export for identifying paths before sharing it.

## Environment and protocol

| Setting | Recorded value |
| --- | --- |
| Date and production source | 2026-12-13, Git `5af4b8736a6ef0da05153e58c8fb1455fd53c23e` with the benchmark sources accompanying this report |
| CPU | Intel Core i5-11320H @ 3.20 GHz, 4 cores, 8 logical processors |
| Memory | 15.75 GiB OS-visible, approximately 2.75 GiB free at pre-run inspection |
| OS | Windows 11 Pro 10.0.26300, amd64 |
| Runtime | Temurin OpenJDK 21.0.7+6-LTS, 64-bit Server VM |
| Build and harness | Maven Wrapper 3.9.16 distribution, JMH 1.37 |
| Fork arguments | `-Xms256m -Xmx256m -XX:+UseG1GC` |
| Execution | One worker, two fresh JVM forks per case, 34 cases |
| Warm-up per fork | 3 × 250 ms, discarded |
| Measurement per fork | 5 × 250 ms, average time in µs/op, GC profiler enabled |

JMH consumes the returned scores, strings, lists and optional passages. Trial setup builds repeatable inputs in thread-local state. Inputs are reused across iterations, including warmed string hashes. No timing thresholds run in the test suite. Values below are means of ten iteration averages. The ± values are JMH's reported 99.9% confidence half-widths. Short iterations, only two forks, warm-up effects, GC, CPU frequency changes and other processes can affect these estimates. Interpreting small differences as reliable wins would require more independent runs.

## Workloads

**Prepared tokens.** Both sequences contain n seven-character tokens. Each has n/2 distinct terms occurring exactly twice. They share n/4 distinct terms. The other half of each vocabulary is document-specific. Independent shuffles use Java Random seeds 8100 and 8101. Setup checks Jaccard = 1/3 and cosine = 1/2. Matching runs with minimum length one. Random order affects passage length and DP branches. Largest grid = 2,048² = 4,194,304 cells. Each invocation includes the implementation's input validation and any result construction.

**Text.** Trial setup repeats a short line 128 times. The ASCII line contains Blue, MOON, Cafe and 42. The Unicode line contains Синя, ЛУНА, decomposed Café, 42 and an emoji. Both include spaces, tabs, punctuation and line endings. Normalization consumes raw text with the default settings. Each tokenizer separately consumes pre-normalized text. Both yield 512 words with four distinct terms repeated 128 times. Character outputs differ in length, so the two corpora do not isolate the cost of Unicode alone.

| Corpus | Raw UTF-16 units | Normalized UTF-16 units | Code points | Distinct code points |
| --- | ---: | ---: | ---: | ---: |
| ASCII | 2,816 | 2,559 | 2,559 | 15 |
| Unicode | 3,200 | 2,815 | 2,687 | 17 |

**Batches.** Document i uses seed 8100 + i and 128 words from the same generator, separated by ordinary spaces. Each has 64 distinct terms including 32 common to every document. All pairs score 1/3. Each raw document occupies 1,023 UTF-16 units, giving 51,150 in the largest batch. The timer includes validation, identifier ordering, default normalization, WORD tokenization, Jaccard scoring and result-list construction. It excludes synthetic text creation and ranking. Each document is prepared once per invocation. Each pair still builds its own sets. The reference compares with d−1 other documents. All pairs selects each unordered pair once, halving d(d−1) directed choices.

## Measurements

[Sanitized CSV](benchmarks/results.csv) contains the means, score errors, normalized allocations and ten iteration means per case. Columns f1 and f2 identify JVM forks. Time cells below show mean ± JMH error in µs/op. Chart panels use independent vertical scales. Only measured sizes are plotted.

### Prepared sequences

![Mean time and uncertainty for the four algorithms](benchmarks/algorithms.svg)

| Tokens each | Unique each | Shared unique | Jaccard | Cosine | LCS | Contiguous |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 128 | 64 | 32 | 3.92 ± 0.14 | 4.59 ± 0.17 | 45.47 ± 2.52 | 43.72 ± 1.95 |
| 256 | 128 | 64 | 6.86 ± 0.16 | 9.29 ± 0.63 | 181.2 ± 6.84 | 193.0 ± 25.02 |
| 512 | 256 | 128 | 14.80 ± 0.78 | 18.05 ± 2.44 | 688.6 ± 41.42 | 822.9 ± 161.1 |
| 1024 | 512 | 256 | 35.73 ± 2.20 | 41.49 ± 6.09 | 2790.1 ± 304.1 | 5067.7 ± 435.4 |
| 2048 | 1024 | 512 | 115.5 ± 13.83 | 111.3 ± 14.36 | 11406.9 ± 243.9 | 24551.4 ± 615.1 |

### Allocation per prepared comparison

Mean bytes allocated per operation from gc.alloc.rate.norm, rounded to the nearest byte. The final column is a theoretical payload only, excluding array headers.

| Tokens each | Jaccard | Cosine | LCS | Contiguous | One int row (4n bytes) |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 128 | 6472 | 6288 | 593 | 641 | 512 |
| 256 | 12648 | 12464 | 1109 | 1221 | 1024 |
| 512 | 24968 | 24784 | 2146 | 2262 | 2048 |
| 1024 | 49593 | 49393 | 4186 | 4422 | 4096 |
| 2048 | 98779 | 98579 | 8508 | 9009 | 8192 |

### Preprocessing

| Corpus | Normalize raw | Word tokens | Code-point tokens |
| --- | ---: | ---: | ---: |
| ascii | 30.99 ± 0.68 | 34.75 ± 1.87 | 19.92 ± 1.34 |
| unicode | 66.89 ± 1.92 | 64.86 ± 9.52 | 23.52 ± 1.64 |

### Batch operations

![Mean batch time and uncertainty by number of documents](benchmarks/batches.svg)

| Documents | Reference pairs | Reference µs/op | All pairs | All-pairs µs/op |
| ---: | ---: | ---: | ---: | ---: |
| 5 | 4 | 139.3 ± 6.36 | 10 | 155.6 ± 3.94 |
| 10 | 9 | 284.8 ± 9.89 | 45 | 432.9 ± 26.65 |
| 20 | 19 | 581.6 ± 11.35 | 190 | 1384.0 ± 117.2 |
| 50 | 49 | 1498.5 ± 90.13 | 1225 | 7505.3 ± 726.9 |

## Interpretation

- **Hash-based scores.** From 128 to 2,048 tokens per side, Jaccard took 29.5× as long and cosine 24.2× for 16× more tokens. Both were closer to linear on the smaller sizes. Jaccard grew 3.23× on the last doubling, cosine 2.68×. Expected linear cost assumes cheap hash probes and bounded term lengths. A larger table can affect locality and allocation pressure. No hardware counters were collected to establish a cause. The last two methods' uncertainty intervals overlap at 2,048, so the small difference in means does not establish a winner.
- **Dynamic programming.** Both axes grew 16×, giving 256× more cells. LCS took approximately 251× as long (2.78 to 2.72 ns/cell). Contiguous matching took 562× as long (2.67 to 5.85 ns/cell). Its last two doublings were 6.16× and 4.84×. Both 2,048-token forks were slow (24.69 and 24.41 ms means). The algorithm also tracks match positions and resolves ties, but these data do not isolate branch, cache, compilation or scheduling effects. More than fourfold growth on one doubling does not change the O(nm) recurrence.
- **Allocation.** At 2,048 tokens each hash method allocated about 99 kB/op for two collections and associated work. Unique terms grew 16× and allocation grew about 15×. At the same size, LCS allocated 8,508 B/op and matching 9,009 B/op, consistent with one 8,192-byte integer payload plus additional allocations. Passage results also copy tokens. In contrast, the theoretical payload for a full (2,049 × 2,049) int matrix would be 16,793,604 bytes. No such matrix was measured. Allocation is cumulative bytes per operation as estimated by the GC profiler. Auxiliary space describes live working storage as inputs grow. Neither value measures peak heap usage, retained memory or total process size.
- **Preprocessing.** Unicode normalization cost 2.16× the ASCII case, word tokenization 1.87× and character tokenization 1.18×. The Unicode corpus combines different scripts, canonical composition, a supplementary symbol and a different length. No single feature can be assigned the full difference.
- **Batches.** Going from 5 to 50 documents increased reference time 10.8× and all-pairs time 48.2×. Reference pairs grew from 4 to 49. All pairs grew from 10 to 1,225 (122.5×). Preparing each document once contributes a term proportional to d. The pair count grows quadratically while shared preparation is amortized, so batch time need not follow pair count exactly. At d = 50 all pairs took 7.51 ms and allocated about 9.49 MB per invocation including preprocessing and results. These are service calls without ranking.
- **Variation.** The 512-token matcher had a wide half-width of about 20% of its mean. Jaccard at 2,048 averaged 109.45 and 121.47 µs in the two forks. Short runs with a single shuffle per size and fixed operation order cannot characterize every input distribution or machine. Re-run with more forks, longer iterations and multiple overlap patterns before tuning.

## Limits and next experiments

Retain 100,000 UTF-16 units per applicable raw document, 50 documents, 1,000,000 combined raw units, 10,000,000 aggregate DP cells and 8 MiB per HTTP JSON request. The largest sequence comparison used about 42% of the cell cap. A 50-document Jaccard batch reached the document count cap with only about 5% of the text cap. The steep DP time curve and batch allocation make independent work and size limits useful. This experiment provides no basis for raising them or declaring them sufficient.

A future load test could vary concurrent clients, text sizes, repetitions, match patterns and request mix near each limit. Collect throughput, tail latency, GC pauses and peak heap alongside rejected requests. Measure HTTP parsing and serialization separately. No concurrency, server-capacity or production-safety conclusion follows from this single-worker experiment.
