# Upgrade Plan: fraud-detection-system (20260317044824)

- **Generated**: 2026-03-17 10:23:44 +05:30
- **HEAD Branch**: master
- **HEAD Commit ID**: N/A (repository initialized without initial commit)

## Available Tools

**JDKs**
- JDK 21.0.10: C:\Program Files\Java\jdk-21.0.10\bin (used by steps 1-4)

**Build Tools**
- Maven 3.9.14: C:\Program Files\apache-maven-3.9.14-bin\apache-maven-3.9.14\bin
- Maven Wrapper: **<TO_BE_INSTALLED>** (required by step 1 for reproducible builds)

## Guidelines

- Upgrade Java runtime/target to LTS Java 21.
- Use Java upgrade workflow artifacts in .github/java-upgrade/20260317044824.

## Options

- Working branch: appmod/java-upgrade-20260317044824
- Run tests before and after the upgrade: true

## Upgrade Goals

- Upgrade Java from 17 to 21.

### Technology Stack

| Technology/Dependency | Current | Min Compatible | Why Incompatible |
| --------------------- | ------- | -------------- | ---------------- |
| Java | 17 | 21 | User requested Java 21 LTS runtime/target. |
| Spring Boot | 3.5.11 | 3.5.11 | Already compatible with Java 21. |
| Maven | 3.9.14 | 3.9.0 | Already compatible with Java 21. |
| Maven Wrapper | Not configured | 3.9.0 | Wrapper is missing; add wrapper for consistent execution. |
| maven-compiler-plugin (managed by Spring Boot parent) | Managed | 3.11.0+ | No explicit incompatibility expected; verify via compilation on Java 21. |
| maven-surefire-plugin (managed by Spring Boot parent) | Managed | 3.1.0+ | No explicit incompatibility expected; verify via full test run on Java 21. |

### Derived Upgrades

- Update `java.version` from 17 to 21 in `pom.xml` to meet the target runtime/compilation level.
- Add Maven Wrapper files pinned to Maven 3.9.14 so upgrade verification uses a stable build tool.
- Re-run compile and full tests on Java 21 because plugin compatibility is managed transitively by Spring Boot.

## Upgrade Steps

- **Step 1: Setup Environment**
  - **Rationale**: Java 21 and Maven 3.9 are available, but wrapper tooling is missing and needed for reproducible execution.
  - **Changes to Make**:
    - [ ] Generate Maven Wrapper files for Maven 3.9.14.
    - [ ] Verify Java 21 and wrapper execution.
  - **Verification**:
    - Command: `mvn -N wrapper:wrapper -Dmaven=3.9.14 -q` then `./mvnw.cmd -v`
    - JDK: C:\Program Files\Java\jdk-21.0.10
    - Expected: Wrapper files created and wrapper reports Maven 3.9.14 with Java 21.

- **Step 2: Setup Baseline**
  - **Rationale**: Establish pre-upgrade build and test outcomes before changing the Java target level.
  - **Changes to Make**:
    - [ ] Record baseline compile/test outcome using current `java.version=17`.
    - [ ] Store baseline results in progress tracking.
  - **Verification**:
    - Command: `./mvnw.cmd clean test -q`
    - JDK: C:\Program Files\Java\jdk-21.0.10
    - Expected: Baseline compile and tests complete; pass/fail counts recorded.

- **Step 3: Upgrade Java Target to 21**
  - **Rationale**: Apply the requested runtime/compilation target change with minimal project modifications.
  - **Changes to Make**:
    - [ ] Update `pom.xml` property `java.version` from 17 to 21.
    - [ ] Rebuild and fix any compilation issues if present.
  - **Verification**:
    - Command: `./mvnw.cmd clean test-compile -q`
    - JDK: C:\Program Files\Java\jdk-21.0.10
    - Expected: Main and test code compile successfully.

- **Step 4: Final Validation**
  - **Rationale**: Confirm goals are fully met and test success criteria are satisfied on Java 21.
  - **Changes to Make**:
    - [ ] Verify Java target is 21 in `pom.xml`.
    - [ ] Run full clean test cycle and fix all remaining failures.
    - [ ] Confirm no unresolved TODO/workaround remains.
  - **Verification**:
    - Command: `./mvnw.cmd clean test -q`
    - JDK: C:\Program Files\Java\jdk-21.0.10
    - Expected: Compilation success and 100% tests passing.

## Key Challenges

- **No existing git history**
  - **Challenge**: Stash and commit comparison are limited before the first commit exists.
  - **Strategy**: Continue with freshly initialized git repo and create step commits during execution.
- **Managed plugin versions**
  - **Challenge**: Compiler/test plugin versions are inherited from Spring Boot parent and not explicitly pinned.
  - **Strategy**: Validate through compile and full test execution on Java 21 and pin only if incompatibility appears.

## Plan Review

- All placeholders were replaced and all required sections were populated.
- Plan is feasible with installed JDK 21 and Maven 3.9.14.
- Limitation: pre-plan stash failed because repository has no initial commit yet.
