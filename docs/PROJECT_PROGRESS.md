# DocSimilarity Engine progress

- [x] 1. Existing application analysis — completed separately in the ChatGPT project, as reported by the project owner
- [x] 2. Project restructuring and modernization
  - [x] Isolate private materials and compare file hashes
  - [x] Configure Java 21, Maven Wrapper and JUnit Jupiter
  - [x] Verify compilation, startup output test and JAR packaging
  - [x] Establish local Git safeguards and repository instructions
- [x] 3A. Unicode normalization, tokenizers, Jaccard, cosine and pairwise comparison
- [x] 3B. Sequence matching, multiple-document analysis and ranking
- [x] 4. Core object-oriented architecture reviewed alongside Phase 3B
- [x] 5. Core algorithm and edge-case unit tests verified alongside Phase 3B
- [x] 6. Spring Boot REST API
- [x] 7. OpenAPI documentation, Swagger UI and expanded integration tests
- [x] 8. Reproducible JMH performance benchmarking
- [x] 9. Code quality and security review
- [x] 10. Continuous integration implementation and local verification
  - [x] First GitHub-hosted run on Ubuntu 24.04
- [x] 11A. Portfolio presentation and local pre-publication review
- [x] 11B. Private GitHub repository setup and first hosted verification
  - [ ] Resolve public sharing rights, attribution review and licensing
- [ ] 12. CV, LinkedIn and technical interview preparation

## Phase 11B hosted verification

The [initial push](https://github.com/mariabekiarova/document-similarity-engine/actions/runs/49273806026) and [corrected main history](https://github.com/mariabekiarova/document-similarity-engine/actions/runs/49274871693) passed all four jobs. Both quality summaries were downloaded and checked. GitHub associated all nine corrected commits with Maria Bekiarova. See [CI evidence](CI.md) and [remaining publication questions](PUBLICATION.md).

## Phase 11A preparation

The [README](../README.md) uses actual Swagger UI captures and the unchanged JMH measurements. Phase 11A ended with the repository still local.

## Phase 10 verification

The [workflow](CI.md) defines four independent jobs. Actionlint validated the configuration. Windows verification covered 91 passing tests, JaCoCo gates, SpotBugs, executable packaging, redacted Gitleaks scans, refreshed OSV scans and nine JMH methods. Hosted execution followed in Phase 11B.

## Phase 9 verification

All 91 invocations passed. [JaCoCo and SpotBugs](QUALITY.md) checks passed. [Security checks](SECURITY.md) include OSV inventories and redacted Gitleaks scans. The separate NVD update remained incomplete. The packaged application served six routes and documentation on loopback and was stopped. All nine benchmark methods were discovered.

## Phase 8 verification

The [benchmark report](BENCHMARKS.md) records 34 measured cases, two JVM forks per case and GC allocation estimates. All 81 application tests passed before and after the independent build. The Boot JAR excluded JMH. Health, the six-path specification and Swagger UI assets responded on loopback. Limits are unchanged.

## Phase 7 verification

Springdoc 3.3.0 generates OpenAPI 3.1 for six business routes. The clean test and verify runs each passed 81 invocations, including 3 selected contract checks and 7 new HTTP regressions. MockMvc replayed seven POST examples. The packaged server served both specification formats and local Swagger UI assets. Browser execution returned Jaccard 0.5 and two ranked results from three comparisons. With both documentation switches off, the UI and specification returned 404 while health returned 200. Verification servers were stopped. See the [demo](DEMO.md).

## Phase 6 verification

Spring Boot 4.2.0 manages JUnit Jupiter 6.1.3 for Spring Framework 7.1 tests. The original 56 plain Java invocations passed before and after the migration. Both clean test and clean verify passed all 71 invocations, including 14 API tests and one embedded-server test. Clean compile and the independent demo succeeded.

The executable JAR served all six [API routes](API.md) on loopback. Live checks confirmed 400, 404, 413, 415 and 422, including chunked and fixed-length oversized JSON. The generic 500 mapping was tested directly. The verification process was stopped.

## Phase 3B verification

The original 33 test invocations passed before changes. Clean compile, clean test and clean verify succeeded on Windows with Java 21. Both test runs passed all 56 invocations. The demo matched the expected scores, passage positions and ranking. See [architecture](ARCHITECTURE.md) and [algorithms](ALGORITHMS.md).

## Phase 3A verification

On Windows, clean compile, clean test and clean verify succeeded. All 33 tests passed in each test run. The startup smoke test still captures printed output. Its expected output now covers the runnable demo because the build-only label became inaccurate. The demo produced Jaccard 1.000 and cosine 0.800. No academic source was accessed during this phase.

## Phase 2 verification

On Windows with Temurin 21.0.7 and Maven 3.9.16, clean compile, clean test and clean verify succeeded. Each test run passed one startup test with no failures, errors or skips. Linux execution and IntelliJ import had not been tested at this stage.
