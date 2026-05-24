# G6 Playwright E2E Evidence Review

logic_status: fail

usability_status: fail

ui_status: fail

blocking_issues:
- BLOCKED: G6 cannot be judged GO because this review did not obtain real Playwright login evidence for production showing `http://172.30.30.57:8081/login?redirect=/index` landing on `/index` with visible user text `瑛泰管理员`.
- BLOCKED: Production real frontend path still sends tenant/login requests to forbidden test backend `172.30.30.58:48081`; observed from Playwright network evidence for production session `int-ruoyi-prod-g6`.
- BLOCKED: Production login page opened from `172.30.30.57:8081` displayed prefilled `测试租户 / aoteman` instead of the required production tenant/account path `芋道源码 / admin`, and the tenant dropdown showed `无数据` when opened.
- BLOCKED: This review did not obtain real Playwright login evidence for test showing `http://172.30.30.58:8081/login?redirect=/index` landing on `/index` with visible user text `芋道1`; login POST requests were observed but recorded as `net::ERR_ABORTED`, and the page remained on the login screen.
- BLOCKED: The release gate document `docs/releases/20260524-int-ruoyi-ops-go-no-go.md` already records G6 as `BLOCKED` pending production frontend backend-target correction and post-publish Playwright rerun; this review found no newer passing evidence.

non_blocking_suggestions:
- After frontend-only production correction is explicitly approved and completed by the owning release operator, rerun G6 with fresh Playwright sessions and retain screenshots/network evidence for both production and test.
- Keep G6 evidence as a single machine-readable bundle containing session name, login URL, landed path, visible user text, observed backend targets, screenshots, and command output paths.

required_changes:
- Publish or otherwise correct the production frontend artifact so production frontend requests target `172.30.30.57:48081`, not `172.30.30.58:48081`.
- Rerun real Playwright login through the frontend for production and test; both must land on `/index` and show the expected visible user text before G6 can be judged GO.
- Do not use API shortcut, mock evidence, old backup evidence, or hand-written success reports as G6 login evidence.

final_decision: fail

evidence_commands:
- `rg --files -g '20260524-int-ruoyi-ops-go-no-go.md' -g 'login-access.md' -g 'server-access.md' 'D:\ProjectPackage\Int\IntRuoyi\worktrees\20260524-release-readiness-gates-dev' 'D:\ProjectPackage\Int\IntRuoyi'`
- `rg -n "G6|G7|Playwright|登录|正式服|测试服|GO|NO-GO|BLOCK|frontend|前端|真实" 'D:\ProjectPackage\Int\IntRuoyi\docs\releases\20260524-int-ruoyi-ops-go-no-go.md'`
- `Get-Content -Encoding utf8 'D:\ProjectPackage\Int\IntRuoyi\docs\login-access.md'`
- `Get-Content -Encoding utf8 'D:\ProjectPackage\Int\IntRuoyi\docs\server-access.md'`
- `Get-Content -Encoding utf8 'script/release-readiness/verify-g6-g7-playwright.ps1'`
- `npx --yes --package @playwright/cli playwright-cli -s=int-ruoyi-prod-g6 open 'http://172.30.30.57:8081/login?redirect=/index'`
- `npx --yes --package @playwright/cli playwright-cli --json -s=int-ruoyi-prod-g6 snapshot`
- `npx --yes --package @playwright/cli playwright-cli --json -s=int-ruoyi-prod-g6 click e48`
- `npx --yes --package @playwright/cli playwright-cli --json -s=int-ruoyi-prod-g6 fill e65 'admin'`
- `npx --yes --package @playwright/cli playwright-cli --json -s=int-ruoyi-prod-g6 fill e78 'admin123'`
- `npx --yes --package @playwright/cli playwright-cli --json -s=int-ruoyi-prod-g6 click e99`
- `npx --yes --package @playwright/cli playwright-cli --json -s=int-ruoyi-prod-g6 requests > 'output/playwright/g6/prod-requests.json'`
- `npx --yes --package @playwright/cli playwright-cli -s=int-ruoyi-test-g6 open 'http://172.30.30.58:8081/login?redirect=/index'`
- `npx --yes --package @playwright/cli playwright-cli --json -s=int-ruoyi-test-g6 snapshot`
- `npx --yes --package @playwright/cli playwright-cli --json -s=int-ruoyi-test-g6 click e99`
- `npx --yes --package @playwright/cli playwright-cli --json -s=int-ruoyi-test-g6 requests > 'output/playwright/g6/test-requests.json'`
- `npx --yes --package @playwright/cli playwright-cli --json -s=int-ruoyi-test-g6 run-code --filename output/playwright/g6/test-login-run-code.js`
- `npx --yes --package @playwright/cli playwright-cli --json -s=int-ruoyi-test-g6 requests > 'output/playwright/g6/test-requests-after-runcode.json'`
