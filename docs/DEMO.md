# Interview walkthrough

[Swagger overview](images/swagger-overview.jpg) · [Comparison](images/jaccard-comparison.jpg) · [Reference ranking](images/reference-ranking.jpg)

These are browser captures from the packaged application using fictional data and a temporary loopback port. The interface and branding belong to [Swagger UI](https://github.com/swagger-api/swagger-ui), distributed under [Apache 2.0](https://github.com/swagger-api/swagger-ui/blob/master/LICENSE).

Run `.\mvnw.cmd clean verify`, then `java -jar target/document-similarity-engine-0.1.0-SNAPSHOT.jar`. Open [Swagger UI](http://127.0.0.1:8080/swagger-ui.html). Expand an operation, select an example or paste the JSON below and choose **Execute**. Use only fictional text. Leave the default WORD settings unless indicated.

## 1. Frequency changes the answer

Use POST /api/v1/comparisons with the Cosine example.

```json
{"textA":"Java Java Python","textB":"Java Python Python","metric":"COSINE"}
```

The vectors (2,1) and (1,2) give 4/5 = 0.8 within floating-point precision. Change metric to JACCARD for 2/2 = 1. Both documents have the same vocabulary.

## 2. Order and gaps

```json
{"textA":"java python sql","textB":"sql python java","metric":"LCS"}
```

The reversal leaves just one ordered token, scoring 2/6. Cosine and Jaccard both score one. Select the published LCS example next. Two inserted words leave a three-token subsequence and a score of 6/8 = 0.75.

## 3. Find a passage

Select Match in POST /api/v1/passages. The normalized passage [java, python] starts at 0 in both texts and has length two. Select No match. A single shared word fails the two-token threshold, so found is false and passage is null.

## 4. Unicode

```json
{"textA":"Мои\u0306 😀","textB":"мой 😀","metric":"LCS","strategy":"CHARACTER"}
```

The combining mark composes with the preceding letter under NFC. Default lowercase yields five equal code points including the space and emoji, giving 1.0.

## 5. Rank a reference

Use Top two in POST /api/v1/analyses/reference. A and D match exactly. A and B share two of four unique words. C shares none. Expect D (1.0) then B (0.5). The engine still computes three comparisons.

## 6. Compare every pair

Use Three pairs in POST /api/v1/analyses/pairs. Expect 3 × 2 / 2 = 3 pairs. A–B scores 0.5. A–C and B–C both score zero and sort by identifier.

## 7. Show a validation failure

```json
{"textA":"silver","textB":"moon","metric":"UNKNOWN"}
```

POST this to comparisons. Expect 400 INVALID_JSON with a safe explanation. Discuss why enum ordinals and duplicate keys are rejected and why the service limits quadratic LCS work independently of the HTTP body size.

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

Defaults apply NFC, lowercase and whitespace normalization. Use `new TextProcessingOptions(true, false)` to retain case and whitespace. See [algorithm details](ALGORITHMS.md) for boundaries, formulas and complexity.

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

Batch documents require distinct nonblank IDs. Default limits are 50 documents, 100,000 UTF-16 units per document, 1,000,000 per batch and 10,000,000 sequence cells. See [limits and examples](ALGORITHMS.md), [architecture](ARCHITECTURE.md) and [progress](PROJECT_PROGRESS.md).
