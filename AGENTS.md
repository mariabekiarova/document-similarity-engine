Project name: DocSimilarity Engine.

Repository name: document-similarity-engine.

Purpose: A professional Java backend portfolio project demonstrating object-oriented programming, algorithms, data structures, document similarity, REST APIs, automated testing and software engineering.

Target stack:

- Java 21
- Maven and Maven Wrapper
- Spring Boot
- JUnit Jupiter 6 (Spring Boot managed)
- JaCoCo in verify and SpotBugs in the quality profile
- Mockito where genuinely useful
- OpenAPI and Swagger UI
- Git
- GitHub Actions on Ubuntu 24.04 with Temurin 21

Development principles:

- Keep the core text processing and similarity algorithms independent of Spring Boot.
- Use clean, understandable object-oriented architecture.
- Prefer composition, interfaces, encapsulation and immutability.
- Avoid unnecessary design patterns and dependencies.
- Use a stateless architecture for the future REST API.
- Validate external inputs.
- Write meaningful automated tests, including edge cases.
- Preserve working functionality.
- Investigate actual error messages before proposing fixes.
- Verify changes through compilation and automated testing.
- Preserve coverage gates and review scoped SpotBugs filters with their regression tests.
- Keep refreshed dependency and secret scans separate from ordinary builds. Follow docs/SECURITY.md.
- Verify action pins against official release commits and validate workflow changes with actionlint. Follow docs/CI.md.
- Keep CI read-only. Upload only numeric quality summaries and distinguish local checks from hosted runs.
- Never fabricate test results, benchmark results or implemented functionality.
- Consult official documentation when selecting dependency versions.
- Do not introduce a database, authentication, frontend, microservices, Kubernetes or paid AI APIs.
- Do not copy examination-specific materials or implementation code with unresolved publication rights.
- Do not include private documents, credentials, examination archives or original university Git history.
- Do not publish, push or create remote repositories without explicit authorization.
- Work through the development phases systematically.
- Maintain a project progress checklist.
- Explain important technical decisions and implementation details after each task.
- Report actual commands, test results, unresolved issues and deviations from requirements.

Planned development phases:

1. Existing application analysis.
2. Project restructuring and modernization.
3. Text processing and similarity algorithms.
4. Object-oriented architecture.
5. Automated unit testing.
6. Spring Boot REST API.
7. API documentation and integration testing.
8. Optional performance benchmarking.
9. Code quality and security review.
10. Continuous integration.
11. Professional GitHub repository and documentation.
12. CV, LinkedIn and technical interview preparation.
