# DocSimilarity Engine

A Java 21 portfolio project for document similarity analysis. Phase 2 establishes the build and a startup smoke test. Text comparison and HTTP endpoints are planned.

## Verify the build

Use a JDK 21 installation. The first run downloads Maven and build dependencies from Maven Central.

- Windows PowerShell — `.\mvnw.cmd clean verify`
- Linux — `./mvnw clean verify`

Run `java -cp target/classes com.mariabekiarova.docsimilarity.Application` after verification to print the baseline status.

In IntelliJ IDEA, open the root `pom.xml` as a Maven project. Select JDK 21 for the project and Maven runner and use the Maven Wrapper.

See [project progress](docs/PROJECT_PROGRESS.md) for the phase checklist.
