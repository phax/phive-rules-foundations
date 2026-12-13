# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**phive-rules-foundations** is a Maven multi-module project providing the *foundational* validation rules for [PHIVE](https://github.com/phax/phive) (Philip Helger Integrative Validation Engine): the pure structural (XSD only, **no Schematron**) document formats that other rule sets build upon. The shared registration SPI and helper classes used across the whole phive-rules ecosystem live in the separate `phive-rules-shared` project (sibling repo at `../phive-rules-shared`, Maven artifact `com.helger.phive.rules:phive-rules-shared`), which every module here depends on.

It was extracted from [phive-rules](https://github.com/phax/phive-rules) in 2026 so these rarely-changing foundations can be versioned and released independently. It is versioned separately, **starting at `5.0.0`** (`5.0.x` is based on phive 12 / ph-schematron 10 / Java 17, **`6.0.0`** moved to phive 13 / ph-schematron 11 / Java 21), while `phive-rules` continues on its own line (`4.x`, then `5.1.0` - there is no 5.0.0, see below) and depends on the artifacts built here.

`phive-rules-brazil` was part of this project from 5.0.6 to 5.0.8 and moved to `phive-rules` (5.1.0) in 6.0.0, because its schema packages change every few weeks - "rarely-changing" is the criterion for a format to live here. Do not add it back; its upstream entries are in the phive-rules manifest.

Part of the Peppol solution stack: https://github.com/phax/peppol

The repository contains 11 XSD-only format modules plus the `phive-rules-foundations-bom` module, a Maven BOM managing the versions of all of them (since v5.0.7). The shared base (`IValidationRulesRegistrarSPI`, `ValidationRulesRegistrar` and the helper classes) is no longer here — it was extracted into the standalone `phive-rules-shared` project and is consumed as an external dependency.

Every format module exposes its own version at runtime via a `CPhiveRules<Format>Version` class in its root package (e.g. `com.helger.phive.ubl.CPhiveRulesUblVersion.BUILD_VERSION` and `BUILD_TIMESTAMP`), read from the Maven-filtered `src/main/resources/<artifactId>-version.properties` of that module via ph-commons `BuildVersionInfo.readFromClassPath` (needs ph-commons 12.9.2 or later). The format modules are independent of each other, so each one has its own class. Each module POM filters all `*.properties` resources of that module, so do not add `.properties` files there containing `${...}` that must stay literal.

## Build Commands

```bash
mvn clean install                              # Full build (all modules)
mvn clean install -pl phive-rules-ubl          # Single module
mvn test -pl phive-rules-cii                   # Tests for one module
mvn test -pl phive-rules-ubl -Dtest=UBLValidationTest   # Single test class
```

Java 21 is the minimum since v6.0.0 (required by phive 13, ph-schematron 11 and phive-rules-shared 2); `java.version` is set in the parent POM. CI builds/tests on 21 and 25 and deploys snapshots from 21. Use `j21 && mvn ...` locally.

### Relationship to `phive-rules`

- The Maven coordinates (`com.helger.phive.rules:phive-rules-<format>`) and the VES/DVR coordinates of the moved modules are **unchanged** from their previous home in `phive-rules` — only the git repository and the artifact version line differ.
- `phive-rules` (the sibling repo) imports this project's `phive-rules-foundations-bom` and depends on the artifacts built here, so **this project must be installed/released before `phive-rules` builds**. Locally: run `mvn install` here first. In turn, this project depends on `phive-rules-shared`, so **`phive-rules-shared` must be installed/released before this project builds** (run `mvn install` in `../phive-rules-shared` first).
- Do not introduce a dependency from this project onto `phive-rules` — the dependency direction is strictly `phive-rules` → `phive-rules-foundations`. Keeping foundations self-contained is the whole point of the split.

## Architecture

### Module Structure

Every format module follows the same pattern:

```
phive-rules-{format}/
├── src/main/java/.../
│   ├── {Format}Validation.java              # Registers validation rule sets (init… methods), XSD only
│   └── {Format}ValidationSPI.java           # SPI impl (IValidationRulesRegistrarSPI)
├── src/main/resources/
│   └── META-INF/services/com.helger.phive.rules.shared.IValidationRulesRegistrarSPI
├── src/test/java/.../
│   ├── {Format}ValidationTest.java
│   ├── ValidationExecutionManagerFuncTest.java
│   ├── SPITest.java
│   └── mock/CTestFiles.java                  # Test file loading utility
└── src/test/resources/external/test-files/   # Sample XML documents
```

Most XSD schemas come from the underlying binding libraries (`ph-ubl`, `ph-cii`, `ph-ebinterface`, `ph-fatturapa`, …) via their marshallers — those modules register the schemas without shipping their own copies. The modules with no binding library behind them (`phive-rules-crs`, `phive-rules-finvoice`, `phive-rules-ksef`, `phive-rules-osa`, `phive-rules-teapps`) ship the XSDs themselves under `src/main/resources/external/schemas/<version>/`.

### Shared base: `phive-rules-shared` (external dependency)

Package `com.helger.phive.rules.shared`, Maven artifact `com.helger.phive.rules:phive-rules-shared` (sibling repo `../phive-rules-shared`). Provides the shared base used by all rule modules (in this repo **and** in `phive-rules`):

- `IValidationRulesRegistrarSPI` — the SPI every rule module implements. `ValidationRulesRegistrar.registerAllValidationRules (registry)` discovers all implementations from the classpath via `ServiceLoader` and registers them, resolving cross-module `getAllPrerequisites()` ordering automatically (deferring/retrying until prerequisites are present).
- `ValidationRulesRegistrar` — the discovery/registration engine described above.
- `DVRHelper` — creates `DVRCoordinate` instances with version parsing (`createCoordinate`).
- `PhiveRulesInitializationException` — thrown when a prerequisite VES is missing.
- `PhiveRulesTestHelper` — test utilities: `isContentCorrect (executor)`, and on a whole VES registry `getAllMissingRuleResources`, `getAllIncorrectRuleResources` and `getAllTestFileFailures (registry, testFiles[, afterEachFile])`. They return lists of failure messages (no JUnit dependency); every module's `{Format}ValidationTest` (`testFilesExist`, `testSchematronsValid`) and `ValidationExecutionManagerFuncTest` just assert that these lists are empty.

Dependencies of `phive-rules-shared` are deliberately minimal: `slf4j-api` + `phive-xml` (which transitively brings ph-commons, ph-diver and ph-schematron). It has **no** dependency on any document-binding library.

### Validation Registration Pattern

Each `{Format}Validation.java` class:
1. Defines `GROUP_ID` and version constants.
2. Creates `DVRCoordinate` constants (e.g., `VID_UBL_21_INVOICE`) via `PhiveRulesHelper.createCoordinate (…)`.
3. Provides `init…(IValidationExecutorSetRegistry<IValidationSourceXML>)` that registers each VES via the phive builder — **XSD only, never `.addSchematron`**:
   ```java
   VesXmlBuilder.builder ()
                .vesID (VID_…)
                .displayNamePrefix ("…")
                .addXSD (…)            // from the format's marshaller, e.g. UBL21Marshaller
                .registerInto (aRegistry);
   ```
   Mark superseded VES with `.deprecated ()`.

### SPI Auto-Registration

Every module ships a `{Format}ValidationSPI` implementing `com.helger.phive.rules.shared.IValidationRulesRegistrarSPI` (annotated `@IsSPIImplementation`, listed in `src/main/resources/META-INF/services/com.helger.phive.rules.shared.IValidationRulesRegistrarSPI`). Its `registerValidationRules` delegates to the module's `init…` method(s). These foundation formats have no cross-module prerequisites, so they do not override `getAllPrerequisites()`.

There is no aggregator module here; the `phive-rules-all` / `phive-rules-all-legacy` aggregators live in the `phive-rules` repo and depend on these artifacts.

When adding a module, wire all of: the `init…` method, the `{Format}ValidationSPI` + its `META-INF/services` file, the `<module>` entry and the `dependencyManagement` entry in the parent POM, and the `dependencyManagement` entry in `phive-rules-foundations-bom/pom.xml`. Also add it to the `phive-rules` repo's `phive-rules-all` aggregator (pom dependency + a call in `initPhiveRules`).

### Naming new VES Coordinates

Follow the **DVR Coordinate naming conventions** in `../ph-diver/README.md` (section "Naming Best Practices for Group ID and Artefact ID"): reverse-DNS lowercase Group IDs rooted on the owner; lowercase kebab-case Artefact IDs describing the artefact with no version embedded; keep IDs stable across releases so pseudo-versions (`latest`, `latest-release`) keep working.

### Key Dependencies

| Dependency | Purpose |
|---|---|
| `phive-rules-shared` (2.0.0) | Shared registration SPI + helpers (external, `../phive-rules-shared`) |
| `phive-bom` (13.0.1) | PHIVE validation engine |
| `ph-schematron` (11.2.0) | Schematron processing (transitive; not used for rule registration here) |
| `ph-ubl` (10.3.0) | OASIS UBL bindings (`phive-rules-ubl`) |
| `ph-cii` (4.1.4) | UN/CEFACT CII bindings (`phive-rules-cii`) |
| `ph-ebinterface` (8.1.1) | ebInterface bindings (`phive-rules-ebinterface`) |
| `ph-fatturapa` (3.1.2) | FatturaPA bindings (`phive-rules-fatturapa`) |
| `ph-commons` (12.9.0) | Core utilities (collections, IO, etc.) |
| `ph-diver` (4.5.0) | DVR coordinates / VESID |

### Modules

- `phive-rules-cii` — pure UN/CEFACT CII
- `phive-rules-ubl` — pure OASIS UBL
- `phive-rules-ebinterface` — Austrian ebInterface
- `phive-rules-facturae` — Spanish Facturae
- `phive-rules-fatturapa` — Italian FatturaPA
- `phive-rules-finvoice` — Finnish Finvoice
- `phive-rules-ksef` — Polish KSeF
- `phive-rules-osa` — Hungarian NAV Online Számla (OSA)
- `phive-rules-teapps` — Finnish Tieto TEAPPSXML

## Imports & Annotations

This codebase uses **ph-commons 12.x** (restructured packages) and **JSpecify** nullness annotations. When writing or editing Java:
- Nullness: `org.jspecify.annotations.{NonNull,Nullable}` — never `javax.annotation.*` or `jakarta.annotation.*`.
- Core utilities live under `com.helger.base.*` and `com.helger.annotation.*` (e.g. `com.helger.annotation.Nonempty`, `com.helger.annotation.concurrent.Immutable`, `com.helger.base.enforce.ValueEnforcer`) — not the old monolithic `com.helger.commons.*`.
- The shared SPI/helpers are in `com.helger.phive.rules.shared` (the external `phive-rules-shared` project). Their former locations in `com.helger.phive.rules.api` still exist in `phive-rules` as `@Deprecated` delegates — do not use those.
- Match the imports of a neighbouring `{Format}Validation.java` when in doubt.

## Testing

- **Framework:** JUnit 4
- **Test logging:** SLF4J Simple (`simplelogger.properties` in test resources)
- Each module has `SPITest` (validates the `META-INF/services` registration via `SPITestHelper`), format-specific validation tests, and functional tests running against real XML documents under `src/test/resources/external/test-files/`.

## Packaging

All format modules produce plain JARs (`<packaging>jar</packaging>`). `phive-rules-foundations-bom` has `<packaging>pom</packaging>` and uses `com.helger:parent-pom` as its parent (not this project's parent POM), so it manages only the phive-rules-foundations artefacts and no third-party versions.
