# Continuous integration

Continuous integration (CI) runs repeatable checks on changes so contributors can find regressions before merging. GitHub Actions reads [ci.yml](../.github/workflows/ci.yml) and assigns each job its own temporary hosted machine. Each job starts from a separate checkout. The four jobs have no dependencies on each other.

## Hosted verification

On 14 December 2026, two pushes to the [private repository](https://github.com/mariabekiarova/document-similarity-engine) completed successfully on GitHub-hosted Ubuntu 24.04.

| Push to main | Duration | Jobs | Artifact inspected |
| --- | ---: | --- | --- |
| [First upload](https://github.com/mariabekiarova/document-similarity-engine/actions/runs/49273806026) | 1 min 13 s | 4 passed | quality-summary.json |
| [Corrected attribution, 2a7a080](https://github.com/mariabekiarova/document-similarity-engine/actions/runs/49274871693) | 54 s | 4 passed | quality-summary.json |

Build and Quality, Secret Detection, Dependency Security and Benchmark Compatibility passed in both runs. Both downloaded archives contained one numeric JSON summary. Each recorded 91 tests, 515/521 covered lines, 246/252 covered branches and zero SpotBugs findings. The second run logged a cache restore. OSV reported zero affected entries across the three inventories (85, 3 and 15). These are point-in-time results. Artifact retention is set to five days.

The push trigger is verified. Pull request and manual dispatch execution remain unverified. There is no release or deployment step. [Latest workflow runs](https://github.com/mariabekiarova/document-similarity-engine/actions/workflows/ci.yml)

## Events and checks

Pushes to main, pull requests targeting main and manual dispatch start the workflow. Manual dispatch requires the workflow on the default branch. A newer run cancels a previous run for the same workflow, event and ref. Cancelling one PR does not interrupt another PR or a main push.

```mermaid
flowchart TD
    P[Push to main] --> CI[Continuous Integration]
    R[Pull request targeting main] --> CI
    M[Manual dispatch] --> CI
    CI --> Q[Build and Quality]
    CI --> S[Secret Detection]
    CI --> D[Dependency Security]
    CI --> B[Benchmark Compatibility]
    Q --> T[Tests, coverage, SpotBugs and Boot packaging]
    T --> A[Numeric summary when available]
    S --> G[Gitleaks on directory, index and history]
    D --> O[Resolved inventories and refreshed OSV database]
    B --> J[Build JMH and compare nine method names]
```

| Job | Timeout | What must pass |
| --- | ---: | --- |
| Build and Quality | 20 min | Compile on Temurin 21, run Surefire, package the executable JAR, meet 95% line and 90% branch coverage, pass SpotBugs and check the launcher and runtime libraries. |
| Secret Detection | 10 min | Verify the Gitleaks 8.30.1 binary archive, require full history and complete three redacted scans. |
| Dependency Security | 20 min | Verify OSV-Scanner 2.7.1, generate inventories for both Maven projects and direct tools, check database freshness and fail on any reported vulnerability or incomplete scan. |
| Benchmark Compatibility | 15 min | Package the independent JMH project and match its discovery list against all nine expected methods. |

The primary runner is GitHub-hosted x64 Ubuntu 24.04. A single OS keeps this portfolio workflow small and adds Linux coverage alongside local Windows development. The Git index records mvnw as executable (100755). Shell files use LF and mvnw.cmd uses CRLF. Maven uses UTF-8, the benchmark source directory is relative to its POM and server tests request random loopback ports. PowerShell 7 runs the shared checks on both systems. Bash runs the secret check using a temporary index export. Windows Git Bash is not a Linux runner.

The [wrapper configuration](../.mvn/wrapper/maven-wrapper.properties) fixes Maven 3.9.16 and the distribution SHA-256. No global Maven install is needed. The quality job uses setup-java's Maven cache keyed from the root POM and wrapper settings. Other jobs resolve independently. Security data is refreshed separately. The runner image and Temurin 21 patch release can change over time.

## Permissions and supply chain

The workflow grants only contents read access and disables checkout credential persistence. Pull requests use the ordinary pull_request event. There are no deployment credentials, personal tokens, external license keys or untrusted event substitutions in shell commands. Review changes to CI scripts and POMs carefully because they execute contributor code.

The action pins were resolved from official release tags and their action.yml inputs checked at these commits.

| Action | Release | Commit |
| --- | --- | --- |
| checkout | v7.0.1 | [3d3c42e5aac5ba805825da76410c181273ba90b1](https://github.com/actions/checkout/commit/3d3c42e5aac5ba805825da76410c181273ba90b1) |
| setup-java | v6.3.0 | [d1374f8ac74474200d16ef8ecee22c7ae7a51880](https://github.com/actions/setup-java/commit/d1374f8ac74474200d16ef8ecee22c7ae7a51880) |
| upload-artifact | v7.0.2 | [cf430e030ddbb5b0abf93d22962f4752f3646cd9](https://github.com/actions/upload-artifact/commit/cf430e030ddbb5b0abf93d22962f4752f3646cd9) |

Full commit pins keep action code fixed if a release tag moves. Scanner downloads use SHA-256 values compared with the official Linux release assets. Gitleaks runs directly as a CLI. See [GitHub's security guidance](https://docs.github.com/en/actions/reference/security/secure-use) and [hosted runners](https://docs.github.com/en/actions/reference/runners/github-hosted-runners).

Scheduled scans and Dependabot updates remain optional follow-ups. Refresh the advisory data before wider sharing, review both POMs and verify action and scanner pins during updates. No automatic merging is configured.

## Evidence and troubleshooting

After a quality failure the workflow still attempts to extract available numeric counters, unless cancelled. The only upload is target/quality-summary.json with five-day retention. Absent report sections indicate unavailable results. The job result determines success. Surefire XML can include environment properties, test output and paths. SpotBugs contains local file references and JaCoCo records session information. Raw reports, source views, JARs, scanner output and benchmark logs stay out of artifacts. Use fictional test data and never print credentials to CI logs.

1. In Actions open the run for the exact revision and inspect the first failing step. Distinguish cancellation, checkout, download and timeout failures from test failures.
2. Reproduce the failing job locally. For quality failures review target/surefire-reports, target/site/jacoco/index.html, target/site/jacoco/jacoco.xml and target/spotbugsXml.xml. Fix regressions before changing thresholds or filters.
3. For secret alerts stop publication and investigate locally with redaction. Rotate confirmed credentials. For dependency failures distinguish advisory IDs from missing packages, download errors and stale metadata. Retry temporary network failures and review upstream releases if metadata changes. See [security policy and scan scope](SECURITY.md).
4. For benchmark failures check the shaded manifest and annotation processor. Compare names with EngineBench. The [34-case measurements](BENCHMARKS.md) belong to a separate manual experiment. CI never uses shared-runner timing as a gate.

## Reproduce from the repository root

Use JDK 21, PowerShell 7.2 or newer, Git, Bash, Gitleaks 8.30.1, OSV-Scanner 2.7.1 and [actionlint 1.7.12](https://github.com/rhysd/actionlint/releases/tag/v1.7.12). Run commands individually and check each exit status. The dependency script accepts -Scanner with a local executable path.

```powershell
.\mvnw.cmd -B -ntp clean verify -Pquality
./scripts/check-package.ps1
./scripts/quality-summary.ps1
./scripts/scan-dependencies.ps1
.\mvnw.cmd -B -ntp -f benchmarks/pom.xml clean package
./scripts/check-benchmarks.ps1
actionlint .github/workflows/ci.yml
```

In Bash, including Git Bash on Windows, run the secret check with Gitleaks on PATH or pass its executable path as the first argument.

```bash
bash scripts/scan-secrets.sh
```

Linux Maven equivalents and the discovery command used by the benchmark check follow.

```bash
./mvnw -B -ntp clean verify -Pquality
./mvnw -B -ntp -f benchmarks/pom.xml clean package
java -jar benchmarks/target/benchmarks.jar -l
```

Run actionlint after workflow changes. Inspect the specific hosted revision and its artifacts after pushing. Exercise the pull request trigger before requiring checks in branch protection.
