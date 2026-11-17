---
name: tap-run-tests
description: Run explicitly requested Java API or UI tests and summarize Maven results, failures, and artifacts.
---

# Run Java tests

Use only when the user asks to run or verify tests. Discover current commands from the repository `pom.xml`; this project uses Maven Surefire, JUnit Jupiter, and Playwright Java. Run the narrowest requested test where possible, for example `mvn -Dtest=UserApiTests test` or a method selector supported by the configured Surefire version. Do not assume TypeScript Playwright project flags.

Before browser or API tests, check whether the relevant app endpoints are available and whether test setup changes shared database state. Warn before a run if it resets or mutates data. Do not install dependencies, start services, or reset data unless requested.

Report the exact command, total/passed/failed/skipped counts from Maven output, failure names and first useful error, and artifact paths if present. Do not fix failures as part of a run-only request. Consult `../RWA/.claude/skills/tap-run-tests/SKILL.md` for triage intent, translating it to Maven and Java artifacts.
