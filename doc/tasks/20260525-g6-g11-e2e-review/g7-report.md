# G7 Report

logic_status: fail

usability_status: fail

ui_status: fail

blocking_issues:

- BLOCKED: production frontend path evidence is missing. Playwright opened `http://172.30.30.57:8081/login?redirect=/index`, but the frontend immediately requested tenant data from `http://172.30.30.58:48081/admin-api/system/tenant/get-by-website?website=172.30.30.57:8081`; this proves the production frontend path still targets the test backend before login.
- BLOCKED: production login could not select the required production tenant `芋道源码` through the real frontend UI; the visible login defaults were `测试租户` / `aoteman`, and the production tenant option was not available through the UI path.
- BLOCKED: no production logged-in frontend path reached `/infra/file` and searched `dcc/stamped/20260513/dcc-sample_controlled.pdf`; therefore `fileConfigId=28` was not verified through production frontend UI.
- BLOCKED: test environment Playwright attempted real login and `/infra/file` frontend route, but the run did not obtain a completed logged-in file-page state; it remained on `/login?redirect=/infra/file`, so the sample row and `fileConfigId=28` were not verified through a logged-in frontend path.
- BLOCKED: `script/release-readiness/verify-g6-g7-playwright.ps1` rejected the available evidence as missing required production/test login, sample frontend path, and production backend-target evidence.

non_blocking_suggestions:

- After the approved frontend-only production publish, rerun G7 from `http://172.30.30.57:8081/login?redirect=/index` and verify that all observed backend requests use `172.30.30.57:48081`.
- Capture a fresh Playwright evidence JSON in the schema expected by `verify-g6-g7-playwright.ps1`, including login evidence, sample frontend path evidence, `objectPath`, `fileConfigId=28`, HTTP 200, PDF content type, and evidence file paths.

required_changes:

- Publish or otherwise correct the production frontend backend target so the production UI no longer calls `172.30.30.58:48081`.
- Re-run real logged-in frontend UI verification for `dcc/stamped/20260513/dcc-sample_controlled.pdf` / `fileConfigId=28`; direct URL, curl, or API shortcut evidence is not acceptable for G7.

final_decision: fail

evidence_commands:

- `Get-Content -Encoding utf8 -Path "D:\ProjectPackage\Int\IntRuoyi\worktrees\20260524-release-readiness-gates-dev\docs\releases\20260524-int-ruoyi-ops-go-no-go.md"`
- `Get-Content -Encoding utf8 -Path "script\release-readiness\verify-g6-g7-playwright.ps1"`
- `python -X utf8 - <Playwright inline script>` -> wrote `output/playwright/g7/g7-playwright-summary.json`, `output/playwright/g7/prod-evidence.json`, `output/playwright/g7/test-evidence.json`, and screenshots under `output/playwright/g7/`.
- `powershell -ExecutionPolicy Bypass -File "script\release-readiness\verify-g6-g7-playwright.ps1" -EvidencePath "D:\ProjectPackage\Int\IntRuoyi\worktrees\20260524-release-readiness-gates-dev\ruoyi-vue-pro\output\playwright\g7\g7-playwright-summary.json"` -> `G6/G7 BLOCKED`; missing production/test login evidence, sample frontend path evidence, and production frontend backend target evidence.
