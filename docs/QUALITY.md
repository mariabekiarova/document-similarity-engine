# Quality review · Phase 9

## Method and findings

Started at 7c7546b on Windows with Java 21.0.7 and Maven Wrapper 3.3.4 running Maven 3.9.16. Clean verify passed 81 invocations before instrumentation. Reviewed 30 production files against the 15 existing test files, both builds, API contract, benchmark source and measured results. Followed request data through binding, validation, preprocessing, scoring, ranking and serialization. Checked object ownership, failure paths, arithmetic, allocation and shared state. Reviewed compiler output and searched explicit imports for unused names. No compiler warnings, obvious dead paths or need for a package redesign surfaced. Static inspection cannot prove absence of defects.

| Priority and component | Finding and decision | Evidence |
| --- | --- | --- |
| Medium · Requests.Pairs.documents | Mutable inputs could change after construction. Take a detached read-only copy preserving invalid nulls for validation. | BoundaryTest and nested HTTP validation |
| Medium · Requests.Reference.candidates | Same ownership risk including reference count validation. Snapshot once. | Caller mutation and 50-candidate rejection |
| Medium · Responses.Match.tokens | Direct callers could supply a writable token list. Copy with List.copyOf. | Mutation tests and published examples |
| Medium · Responses.Analysis.results | The controller already supplied a read-only list, but the public constructor accepted aliases. Copy it. | Mutation and ranking tests |
| Low · BodyGuard | Constructor rejects unsafe configuration. SpotBugs reported possible subclass finalization. No subclass needed, so made it final. | Invalid settings and embedded server tests |
| Medium · EngineConfiguration | Byte cap alone allowed disproportionately large collections before validation. Bound Jackson token count, depth, names and strings. | Large-value and token-count HTTP regressions |
| Low · DocumentComparison | Default record formatting exposed IDs if logged. Redact the string representation. No actual disclosure observed. | Fictional marker tests across domain and API records |
| Low · API documentation | OpenAPI customizer duplicates some domain limits. Retain the schema examples and review them alongside future limit changes. | OpenApiContractTest and live specification |

The core retains small interfaces and immutable options. NFC, locale-independent case conversion, Unicode whitespace and code points have separate tests. Jaccard uses long union arithmetic. Cosine multiplies in double precision and caps upward rounding. LCS uses a widened denominator. Both DP routines validate products before allocating the shorter row. Batch preparation sorts a private copy, validates identifiers and charges aggregate cells before scoring. Ranking uses deterministic ID tie-breakers. No algorithm or limit changes were warranted.

## Measured coverage

[JaCoCo 0.8.16](https://www.jacoco.org/jacoco/) attaches to Surefire and runs report and check in verify. The initial measurement used unchanged tests and production sources. Final measurements include ten more invocations and the production changes. No project coverage exclusions. Generated code filtering follows JaCoCo defaults. The separate benchmark project is outside this build.

| Counter | Before | After |
| --- | ---: | ---: |
| Lines | 486/505 (96.24%) | 515/521 (98.85%) |
| Branches | 228/250 (91.20%) | 246/252 (97.62%) |
| Methods | 124/135 (91.85%) | 137/139 (98.56%) |
| Instructions | 2976/3041 (97.86%) | 3063/3081 (99.42%) |

| Package | Lines before → after | Branches before → after |
| --- | ---: | ---: |
| Entry points | 20/24 → 20/24 | 4/4 → 4/4 |
| config | 114/116 → 121/122 | 58/64 → 61/64 |
| controller | 24/24 → 24/24 | 4/4 → 4/4 |
| dto | 25/32 → 41/41 | 7/7 → 9/9 |
| exception | 26/29 → 28/29 | 13/17 → 15/17 |
| matching | 45/46 → 46/46 | 38/40 → 39/40 |
| model | 42/44 → 45/45 | 34/44 → 44/44 |
| normalization | 13/13 → 13/13 | 8/8 → 8/8 |
| service | 97/97 → 97/97 | 28/28 → 28/28 |
| similarity | 66/66 → 66/66 | 34/34 → 34/34 |
| tokenizer | 14/14 → 14/14 | No branches |

The bundle gates are 95% lines and 90% branches, slightly below the measured starting point. Use clean verify with tests enabled. Open target/site/jacoco/index.html or consume target/site/jacoco/jacoco.xml. Misses include both main methods, OpenApiConfiguration fallbacks, ApiErrors framework paths and a contiguous tie condition. The packaged launch is outside Surefire. No synthetic tests were added just to enter unreachable combinations.

BoundaryTest adds six checks covering overflow, invalid configuration, coordinates and IDs, input and output ownership and redaction. HttpRegressionTest adds four covering parser limits, reference count and missing candidates, 16 independent calls on four workers and framework status preservation. Existing full-matrix LCS comparison, passage ties, Unicode, exact budgets, chunked bytes and private 500 regression remain active.

## Static analysis

The [SpotBugs Maven plugin 4.9.8.5](https://github.com/spotbugs/spotbugs-maven-plugin/releases) runs SpotBugs 4.9.8 on production bytecode with Max effort and Low threshold in the quality profile. First check failed with nine medium findings. Each of the four list rows above contributed one EI_EXPOSE_REP2 constructor and one EI_EXPOSE_REP accessor concern. The ninth was CT_CONSTRUCTOR_THROW. After fixes, two accessor reports persisted even with explicit inline copies. SpotBugs cannot infer the nullable snapshot guarantee here. config/spotbugs-exclude.xml matches only EI_EXPOSE_REP on the two named zero-argument request accessors. Constructor checks remain active. Revisit the filter when changing snapshots or upgrading. Final check passed with zero unfiltered findings and zero analysis errors. Checkstyle was deferred because this review found no recurring formatting defect worth another build tool.

## Performance follow-up

The [original data](benchmarks/results.csv) show about 9.49 MB allocated per 50-document all-pairs operation. Reusing Jaccard sets or cosine frequency maps within a batch could reduce repeated work at the cost of retaining more per-document data. Measure both before adopting either change. The 2,048-token contiguous case averaged 24.55 ms. Profile several input distributions before attributing the slowdown to tie handling or memory locality. No timings were refreshed. Redacting pair formatting does not affect timed scoring or result construction.

## Reproduce and plan CI

Use JDK 21. In PowerShell run the following separately from the root. On Linux substitute ./mvnw for .\mvnw.cmd. Clean verify includes compilation, tests, packaging and coverage. CI can combine it with the quality profile to avoid redundant runs.

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd clean test
.\mvnw.cmd clean verify
.\mvnw.cmd -ntp clean verify -Pquality
.\mvnw.cmd -ntp -f benchmarks/pom.xml clean package
java -jar benchmarks/target/benchmarks.jar -l
```

For Phase 10 use separate full-history secret detection and refreshed [dependency scanning](SECURITY.md) jobs. Fail visibly on scanner errors. Retain test, coverage and static reports for review with restricted access. Compile and discover the nine JMH methods independently. Reserve the [measurement command](BENCHMARKS.md) for controlled manual runs. No wall-clock gates or workflow files were added.
