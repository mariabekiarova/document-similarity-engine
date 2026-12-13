# Security review · 2026-12-13

## Scope and trust boundary

This is an unauthenticated local demonstration on 127.0.0.1. Other local clients can reach it. Use fictional data. Treat JSON, identifiers and request paths as untrusted. The review covered ordinary invalid input, accidental disclosure, per-request resource use and dependency inventories. It did not assess the host, browser, JVM distribution or deployment infrastructure.

## Request handling

- MVC POST handlers consume application/json. BodyGuard reads at most 8,388,609 bytes with the default 8 MiB cap. The extra byte detects excess including trailing whitespace. Fixed, chunked and unknown lengths use the same stream logic. A nonpositive maximum or Integer.MAX_VALUE fails construction. A very high override can still exhaust memory. The cap bounds bytes read, not all temporary arrays or the decoded object graph.
- Jackson rejects duplicate keys, unknown properties, trailing values, numeric enums and inappropriate coercions. Previously the installed Jackson core defaults allowed depth 500, names of 50,000, strings of 100 million and unlimited tokens. The byte limit alone still allowed large collections before validation. Factory constraints now set depth 32, name length 256, token count 8,192 and string length 200,000. These parser safeguards allow the normal 100,001-unit domain check. They are separate from exact business validation. See [API errors](API.md).
- Batch cardinality is checked after binding and before cascading validation. Missing lists and null entries remain visible to Jakarta Validation. Required fields, nonblank identifiers up to 128 UTF-16 units, positive settings and unique IDs are checked before scoring.
- HTTP checks 100,000 raw UTF-16 units per document, 50 documents including the reference and 1,000,000 combined batch units. Both quadratic implementations check token products directly. Aggregate LCS charges every selected pair before scoring. Division against the remaining 10,000,000-cell budget precedes multiplication. Failed batches return no partial scores. Top K limits output only. Plain Java pairwise hash callers supply their own input policy.
- Request-local work includes buffers, Unicode processing, collection copies, token lists and rolling DP rows. Singleton services keep final collaborators and immutable configuration. Parallel correctness tests do not establish throughput. Concurrent large requests multiply CPU and memory use. No load-based concurrency cap was selected from single-thread JMH results. Before external deployment require measured capacity, admission controls, timeouts, authentication, TLS and operational privacy review.

## Privacy

The app does not persist requests or enable access/body logging. Text, passage, pair and request representations redact sensitive fields. Successful responses can contain matching tokens and IDs. Keep verbose request tracing disabled. Temporary memory is subject to GC without secure erasure. API errors use controlled descriptions and matched routes, with generic 500 responses for unexpected failures. Limit messages contain configured numbers only. Framework 4xx responses retain their status. Container errors before MVC may differ. Tests use fictional markers. Swagger uses a relative server and local assets with external validation and query configuration disabled. Avoid sensitive input in browser history, diagnostics and test reports. Keep raw JMH logs and generated reports out of Git.

## Software composition

OWASP Dependency-Check Maven 12.2.2 was attempted on the root without an NVD key. Repeated API retries reached 60,000 of 445,792 records (13%). The update was stopped before analysis. No Dependency-Check verdict exists for either project. Use the independent results below.

CycloneDX Maven 2.9.1 generated two resolved JSON inventories including tests. Google OSV-Scanner 2.7.1 (SCALIBR 0.5.3, Windows amd64 release digest verified) downloaded the OSV Maven database and scanned locally. Its archive matched the publisher's MD5 metadata, last modified 2026-12-12 00:48:45 UTC. Local SHA-256 was `1788E86DB3BD567C8C0BF7498D5EA5018653732AC62CECFBE09BC9BDFC9586BD`. Both offline repeats exited 0.

| Inventory | Components | Reported advisories |
| --- | ---: | ---: |
| Root, 58 compile and 27 test per Maven tree | 85 | 0 |
| Independent JMH project | 3 | 0 |
| Supplemental direct tools and packaging | 14 | 0 |

No CVE, severity, fixed version or remediation was reported. Boot dependency management stays intact. The supplemental inventory covers explicit Maven plugins, CycloneDX, the JMH annotation processor, Boot loader and jarmode tools. Of 52 nested Boot libraries, 51 matched the root inventory and jarmode tools matched the supplement. Transitive plugin dependencies, implicit lifecycle tools, scanners and the wrapper distribution are outside these inventories. CycloneDX warned about unrecognized schema keywords meta:enum and deprecated. Both generation runs succeeded and OSV reported the expected package counts. Advisory coverage and matching are incomplete by nature. Refresh before publication.

Run in PowerShell 7 from the root with the [official OSV binary](https://github.com/google/osv-scanner/releases/tag/v2.7.1) on PATH. The script generates ignored inventories, requests database downloads and fails on nonzero exits. Check database freshness separately. Use a fresh cache in CI.

```powershell
./scripts/scan-dependencies.ps1
```

References include [Dependency-Check](https://owasp.org/projects/dependency-check/), [CycloneDX](https://github.com/CycloneDX/cyclonedx-maven-plugin) and [OSV offline scanning](https://google.github.io/osv-scanner/usage/offline-mode/).

## Repository checks

[Gitleaks 8.30.1](https://github.com/gitleaks/gitleaks/releases/tag/v8.30.1) ran with full redaction. The installed executable matched the official Windows x64 archive after SHA-256 verification against release checksums. Working directory, exported index and all six pre-review commits returned no detections. Review tracked names and metadata separately. Git retains author names and a noreply marker. Confirm intended attribution before publication. No identity or history changes were made.

```powershell
gitleaks dir --redact=100 --no-banner .
gitleaks git --redact=100 --no-banner --log-opts="--all --full-history" .
$export = Join-Path $env:TEMP ([guid]::NewGuid().ToString())
git checkout-index --all --prefix="$($export.Replace('\','/'))/"
if ($LASTEXITCODE) { throw 'Index export failed' }
gitleaks dir --redact=100 --no-banner $export
```

Use a full Git checkout and check each exit code. The temporary export is a copy of the index. Use an ephemeral workspace in CI. Default rules can miss secrets, private prose and binary content. Review staged files manually. If a credential is found, block publication and revoke or rotate it before considering any separately authorized history cleanup.
