# Provenance and public sharing

The [GitHub repository](https://github.com/mariabekiarova/document-similarity-engine) was private at the 14 December 2026 review. The [first hosted runs](CI.md#hosted-verification) passed. Public sharing rights remain unresolved. No project license has been selected.

## Origins and contributions

An academic programming exercise inspired the document comparison problem. The portfolio records describe an independent implementation starting with a new Maven project. Maria Bekiarova directed development and used OpenAI Codex to help implement the Java code, write tests, run checks, configure CI and prepare documentation. The repository history records the stages of that work. Git authorship alone cannot establish individual contributions or publication rights.

The review covered the portfolio repository and its available CI records. It did not compare the code against private assessment materials. No assessment archive or original university repository was found in the tracked tree.

## Historical revisions

The first nine commits on main carry corrected author and committer metadata. GitHub associated them with [Maria Bekiarova](https://github.com/mariabekiarova). Each corrected commit has the same file tree as its original. These mappings preserve the source references in the original measurement and review records.

| Record | Original revision | Equivalent revision on main |
| --- | --- | --- |
| [Benchmark source](BENCHMARKS.md) | `5af4b87` | `7be921f` |
| [Quality baseline](QUALITY.md) | `7c7546b` | `160dede` |
| First hosted snapshot | `406d44f` | `2a7a080` |

## Before making the repository public

- Confirm the applicable university and assessment rules, obtain clearance for public sharing and decide separately whether to offer a license.
- Check the visibility of prior commit metadata, including the original upload still accessible by SHA. Review legacy private-reference patterns in the ignore rules, development instructions and progress notes. The filenames can reveal context even when the underlying files are absent.
- Preserve the Apache Maven Wrapper header notices. The [screenshots](DEMO.md) show Swagger UI branding and fictional examples. Check [Swagger UI 5.36.0 licensing](https://github.com/swagger-api/swagger-ui/blob/v5.36.0/LICENSE), applicable notices, branding permissions and any redistribution requirements. The benchmark charts use this project's measurements.
- Repeat the [security checks](SECURITY.md) on the intended revision. Review retained logs, artifacts and screenshot contents. The initial two workflow logs showed masked authorization headers and hosted runner paths. Redacted Gitleaks scans of those logs returned no findings. Both artifacts contained only numeric quality counters. Automated detection cannot establish that every disclosure risk has been addressed.
- Obtain explicit approval before changing visibility, licensing the project or publishing a release.
