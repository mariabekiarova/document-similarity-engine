# DocSimilarity Engine
[![Continuous Integration on main](https://github.com/mariabekiarova/document-similarity-engine/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/mariabekiarova/document-similarity-engine/actions/workflows/ci.yml?query=branch%3Amain)

A Java 21 and Spring Boot REST API for **lexical document similarity**. Compare vocabulary, word frequency or token order, find a shared passage, or rank a collection. The Unicode-aware scoring engine also works without Spring.

<kbd>Java 21</kbd> <kbd>Spring Boot 4.2.0</kbd> <kbd>Maven 3.9.16</kbd> <kbd>JUnit Jupiter 6.1.3</kbd> <kbd>OpenAPI 3.1</kbd> <kbd>JMH 1.37</kbd>

[Run locally](#run-locally) · [API guide](docs/API.md) · [Examples](docs/DEMO.md) · [Benchmarks](docs/BENCHMARKS.md) · [CI results](docs/CI.md)

## See it in action

How similar are **Java Python SQL** and **Java Python React**? They share two of four distinct words, so Jaccard returns **0.5**. The response also reports the token count for each input.

![Swagger UI executes a Jaccard comparison and returns HTTP 200 with a score of 0.5](docs/images/jaccard-comparison.jpg)

[All six operations in Swagger UI](docs/images/swagger-overview.jpg) · [Three candidates ranked, top two returned](docs/images/reference-ranking.jpg)

## Choosing a comparison

Compare `Java Java Python` with `Java Python Python`. Jaccard gives **1.0** because the vocabularies match. Cosine gives **0.8** because word frequencies differ. LCS matches two tokens in order, giving **2/3**. The longest consecutive match is **Java Python**.

| Operation | Measures | Order matters | Repeats matter | Time | Working space |
| --- | --- | :---: | :---: | --- | --- |
| Jaccard | Distinct tokens shared / distinct tokens in either text | No | No | Expected O(n + m) | O(u + v) |
| Cosine | Cosine of the angle between token frequency vectors | No | Yes | Expected O(n + m) | O(u + v) |
| Longest common subsequence (LCS) | Twice the ordered match length / total tokens, allowing gaps | Yes | Yes | O(nm) | O(min(n, m)) |
| Longest contiguous passage | One longest uninterrupted run, its tokens and both start positions | Yes | Yes | O(nm) | O(min(n, m)) |

Here n and m count tokens, u and v count distinct tokens. Costs cover scoring nonempty prepared sequences with bounded token comparison costs. Passage output also takes space proportional to the match length. The three scores range from 0 to 1 and return 0 if either token list is empty. [Formulas and edge cases](docs/ALGORITHMS.md)

- **Text processing** supports Unicode words or individual code points. Defaults apply NFC, lowercase and whitespace normalization.
- **Batch analysis** prepares each document once, then compares a reference with candidates or evaluates every unordered pair. Ties resolve by identifier. Top K limits output after scoring.
- **Resource limits** cap JSON bytes, document sizes and aggregate dynamic programming work before scoring a batch.

## Architecture

Spring Boot exposes a stateless HTTP API. The comparison and batch services use plain Java and also power a [console demo](docs/DEMO.md#run-the-independent-console-demo).

```mermaid
flowchart TD
    Client[HTTP client or Swagger UI] --> MVC[Spring Boot · Spring MVC]
    MVC -->|POST| Input[BodyGuard, request DTOs and validation]
    Input --> API[ApiController]
    MVC -->|GET| API
    API --> Services[ComparisonService and DocumentAnalysisService]
    Services --> Prep[Normalize and tokenize]
    Prep --> Score[Jaccard, cosine or LCS]
    Prep --> Match[Contiguous passage matching]
    Score -->|Batch scores via controller| Rank[Ranking and Top K]
    Score -->|Single score| Output[Response DTOs]
    Match --> Output
    Rank --> Output
    API -->|Health and metrics| Output
    Output --> JSON[JSON response]
```

[Architecture and component responsibilities](docs/ARCHITECTURE.md)

## Performance

At **2,048 prepared tokens per document**, both sequence algorithms process 4,194,304 cells. Each keeps one integer row along the shorter sequence. Its payload is 8,192 bytes here. A full 2,049 × 2,049 integer matrix would theoretically need 16,793,604 payload bytes.

| Operation | Mean time per operation | Estimated allocation per operation |
| --- | ---: | ---: |
| Jaccard | 115.5 µs | 98,779 B |
| Cosine | 111.3 µs | 98,579 B |
| LCS | 11.41 ms | 8,508 B |
| Contiguous passage | 24.55 ms | 9,009 B |

![JMH mean execution times by token count for the two hash-based and two sequence algorithms](docs/benchmarks/algorithms.svg)

These local JMH measurements use synthetic data in a warmed JVM. Allocation counts cumulative bytes per operation. Working space describes memory needed at one time. The timings exclude HTTP, JSON and preprocessing for these four operations. They do not predict server latency or concurrency capacity.

[All 34 cases and methodology](docs/BENCHMARKS.md) · [Batch scaling chart](docs/benchmarks/batches.svg) · [Measured data](docs/benchmarks/results.csv)

## Run locally

Install a **JDK 21** and run from the project root. The Maven Wrapper downloads Maven and dependencies on first use. No database, API key or separate frontend is needed. In IntelliJ IDEA, open the root `pom.xml` and select JDK 21 for both the project and Maven runner.

| Task | Windows PowerShell | Linux / macOS |
| --- | --- | --- |
| Run tests | `.\mvnw.cmd test` | `./mvnw test` |
| Build and check quality | `.\mvnw.cmd -B -ntp clean verify -Pquality` | `./mvnw -B -ntp clean verify -Pquality` |
| Build JMH separately | `.\mvnw.cmd -B -ntp -f benchmarks/pom.xml clean package` | `./mvnw -B -ntp -f benchmarks/pom.xml clean package` |

After the quality build, start the application on either platform.

```sh
java -jar target/document-similarity-engine-0.1.0-SNAPSHOT.jar
```

Open [Swagger UI](http://127.0.0.1:8080/swagger-ui.html) or [OpenAPI JSON](http://127.0.0.1:8080/v3/api-docs). The default is loopback port 8080. The screenshots use a temporary port. Stop with Ctrl+C. After the optional JMH build, list workloads with `java -jar benchmarks/target/benchmarks.jar -l`.

Verified on Windows and GitHub-hosted Ubuntu 24.04 with JDK 21. macOS remains untested.

## REST API

| Method | Path | Result |
| --- | --- | --- |
| POST | `/api/v1/comparisons` | Similarity score and token counts |
| POST | `/api/v1/passages` | Longest consecutive match or no match |
| POST | `/api/v1/analyses/reference` | Candidates ranked against a reference |
| POST | `/api/v1/analyses/pairs` | Ranked unordered pairs |
| GET | `/api/v1/metrics` | Metric properties and complexity |
| GET | `/api/v1/health` | Application availability |

Reproduce the first example in **Swagger UI → Compare two documents → Jaccard → Execute**, or send this request.

```http
POST /api/v1/comparisons HTTP/1.1
Host: 127.0.0.1:8080
Content-Type: application/json
Content-Length: 74

{"textA":"Java Python SQL","textB":"Java Python React","metric":"JACCARD"}
```

Expected response (HTTP 200)

```json
{
  "metric": "JACCARD",
  "strategy": "WORD",
  "score": 0.5,
  "tokenCountA": 3,
  "tokenCountB": 3
}
```

## Verification and project layout

The [hosted quality run](https://github.com/mariabekiarova/document-similarity-engine/actions/runs/49274871693) passed **91 tests** on Ubuntu 24.04. JaCoCo measured **98.85% line coverage** and **97.62% branch coverage** against gates of 95% and 90%. SpotBugs reported zero unsuppressed findings. [Quality review and exclusions](docs/QUALITY.md)

[GitHub Actions](https://github.com/mariabekiarova/document-similarity-engine/actions/workflows/ci.yml) runs four independent checks for build quality, secrets, dependencies and benchmark discovery. [Workflow design and local reproduction](docs/CI.md)

| Directory | Contents |
| --- | --- |
| [src/main](src/main) | Spring MVC adapters, Java core and OpenAPI examples |
| [src/test](src/test) | Algorithm, HTTP, privacy and API contract tests |
| [benchmarks](benchmarks) | Independent JMH build and workloads |
| [scripts](scripts) | Packaging, security and CI checks |
| [docs](docs) | Technical guides, measurements and [project history](docs/PROJECT_PROGRESS.md) |

## Limits and next steps

Lexical overlap cannot establish shared meaning or plagiarism. Use fictional input on loopback. The API accepts up to 8 MiB of JSON, 50 documents and 10 million aggregate LCS cells per batch. Per-request limits do not control simultaneous load. See [validation and errors](docs/API.md) and [security review](docs/SECURITY.md).

Future measurements could test whether reusing sets or frequency maps across batch comparisons reduces allocation and how different overlap patterns affect contiguous matching.

## Project origins

An academic programming exercise inspired the problem. Maria Bekiarova developed this separate portfolio implementation with AI assistance from OpenAI Codex for coding, testing, review and documentation. Academic publication rights and project licensing remain unresolved. [Provenance and attribution](docs/PUBLICATION.md)
