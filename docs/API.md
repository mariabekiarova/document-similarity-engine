# Local HTTP API v1

Build with Java 21 and Maven Wrapper (`.\mvnw.cmd clean verify` on Windows or `./mvnw clean verify` on Linux). The Spring Boot 4.2.0 Maven plugin repackages the JAR with its runtime dependencies and DocSimilarityApplication entry point.

```powershell
java -jar target/document-similarity-engine-0.1.0-SNAPSHOT.jar
```

The default base is `http://127.0.0.1:8080/api/v1`. Append `--server.port=9090` to change the port. POST UTF-8 JSON with Content-Type application/json. Successful calls return 200 and JSON. Operations create no persistent resources.

## Interactive documentation

With the default port, open [Swagger UI](http://127.0.0.1:8080/swagger-ui.html). It redirects to [the local UI](http://127.0.0.1:8080/swagger-ui/index.html). Expand an operation, select a fictional request example and press **Execute**. The relative server URL uses the current origin and port. The UI, scripts, styles, [JSON](http://127.0.0.1:8080/v3/api-docs) and [YAML](http://127.0.0.1:8080/v3/api-docs.yaml) are served locally. External Swagger validation and the sample specification are disabled.

To disable documentation set both properties and restart.

```properties
springdoc.api-docs.enabled=false
springdoc.swagger-ui.enabled=false
```

See the [demo](DEMO.md) for a guided sequence. Run `.\mvnw.cmd clean test` to exercise the generated contract and business endpoints.

## Shared input rules

- Pair operations require textA and textB strings. Batch documents require id and content strings. Missing or null required values are invalid. Empty text is valid. An empty token list on either side scores zero.
- Scoring requires metric, one of JACCARD, COSINE or LCS. Use exact uppercase enum names. Unknown fields, duplicate object keys (including nested keys), numeric enum values and trailing JSON are rejected. Send native JSON booleans and integers.
- Optional settings treat omitted and explicit null identically. Strategy field `strategy` defaults to WORD and also supports CHARACTER. Boolean `caseSensitive` defaults to false and `normalizeWhitespace` to true. See [normalization and algorithms](ALGORITHMS.md).
- Passage-only minimumMatchLength defaults to 1. Batch-only topK defaults to all. Both accept positive Java integers. K larger than the result count returns all.
- IDs must be nonblank, at most 128 UTF-16 units and unique by exact case-sensitive equality, including the reference. Collections are required and cannot contain nulls.

## POST /comparisons

```json
{"textA":"Java Python SQL","textB":"Java Python React","metric":"JACCARD"}
```

```json
{"metric":"JACCARD","strategy":"WORD","score":0.5,"tokenCountA":3,"tokenCountB":3}
```

Scores are unrounded double values in [0,1]. Counts include repeated tokens.

## POST /passages

```json
{"textA":"Java Python SQL React","textB":"Java Python HTML React","minimumMatchLength":2}
```

```json
{"found":true,"passage":{"startTokenA":0,"startTokenB":0,"length":2,"tokens":["java","python"]}}
```

Positions are zero-based normalized token indices, unrelated to raw character offsets. Only one longest consecutive match is returned. Ties prefer the earliest A position then earliest B. No qualifying passage returns `{"found":false,"passage":null}`.

## POST /analyses/reference

```json
{
  "reference":{"id":"A","content":"Java Python SQL"},
  "candidates":[{"id":"B","content":"Java Python React"},{"id":"C","content":"Rust"},{"id":"D","content":"Java Python SQL"}],
  "metric":"JACCARD","topK":2
}
```

```json
{
  "mode":"REFERENCE","metric":"JACCARD","strategy":"WORD",
  "totalComparisons":3,"returnedResults":2,
  "results":[
    {"idA":"A","idB":"D","score":1.0,"tokenCountA":3,"tokenCountB":3},
    {"idA":"A","idB":"B","score":0.5,"tokenCountA":3,"tokenCountB":3}
  ]
}
```

The reference is always idA. Empty candidates produce zero results.

## POST /analyses/pairs

```json
{"documents":[{"id":"A","content":"Java Python SQL"},{"id":"B","content":"Java Python React"},{"id":"C","content":"Rust"}],"metric":"JACCARD"}
```

```json
{
  "mode":"ALL_PAIRS","metric":"JACCARD","strategy":"WORD",
  "totalComparisons":3,"returnedResults":3,
  "results":[
    {"idA":"A","idB":"B","score":0.5,"tokenCountA":3,"tokenCountB":3},
    {"idA":"A","idB":"C","score":0.0,"tokenCountA":3,"tokenCountB":1},
    {"idA":"B","idB":"C","score":0.0,"tokenCountA":3,"tokenCountB":1}
  ]
}
```

For d documents there are d(d−1)/2 canonical pairs. Zero or one document yields no pairs. Both modes sort descending by score then ascending by idA and idB. The server computes all comparisons before sorting and applying topK. totalComparisons counts all evaluated pairs. returnedResults counts entries in results.

## GET /metrics

No body. Returns an array derived from Metric.values(). Each object includes id, name, description, orderMatters, repetitionsMatter, minimum, maximum and complexity. Example element:

```json
{"id":"JACCARD","name":"Jaccard","description":"Unique intersection divided by union","orderMatters":false,"repetitionsMatter":false,"minimum":0,"maximum":1,"complexity":"Expected O(n + m)"}
```

Cosine uses raw frequencies. LCS uses frequencies through repeated occurrences and preserves order. None infer meaning.

## GET /health

No body. Returns `{"status":"UP","application":"DocSimilarity Engine"}`. This indicates that the application can handle the request. It provides no external dependency or production readiness checks.

## Limits and failure responses

Jackson also constrains JSON nesting to 32 levels, token count to 8,192, property names to 256 and individual strings to a parser threshold of 200,000. Parser constraint failures return 400 INVALID_JSON before domain validation. For example, an ordinary 100,001-unit document returns 422 while a 300,000-character string can fail parsing first. The byte limit still takes precedence for oversized JSON bodies.

Provisional defaults apply independently per operation.

| Check | Inclusive limit |
| --- | ---: |
| JSON body including whitespace | 8 MiB (8,388,608 bytes) |
| Each raw document, including HTTP Jaccard and cosine | 100,000 UTF-16 code units |
| Documents including any reference | 50 |
| Combined batch content excluding IDs | 1,000,000 UTF-16 units |
| LCS or passage token products, summed across batch LCS pairs | 10,000,000 cells |

Set `--analysis.max-body-bytes=1048576` for a 1 MiB cap. BodyGuard reads at most the configured byte count plus one before Jackson parsing, including chunked requests. This buffers a bounded body in memory. Parsed strings, DTOs and tokens require additional memory. Domain limits come from AnalysisLimits.DEFAULT through EngineConfiguration. Excess work fails the whole request.

MVC errors use application/problem+json. Example response:

```json
{"detail":"Dynamic programming budget exceeded (10000000 cells)","instance":"/api/v1/passages","status":422,"title":"Analysis limit exceeded","code":"ANALYSIS_LIMIT_EXCEEDED"}
```

| HTTP | Codes |
| --- | --- |
| 400 | INVALID_JSON, INVALID_FIELDS, DUPLICATE_ID |
| 404 | NOT_FOUND |
| 405 | METHOD_NOT_ALLOWED with an Allow header listing supported methods |
| Other framework 4xx | REQUEST_REJECTED |
| 413 | BODY_TOO_LARGE |
| 415 | UNSUPPORTED_MEDIA_TYPE |
| 422 | ANALYSIS_LIMIT_EXCEEDED |
| 500 | INTERNAL_ERROR |

The instance uses the matched route or the API root. Routing errors 404 and 405 are documented here separately from valid operations. The application does not echo rejected field values or stack traces. Transport failures before MVC may produce server-level responses. Use fictional input only. Successful responses can contain submitted IDs and matching tokens. Requests are processed in memory without persistence or body logging. The default binding is loopback. Before public exposure, plan authentication, TLS, rate limits, concurrency and timeout controls, resource testing and a privacy review. See [CI verification](CI.md). Deployment remains deferred.

JSON Schema counts Unicode code points for string lengths. Java counts UTF-16 units. Each supplementary character uses two Java units, so a client passing a schema length check can still exceed the server limit. UTF-8 bytes for the full JSON request are measured separately.
