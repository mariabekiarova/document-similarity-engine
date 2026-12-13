# Comparing two documents

## From input to result

`ComparisonService.compare` validates both strings, the options record and both enum selections. Null arguments or null token elements raise `NullPointerException`. Empty strings are valid. Both enum values select stateless implementations through the Tokenizer and SimilarityMetric interfaces. Each request owns its intermediate strings, token lists and collections.

ComparisonResult records the metric, strategy, score and two occurrence counts, including duplicates. It rejects missing identifiers, negative counts and nonfinite or out-of-range scores. No input text is retained in the result. The scores are symmetric. Neither captures sequence, synonyms, context or meaning.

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

If either list is empty, both metrics return 0.0, including for two empty lists. This application treats missing content as insufficient evidence. Other definitions may assign a different value to two empty inputs.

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

Let L include the combined UTF-16 lengths before and after processing, N and M count token occurrences, and U and V count distinct tokens per document. Costs below assume ordinary Unicode combining sequences, typical linear library text processing, and expected constant-time hash table probes with well-distributed hashes and bounded token lengths. Long strings add hashing and equality costs proportional to inspected characters. Collisions can make probes more expensive. Pathological combining sequences or contextual casing can increase text processing time.

| Component | Time under these assumptions | Additional memory including its output |
| --- | --- | --- |
| NFC, case mapping and whitespace replacement | O(L) | O(L) for intermediate strings |
| Word regex scan or code point traversal | O(L) | O(L + N + M) for token strings and references |
| Jaccard | Expected O(N + M + min(U,V)) | O(U + V) set entries |
| Cosine | Expected O(N + M + U + V) | O(U + V) map entries |
| Enum selection and result construction | O(1) | O(1) |
| Complete comparison | Expected O(L + N + M) | O(L + N + M + U + V) |

The metric rows exclude their input lists. Storing distinct terms avoids a dense vocabulary vector, but both token lists still occupy memory during comparison. The service processes whole strings in memory.
