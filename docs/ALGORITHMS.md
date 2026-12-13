# Comparing two documents

## From input to result

`ComparisonService.compare` validates both strings, the options record and both enum selections. Null arguments or null token elements raise `NullPointerException`. Empty strings are valid. Both enum values select stateless implementations through the Tokenizer and SimilarityMetric interfaces. Each request owns its intermediate strings, token lists and collections.

ComparisonResult records the metric, strategy, score and two occurrence counts, including duplicates. It rejects missing identifiers, negative counts and nonfinite or out-of-range scores. No input text is retained in this result. All three metrics are symmetric. Only LCS uses token order. None infer meaning.

## Normalization

TextProcessingOptions defaults to caseSensitive=false and normalizeWhitespace=true. TextNormalizer performs these operations in order.

1. Apply Unicode NFC to give canonically equivalent sequences the same representation.
2. Unless case-sensitive, lowercase with Locale.ROOT and restore NFC after case mapping. Lowercasing may change the number of code points. It does not provide full case folding or language-specific matching.
3. If enabled, replace each run of Unicode White_Space with one U+0020 and remove the resulting boundary spaces. All-whitespace input becomes empty. When disabled, the whitespace survives unchanged.

Punctuation survives normalization. For example, the default output for a tab followed by “CAFÉ,  tea!” is “café, tea!”.

## Token boundaries

Both strategies produce ordered, unmodifiable lists with repeated occurrences intact. Direct tokenizer calls assume already normalized strings.

- **WORD** scans with a compiled regex. Start with a Unicode letter or decimal digit and continue with letters, decimal digits or combining marks. Unattached initial marks are skipped. Separators split runs without joining their neighbors. Thus `well-read can't 3.14 file_2` becomes `[well, read, can, t, 3, 14, file, 2]`. There is no dictionary segmentation for languages without spaces.
- **CHARACTER** maps String.codePoints() to individual strings, preserving whitespace and punctuation. `A😀B` yields three tokens. A code point can occupy two UTF-16 units. A grapheme such as a joined family emoji can contain several code points.

## Scoring conventions

If either list is empty, all metrics return 0.0, including for two empty lists. This application treats missing content as insufficient evidence. Other definitions may assign a different value to two empty inputs.

### Jaccard

Use a HashSet per document for distinct terms. Count hits by scanning the smaller set and probing the larger. Inclusion-exclusion gives the union size without allocating a third set. The size sum uses long arithmetic.

- A = `{Java, Python, SQL}`, B = `{Java, Python, React}`
- Shared terms = `{Java, Python}`
- J = |A ∩ B| / |A ∪ B| = 2 / (3 + 3 − 2) = 0.5

Repeating Java has no effect. This makes vocabulary overlap easy to interpret but discards emphasis.

### Cosine

Use a HashMap<String, Integer> per document to store only nonzero raw frequencies. For each entry in A, multiply by the corresponding count in B, using zero for absent terms. Each Euclidean norm includes every term in its own map.

- A = `{Java=2, Python=1}`, B = `{Java=1, Python=2}`
- Dot product = 2 × 1 + 1 × 2 = 4
- Both norms = √(2² + 1²) = √5
- Cosine = (A · B) / (‖A‖ × ‖B‖) = 4 / 5 = 0.8

Counts fit int for lists produced from a Java String. Products and squares use double before multiplication to prevent integer overflow. Empty inputs return before division. Positive frequencies ensure nonnegative results and nonzero norms. Clamp the upper bound to one for rounding error. Compare scores with a tolerance in tests.

Scaling all counts in one vector uniformly preserves its direction. A change in the relative frequencies can change the score. This is lexical similarity. It cannot infer that “cat” and “feline” are related.

## Cost model

The [JMH measurements](BENCHMARKS.md) compare these growth estimates with observed execution times and allocation rates on synthetic workloads. The results describe one environment and do not change the limits below.

Let L include the combined UTF-16 lengths before and after processing, N and M count token occurrences, and U and V count distinct tokens per document. Costs below assume ordinary Unicode combining sequences, typical linear library text processing, and expected constant-time hash table probes with well-distributed hashes and bounded token lengths. Long strings add hashing and equality costs proportional to inspected characters. Collisions can make probes more expensive. Pathological combining sequences or contextual casing can increase text processing time.

| Component | Time under these assumptions | Additional memory including its output |
| --- | --- | --- |
| NFC, case mapping and whitespace replacement | O(L) | O(L) for intermediate strings |
| Word regex scan or code point traversal | O(L) | O(L + N + M) for token strings and references |
| Jaccard | Expected O(N + M + min(U,V)) | O(U + V) set entries |
| Cosine | Expected O(N + M + U + V) | O(U + V) map entries |
| Enum selection and result construction | O(1) | O(1) |
| Complete Jaccard or cosine comparison | Expected O(L + N + M) | O(L + N + M + U + V) |

The metric rows exclude their input lists. Storing distinct terms avoids a dense vocabulary vector, but both token lists still occupy memory during comparison. The service processes whole strings in memory.

## Ordered overlap

Let D(i,j) be the longest common subsequence length of prefixes containing i and j tokens. Empty prefixes give zero. Each occurrence may be used once. Tokens must retain relative order but may have gaps.

- Equal final tokens give D(i−1,j−1) + 1.
- Otherwise take max(D(i−1,j), D(i,j−1)). Dropping either unmatched end leaves a smaller prefix problem.

For A = [java, python, sql] and B = [java, react, python, html, sql] the full table is shown for teaching.

| A / B | ∅ | java | react | python | html | sql |
| --- | --- | --- | --- | --- | --- | --- |
| ∅ | 0 | 0 | 0 | 0 | 0 | 0 |
| java | 0 | 1 | 1 | 1 | 1 | 1 |
| python | 0 | 1 | 1 | 2 | 2 | 2 |
| sql | 0 | 1 | 1 | 2 | 2 | 3 |

Score = 2 × D(N,M) / (N + M) = 6/8 = 0.75. The numerator uses double and the denominator uses long before addition. Since D ≤ min(N,M), the score cannot exceed one.

## Consecutive passage

Here each cell is the length of the common **suffix** ending at those positions. Equal tokens extend the preceding diagonal by one. A mismatch resets the cell to zero. Track the maximum over every cell because the best passage may end before either document ends. In the example above the best consecutive length is one. With minimum two the result is empty.

Subtract the length from each exclusive end to recover zero-based normalized token starts. Map swapped axes back to A and B before comparing ties. Prefer maximum length, then smallest startTokenA, then smallest startTokenB. Passage copies the winning tokens once. Minimum length must be positive. Optional.empty() means no qualifying passage. These indices are unrelated to raw character offsets. Only one longest passage is reported, without a coverage estimate.

Both algorithms store just the shorter axis in an int array. Save the old cell as the next diagonal before overwriting it. LCS additionally carries the new left value. Empty-prefix cells are implicit. Each nonempty calculation visits N × M cells in ordinary and worst cases, with O(min(N,M)) working space. The passage copy adds O(match length). Validation costs O(N + M) even for empty inputs. These bounds assume constant-time iterator steps and bounded token equality cost. Longer strings increase equality costs. Neither algorithm reconstructs a gapped alignment.

## Limits

Pass an immutable AnalysisLimits to either service or directly to the sequence implementations. These inclusive positive defaults are provisional engineering choices without benchmark calibration.

| Limit | Default | Scope |
| --- | ---: | --- |
| maxDocumentUnits | 100,000 | String.length() before normalization, per raw document for LCS, passage or any batch |
| maxDocuments | 50 | All supplied batch entries including reference |
| maxBatchUnits | 1,000,000 | Sum of raw content lengths in a batch, excluding identifiers |
| maxCells | 10,000,000 | N × M token cells per direct sequence call or sum over all selected LCS batch pairs |

Raw limits run before tokenization. Direct token APIs receive no raw text and enforce the cell cap before allocating the row, even when minimum length would exclude a match. Pairwise Jaccard and cosine retain their previous behavior. Limits apply separately to independent requests. A violation raises IllegalArgumentException without partial results.

Before any LCS batch score, sum each source token count times the sum of remaining candidate counts. Only the reference contributes as a source in reference mode. For counts 2, 2, 2 the reference costs 8 cells and all pairs cost 12. Compare the remaining budget divided by the nonzero source size with the suffix count before multiplying and adding in long arithmetic. This avoids overflow. Top K does not lower the budget.

## Batches and ranking

Validate IDs by exact case-sensitive string equality. Empty text is valid. Validate configuration and limits even for fewer than two documents, then return an empty list. Sort a copy by natural ID order, keeping the reference first when present. Prepare each participating document once. For d documents, reference mode emits d−1 results. All pairs visits i < j, giving d(d−1)/2 canonical results without reversals.

For p results, allow O(d log d) sorting comparisons, ordinary linear preprocessing in combined text length, then the sum of individual pair costs above. Equal-length inputs of t tokens cost O(p × t²) for LCS and expected O(p × t) for set or frequency scoring. Maps and sets are rebuilt per pair. Retain prepared tokens, O(d + p) metadata and one pair's working space at a time.

Ranking sorts all p scores descending with exact double comparison. Resolve ties by ascending idA then idB, which reduces to candidate ID for a fixed reference. Sorting costs O(p log p) comparisons and O(p) additional space, assuming bounded ID comparisons. Return an immutable list of up to K entries or all when omitted. K must be positive.
