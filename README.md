# DocSimilarity Engine

Compare two strings or rank a batch in plain Java 21. Choose Unicode words or code points. Jaccard compares vocabulary, cosine compares frequencies and LCS measures ordered overlap with gaps. All scores return zero for insufficient content. A separate matcher locates one longest consecutive passage.

## Verify the build

Use a JDK 21 installation. The first run downloads Maven and build dependencies from Maven Central.

- Windows PowerShell — `.\mvnw.cmd clean verify`
- Linux — `./mvnw clean verify`

## Continuous integration

The [GitHub Actions workflow](.github/workflows/ci.yml) defines four independent checks for main pushes, pull requests to main and manual runs. Build and Quality, Secret Detection, Dependency Security and Benchmark Compatibility are configured and locally checked. The first hosted run is pending. See [CI setup and local reproduction](docs/CI.md).

## Quality and security

Ordinary verification generates JaCoCo HTML and XML in `target/site/jacoco` and checks 95% line and 90% branch coverage. Run `.\mvnw.cmd -ntp clean verify -Pquality` to include SpotBugs. See [measurements and review findings](docs/QUALITY.md) and [local deployment limits and scanner commands](docs/SECURITY.md). Use fictional data on loopback.

## Measure the Java core

The [JMH report](docs/BENCHMARKS.md) covers prepared token scoring, text processing and batch analysis. Build it independently with `.\mvnw.cmd -ntp -f benchmarks/pom.xml clean package`. Run `java -jar benchmarks/target/benchmarks.jar -l` to list workloads. The regular application build and tests do not run benchmarks.

## Run the REST API

Spring Boot 4.2.0 packages Spring MVC, Jackson 3, Jakarta Validation and embedded Tomcat with the Java 21 engine. Maven uses the Boot-managed JUnit Jupiter 6 test stack. After a successful verify, run the executable JAR from the project root.

```powershell
java -jar target/document-similarity-engine-0.1.0-SNAPSHOT.jar
```

In another PowerShell terminal try the local service.

```powershell
Invoke-RestMethod http://127.0.0.1:8080/api/v1/health
Invoke-RestMethod http://127.0.0.1:8080/api/v1/comparisons -Method Post -ContentType 'application/json' -Body '{"textA":"red moon","textB":"blue moon","metric":"JACCARD"}'
```

The second request scores 1/3. Append `--server.port=9090` to the JAR command to change ports, or use `--server.port=0` to request an available port. Use Ctrl+C to stop the server. Keep the loopback binding. See the [API guide](docs/API.md) for all six endpoints, limits and errors.

## Explore and test the API

After startup open [Swagger UI](http://127.0.0.1:8080/swagger-ui.html), expand **Compare two documents**, select Jaccard and click **Execute**. Expect 0.5. Use the same port as the server. Download the [OpenAPI JSON](http://127.0.0.1:8080/v3/api-docs) or [YAML](http://127.0.0.1:8080/v3/api-docs.yaml). Follow the [interview demo](docs/DEMO.md) for all seven scenarios.

The project uses springdoc-openapi 3.3.0 with Swagger UI 5.36.0 and JUnit Jupiter 6.1.3. Run `.\mvnw.cmd clean test` for tests or `.\mvnw.cmd clean verify` for tests and packaging. To start without documentation, append both `--springdoc.api-docs.enabled=false` and `--springdoc.swagger-ui.enabled=false` to the JAR command.

## Run the independent console demo

After verification run `java -cp target/classes com.mariabekiarova.docsimilarity.Application`.

The fictional phrases “Silver, silver moon!” and “Silver moon moon.” share their vocabulary and a two-word passage. The ranking adds an unrelated phrase C and an exact copy D.

```text
DocSimilarity Engine
WORD JACCARD 1.000 (3 and 3 tokens)
WORD COSINE 0.800 (3 and 3 tokens)
WORD LCS 0.667 (3 and 3 tokens)
Passage A[1] B[0] [silver, moon]
LCS A-D 1.000
LCS A-B 0.667
LCS A-C 0.000
```

For your own strings, call the service directly.

```java
import com.mariabekiarova.docsimilarity.model.TextProcessingOptions;
import com.mariabekiarova.docsimilarity.service.ComparisonService;
import com.mariabekiarova.docsimilarity.similarity.Metric;
import com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy;

// Inside a method
var result = new ComparisonService().compare("Red moon", "Blue moon",
        TokenizationStrategy.WORD, TextProcessingOptions.DEFAULT, Metric.JACCARD);
// result.score() is 1/3
```

Defaults apply NFC, lowercase and whitespace normalization. Use `new TextProcessingOptions(true, false)` to retain case and whitespace. See [algorithm details](docs/ALGORITHMS.md) for boundaries, formulas and complexity.

In IntelliJ IDEA, open the root `pom.xml` as a Maven project. Select JDK 21 for the project and Maven runner and use the Maven Wrapper.

## Batch and passage APIs

With the same options and strategy, use these calls inside a method. Import Document from the model package, DocumentAnalysisService and Ranking from service, and java.util.List.

```java
var words = TokenizationStrategy.WORD;
var options = TextProcessingOptions.DEFAULT;
var a = new Document("A", "Silver, silver moon!");
var b = new Document("B", "Silver moon moon.");
var c = new Document("C", "Bright stars");
var passage = new ComparisonService().longestPassage(a.content(), b.content(), words, options, 2);
var batch = new DocumentAnalysisService();
var ranked = Ranking.rank(batch.against(a, List.of(b, c), words, options, Metric.LCS));
var topTwo = Ranking.rank(batch.allPairs(List.of(a, b, c), words, options, Metric.COSINE), 2);
```

Batch documents require distinct nonblank IDs. Default limits are 50 documents, 100,000 UTF-16 units per document, 1,000,000 per batch and 10,000,000 sequence cells. See [limits and examples](docs/ALGORITHMS.md), [architecture](docs/ARCHITECTURE.md) and [progress](docs/PROJECT_PROGRESS.md).
