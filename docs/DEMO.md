# Interview walkthrough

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
