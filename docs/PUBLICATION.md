# Repository preparation and first hosted run

**Status • 14 December 2026** — Local preparation only. Publication clearance is unresolved. No remote, release, deployment or project license has been created.

## Suggested repository metadata

| Field | Recommendation |
| --- | --- |
| Name | document-similarity-engine |
| Description | Java 21 and Spring Boot REST API for Unicode-aware document comparison, shared passage detection and batch ranking with Jaccard, cosine and LCS. |
| Topics | java, spring-boot, rest-api, document-similarity, text-processing, unicode, jaccard-similarity, cosine-similarity, longest-common-subsequence, dynamic-programming, openapi, jmh |
| First candidate | v0.1.0, once authorized and aligned with a non-snapshot build. The current Maven version is 0.1.0-SNAPSHOT. |

**Technical summary.** A plain Java core separates normalization and tokenization from scoring. Hash sets compare vocabulary, frequency maps compare repetition and rolling arrays track ordered matches. Spring MVC exposes six operations with request limits. Contract tests exercise the published examples and an independent JMH module measures the core.

## Clearance before transfer

- Confirm ownership and any university or assessment restrictions before transferring code, even to a private remote. Obtain explicit permission for the chosen account and visibility. Resolve authorization for any license separately.
- The portfolio history starts with a new Maven project and records incremental implementation of the core, API and tooling. This is consistent with the independent implementation described in the project records. No comparison with external assessment material was performed. History alone does not establish publication rights.
- Review names, commit metadata and the Java package namespace for intended attribution. The local review saw one name and a noreply marker. Confirm the intended [GitHub email association](https://docs.github.com/en/account-and-profile/how-tos/email-preferences/setting-your-commit-email-address) separately. Do not rewrite history as part of this procedure.
- Review the existing ignore rules before sharing history. They contain legacy private-reference filename patterns. These entries keep material out of Git but the pattern text itself is visible in earlier commits.
- Preserve the Apache Maven Wrapper header notices. The [screenshots](DEMO.md) show Swagger UI branding and fictional examples. Review [Swagger UI notices](https://github.com/swagger-api/swagger-ui/blob/master/LICENSE), branding permissions and any dependency redistribution requirements before publication. The SVG charts use the project's recorded data. The README uses local assets and text labels.
- Recheck [quality](QUALITY.md), [secret detection and dependency scans](SECURITY.md) on the exact revision to be shared. Resolve any credential or privacy finding first. Do not upload generated reports, scanner data, logs, archives or application binaries with the sources.

## Phase 11B procedure after separate authorization

1. Confirm the clearance above. In the approved GitHub account create an **empty private** repository named `document-similarity-engine`. Leave README, license and gitignore initialization off so the existing history is the only starting point. Check that the account permits Actions and the planned private runner usage.
2. Review the current branch and destination. Run the following in PowerShell from the project root. Stop if the tree is dirty, the branch differs from main or an unexpected remote exists. Use Git's credential manager without placing credentials in the URL.

   ```powershell
   git status -sb
   git log -1 --oneline
   git remote -v
   $owner = Read-Host 'Approved GitHub owner'
   git remote add origin "https://github.com/$owner/document-similarity-engine.git"
   git remote get-url origin
   ```

3. Verify that the displayed destination belongs to the intended owner and that the repository is private. With authorization for that transfer, run `git push -u origin main`. Do not force-push. Check that main is the default branch and the remote commit matches `git rev-parse HEAD`. See [GitHub's import guide](https://docs.github.com/en/migrations/importing-source-code/using-the-command-line-to-import-source-code/adding-locally-hosted-code-to-github).
4. Open Actions → Continuous Integration for that exact SHA. If no run appears, check workflow permissions and trigger settings, then dispatch manually on main. Verify all four [jobs](CI.md), Ubuntu 24.04, Temurin 21, Wrapper execution, 91 tests at this baseline, coverage gates, SpotBugs, secret checks, refreshed inventories and nine JMH methods. Check cache restore on a subsequent run.
5. Inspect the quality-summary artifact and confirm only numeric counters are present with five-day retention. Investigate the first failed step before retrying. Reproduce locally, inspect Linux file case, line endings and permissions, or check scanner database availability as appropriate. Do not weaken gates to obtain a green run.
6. Set the description and topics in the repository About panel. After a successful main run use [GitHub's workflow badge instructions](https://docs.github.com/en/actions/how-tos/monitor-workflows/add-a-status-badge) to select the main branch and copy the real badge Markdown. Check its visibility before adding it. Test the pull request trigger with an authorized documentation change.
7. Consider monthly Dependabot updates for Maven in the root and benchmarks directory and GitHub Actions in the root. Review updates manually. Consider requiring the four job checks after observing successful runs.
8. Keep the repository private until public visibility is separately approved and ownership, licensing, privacy and third-party notices have been reviewed. Any public release or deployment is a separate decision.
