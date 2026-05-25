# Worker A G6/G7 evidence

## Scope

- Worker: A
- Files changed:
  - `script/release-readiness/verify-g6-g7-playwright.ps1`
  - `script/tests/test_release_readiness_g6_g7_tooling.py`
  - `doc/tasks/20260524-release-readiness-gates-dev/worker-a-g6-g7-evidence.md`
- Goal: provide a fail-closed G6/G7 verification tool for Playwright login evidence, sample file frontend path evidence, and production frontend backend target evidence.

## BDD

- BDD: G6/G7 missing evidence fails closed -> Given no evidence JSON, evidence path, or explicit evidence parameters / When the reviewer runs `verify-g6-g7-playwright.ps1` / Then the tool outputs `G6/G7 BLOCKED`, exits `2`, and never reports default success.
- BDD: G6 production frontend target rejects test backend -> Given production frontend evidence includes `172.30.30.58:48081` / When the reviewer runs the tool / Then the tool outputs `BLOCKED` and identifies the forbidden test backend target.
- BDD: G7 sample file requires frontend path -> Given sample PDF evidence was gathered by direct backend URL or API shortcut / When the reviewer runs the tool / Then the tool outputs `BLOCKED` and requires real frontend path evidence.
- BDD: G6/G7 complete evidence passes -> Given production and test Playwright login evidence files exist, sample file frontend path evidence files exist, and production frontend backend target points to `172.30.30.57:48081` without `172.30.30.58:48081` / When the reviewer runs the tool / Then the tool outputs `G6/G7 PASS` and exits `0`.

## TDD evidence

- RED: `python -X utf8 -m pytest script\tests\test_release_readiness_g6_g7_tooling.py -q` -> FAIL, 4 failed because `script\release-readiness\verify-g6-g7-playwright.ps1` did not exist.
- GREEN: `python -X utf8 -m pytest script\tests\test_release_readiness_g6_g7_tooling.py -q` -> PASS, 4 passed in 1.78s.

## Tool contract

- Input:
  - `-EvidencePath <json-file>`
  - `-EvidenceJson <json-string>`
  - explicit evidence parameters for evidence-file paths and production backend targets.
- Exit codes:
  - `0`: G6/G7 PASS.
  - `2`: G6/G7 BLOCKED.
- The tool only validates supplied evidence. It does not publish, promote, restart, or mutate runtime services.

## Remaining BLOCKED prerequisites

- Real production frontend must be published or otherwise corrected so its backend target is `172.30.30.57:48081`, not `172.30.30.58:48081`.
- After that correction, production Playwright login must be rerun through the real frontend path and captured as evidence.
- Production sample file `dcc/stamped/20260513/dcc-sample_controlled.pdf` with `fileConfigId=28` must be verified through the logged-in production frontend path, not direct backend URL or API shortcut.
- Test environment Playwright login and sample file frontend path evidence must be provided as real evidence files for the same G6/G7 review run.
