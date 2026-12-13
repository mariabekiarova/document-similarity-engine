# DocSimilarity Engine

Compare two strings in plain Java 21. Choose Unicode words or individual code points and measure vocabulary overlap (Jaccard) or raw frequency alignment (cosine). Both scores ignore order and return zero when either token list is empty.

## Verify the build

Use a JDK 21 installation. The first run downloads Maven and build dependencies from Maven Central.

- Windows PowerShell — `.\mvnw.cmd clean verify`
- Linux — `./mvnw clean verify`

## Run the demo

After verification run `java -cp target/classes com.mariabekiarova.docsimilarity.Application`.

The fictional phrases “Silver, silver moon!” and “Silver moon moon.” have the same two words. Changing which word repeats affects only cosine.

```text
DocSimilarity Engine
WORD JACCARD 1.000 (3 and 3 tokens)
WORD COSINE 0.800 (3 and 3 tokens)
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

See [project progress](docs/PROJECT_PROGRESS.md) for the phase checklist.
