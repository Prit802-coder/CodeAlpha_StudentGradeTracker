# SmartGrade progress

## Current phase

Phase 4 - Management screens connected to saved data: in progress.

## Phase status

- Phase 0 - Workspace inspection and plan: complete.
- Phase 1 - Maven skeleton, `.gitignore`, and empty window: complete.
- Phase 2 - Domain model, mark validation, grading, passing rules, and statistics: complete.
- Phase 3 - CSV repositories, safe saving, backups, and recovery: complete.
- Phase 4 - Student, subject, and examination management: in progress.
- Phase 5 - Marks entry and saved mark history: partially implemented in the service layer.
- Phase 6 - Calculated results, ranking, weighting, and required-average calculation: core services implemented; UI not started.
- Phases 7-10: not started.

## Decisions

- Java compilation targets release 17. The installed JDK is Java 25; no JDK was installed.
- Apache Maven 3.10.3 was downloaded from the official Apache Maven site and SHA-512 verified. It is installed under the current user's local programs folder; PATH and other environment variables were not changed.
- The application starts with a minimal Swing window. No grade-tracking features have been implemented.
- JUnit 5 is configured, with a desktop-window shell test that is skipped when running headless.
- Domain value types distinguish scored zero, absent, and not-entered marks.
- Mark validation, configurable grade bands, pass rules, averages, extrema, median, population standard deviation, and pass rate have been implemented.

## Phase 1 verification

- `mvn clean test`: passed.
- `mvn clean package`: passed and created `target/smartgrade-1.0.0-SNAPSHOT.jar`.
- The window and packaged JAR were launched locally; the expected window title was detected. No user-facing features are implemented yet.
- The project compiled with `--release 17` using the installed JDK 25. The Java 17 runtime itself is not installed.
- Phase 2 `mvn clean test`: passed (12 tests; no failures or skips).

## Feature status

- Implemented and tested: foundational domain types; mark-state and score validation; grade-boundary validation and defaults; configurable pass thresholds; percentage rounding; absence and incomplete result handling; average, highest, lowest, median, population standard deviation, and pass rate.
- Implemented and tested: quoted UTF-8 CSV codec; six-file CSV persistence; atomic per-file replacement; backups with five-copy retention; interrupted-save marker and backup restore; line-numbered CSV parse errors; service-level student, subject, examination, maximum, mark, and history operations; result calculation; pass-only competition ranking; weighted results; required-average calculation.
- Not yet implemented: usable application screens, bulk marks save, custom settings persistence, subject analytics, trend/warning services, CSV import/export, HTML reports, sample data, README, and final feature checklist.

## Latest verification

- `mvn clean test`: passed (28 tests; no failures or skips).
- Tests cover CSV quoting/round-trip, corrupted rows, five-backup retention and restore, mark history, persistence failure safety, required calculation examples, result states, and competition ties.
