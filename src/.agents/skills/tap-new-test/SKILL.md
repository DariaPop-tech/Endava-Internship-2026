---
name: tap-new-test
description: Plan and add an approved Java API, UI, or end-to-end test using the existing Playwright Java and JUnit framework.
---

# Create one focused Java test

Use when asked to add a test. Identify the layer from the behavior: HTTP contract/API, browser UI, or a user journey crossing layers. Read `../AGENTS.md`, `memory/API_TEST_CATALOG.md` for API coverage, and the closest tests and framework hooks under `test/java`.

For API coverage, inspect `api.base.BaseApiTest`, the relevant `api.clients`, request/response models, and validators. For UI coverage, inspect `ui.base.BaseTest`, `ui.pages`, and `ui.tests`. Reuse existing setup and clients/page objects; do not invent methods or endpoints.

Before changing a test, present the behavior, setup/data, cleanup and hooks, assertions, class/method, and files. For API tests follow the endpoint-specific approval workflow in `../AGENTS.md`. Wait for explicit approval before implementation. Keep tests independent and deterministic, assert exact statuses before response values, and use AssertJ `SoftAssertions` for groups of API response checks. Update the API catalog when an approved API test changes.

Do not run tests unless requested. If behavior is unclear, report the uncertainty instead of weakening expected results. Consult `../RWA/.claude/skills/tap-new-test/SKILL.md` for the original test-design intent, adapting all TypeScript examples to Java.
