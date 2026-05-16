# Frontend Feature Evidence: DCC 电子签名管理与审批签名留痕

Status: implemented and verified

Delivered frontend behavior:

- Added `DCC电子签名管理` page component at
  `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\views\dcc\controlled-file\signatures\index.vue`.
- Added DCC signature-management API client at
  `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\src\api\dcc\controlledFile\signatures.ts`.
- The page exposes `签名记录` and `签名授权` tabs with real backend data.
- The shared BPM detail approval button now warns and redirects DCC users back
  to the DCC detail page instead of silently letting them continue down the
  generic approval flow.

Verification:

- `pnpm --dir D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3 exec eslint src/api/dcc/controlledFile/signatures.ts src/views/dcc/controlled-file/signatures/index.vue src/views/bpm/processInstance/detail/ProcessInstanceOperationButton.vue` -> PASS
- `npx.cmd --yes --package @playwright/cli playwright-cli --session dcc-electronic-signature-management run-code --filename D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\doc\tasks\20260516-dcc-electronic-signature-management\scripts\verify-dcc-electronic-signature-management.mjs` -> PASS

Additional verification:

- `$env:NODE_OPTIONS='--max-old-space-size=8192'; pnpm --dir D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3 ts:check` -> PASS
