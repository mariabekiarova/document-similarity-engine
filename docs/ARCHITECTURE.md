# HTTP and core architecture

```mermaid
flowchart TD
    Browser[Swagger UI] -->|load JSON| Spec[OpenAPI 3.1]
    Browser -->|Execute| Server
    Doc[springdoc 3.3.0] --> Spec
    API -->|operation annotations| Doc
    Requests -->|record schemas| Doc
    Responses -->|record schemas| Doc
    Custom[OpenApiConfiguration and examples] --> Doc
    Boot[DocSimilarityApplication] --> Server[Embedded Tomcat]
    Boot --> Config[EngineConfiguration]
    Config --> AnalysisLimits
    Config --> Single
    Config --> Batch
    Server --> MVC[Spring MVC]
    MVC -->|POST body| Guard[BodyGuard]
    Guard --> JSON[Jackson and Jakarta Validation]
    JSON --> Requests --> API[ApiController]
    MVC -->|GET| API
    API --> Single
    API --> Batch
    API --> Rank
    API --> Responses --> Output[JSON response]
    MVC -->|exceptions| Errors[ApiErrors] --> Output
    App[Application] --> Single[ComparisonService]
    App --> Batch[DocumentAnalysisService]
    App --> Rank[Ranking]
    Batch -->|prepared token pairs| Single
    Batch --> Prep[TextPreprocessor]
    Single --> Prep
    Prep --> TextNormalizer
    Prep --> TokenizationStrategy --> Tokenizer
    Tokenizer --> WordTokenizer
    Tokenizer --> CharacterTokenizer
    Single --> Metric --> SimilarityMetric
    SimilarityMetric --> JaccardSimilarity
    SimilarityMetric --> CosineSimilarity
    SimilarityMetric --> LcsSimilarity
    Single -->|custom limits| LcsSimilarity
    Single --> LongestCommonContiguousMatcher --> Passage
    Single --> ComparisonResult
    Batch --> DocumentComparison
    DocumentComparison --> ComparisonResult
    Rank -->|orders| DocumentComparison
    Batch --> AnalysisLimits
    LcsSimilarity --> AnalysisLimits
    LongestCommonContiguousMatcher --> AnalysisLimits
```

## Boundaries and decisions

- **model** holds immutable records for documents, processing options, limits, scores and identified pairs. Document and DocumentComparison redact their string representations.
- **normalization** owns Unicode and whitespace rules. **tokenizer** separates word extraction from code-point splitting. The small Tokenizer interface abstracts both implementations.
- **similarity** contains the SimilarityMetric strategy interface and three algorithms. Enums select implementations polymorphically. ComparisonService creates LCS with the configured limits. Callers using Metric.LCS directly get the defaults.
- **matching** returns an optional Passage with copied tokens. A position-bearing result has different semantics from a scalar score, so matching has a separate operation.
- **service** composes these behaviors. TextPreprocessor extracts the existing normalize-then-tokenize step for both services. A package-private tokenizer selector allows tests to count real calls. Batch preparation uses a private Prepared record for the duration of one request. It shares the single service's scoring method. Ranking orders generic collections of identified results independently from pair generation.

This division gives each algorithm a single responsibility. Focused interfaces support interface segregation. Strategy implementations can change independently of callers, though adding a metric still requires enum registration and reviewing the budget policy. Services depend on some concrete classes. There is no general dependency injection framework or claim of full dependency inversion.

Java records are shallowly immutable. Passage uses List.copyOf, and batch and ranking APIs return unmodifiable lists of immutable elements. Arrays and maps remain local. No service stores request data.

## Verification boundary

The [CI workflow](CI.md) runs separate jobs for the application, secret detection, dependency analysis and independent JMH discovery. The application build owns JaCoCo and SpotBugs. Scanner executables run outside Maven and consume repository files or generated inventories. None of the CI jobs deploys the application.

## Independent measurement build

The [benchmark project](../benchmarks/pom.xml) has its own Maven lifecycle, annotation processor and executable JMH JAR. Its compiler includes the six plain Java core packages directly from the production source tree. There is no dependency from the application to JMH. Root verification builds the Spring Boot application and runs correctness tests only. Benchmark inputs and generated harness code stay outside the application artifact. See the [experiment report](BENCHMARKS.md).

## Contract and documentation

The REST API is the running HTTP interface. Its contract defines methods, paths, request shapes, validation, responses and failure behavior. OpenAPI is a machine-readable description of that contract. Swagger UI renders the description and can execute real requests against the same origin.

Springdoc reads controller mappings, operation metadata, DTO records and Jakarta constraints. Explicit record schema names distinguish the request and response classes named Comparison. A focused customizer adds shared constraints, null alternatives, examples and application/problem+json responses. BodyGuard still applies to business POSTs. Documentation and UI assets use GET without request DTOs.

Contract tests check selected promises in the generated JSON, resolve references and replay the POST examples. MockMvc sends simulated requests through Spring MVC with real services. Embedded-server tests exercise HTTP framing over a loopback socket. Launching the packaged JAR additionally verifies repackaging and local WebJar resources. These checks do not prove every possible request conforms to the specification.

## HTTP boundary

Jackson factory limits constrain parsing before record construction. Request records snapshot lists while retaining nulls for validation. Response records copy lists of immutable elements. See the [security review](SECURITY.md) for boundaries and the [quality report](QUALITY.md) for ownership checks.

Spring Boot 4.2.0 starts the application, configures defaults and scans the base package. Tomcat is the HTTP server embedded inside the executable JAR. Spring MVC dispatches requests to methods on the REST controller and turns return values into HTTP responses.

Spring manages objects called beans. EngineConfiguration supplies one immutable AnalysisLimits bean and passes it to the constructors of both stateless service beans. Spring creates ApiController and injects these three dependencies through its constructor. This inversion of control leaves object assembly outside the controller. DocumentAnalysisService continues to own its internal comparison helper with the same limits. The console entry point still builds its own plain Java services.

DTOs are data transfer objects for the public JSON shape. BodyGuard reads a bounded byte array before Jackson deserializes JSON into Requests records. It checks batch cardinality before nested Bean Validation checks required strings, constraints and list elements. The controller applies pairwise HTTP limits and delegates to the existing services. Responses records define exactly what Jackson serializes. ApiErrors centralizes safe Problem Details for MVC exceptions using types, including dedicated subclasses for duplicate IDs and budget failures.

The Maven parent manages the Spring Framework 7.1 and JUnit Jupiter 6.1 test stack together. The original Jupiter tests use the same source API. Core unit tests run without Spring. ApiTest starts the context and uses MockMvc to exercise the MVC pipeline in memory with real beans. ServerTest starts embedded Tomcat on a random loopback port and sends HTTP/1.1 bytes over a socket. The packaged JAR also requires a separate launch check to verify its manifest and dependencies.

No persistent storage or document cache is used. Domain documents, passages and request records redact their string representations. Do not enable body logging. A per-operation cell cap cannot bound concurrent load. See [HTTP limits](API.md) before considering public access.

The existing console-output assertion now checks the expanded demo. The shared metric regression still requires identical scores after reordering for Jaccard and cosine. It expects two matched tokens out of three for reordered LCS. A full-matrix oracle exists only in tests.
