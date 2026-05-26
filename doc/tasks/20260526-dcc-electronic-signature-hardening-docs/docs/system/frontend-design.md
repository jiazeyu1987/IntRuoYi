# Frontend Design: DCC 电子签名强化

## Purpose and Scope

本文定义 DCC 电子签名强化的一期前端设计。范围包括 DCC 文件详情签名弹窗、签名留痕、DCC 电子签名管理页、授权审计查看、证据校验展示和导出/归档证据入口。

页面风格必须遵循 `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`：密集、克制、可扫描的生产运营控制台风格，以表格、工具栏、紧凑标签和明确状态为主。

## Evidence Reviewed

- `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`
- `yudao-ui-admin-vue3/src/views/dcc/controlled-file/detail/index.vue`
- `yudao-ui-admin-vue3/src/views/dcc/controlled-file/detail/approval-actions.ts`
- `yudao-ui-admin-vue3/src/views/dcc/controlled-file/signatures/index.vue`
- `yudao-ui-admin-vue3/src/api/dcc/controlledFile/workflow.ts`
- `yudao-ui-admin-vue3/src/api/dcc/controlledFile/signatures.ts`

## Pages and Routes

- Existing route: `dcc/controlled-file/signatures/index`
  - Extend `签名记录` tab with filters for file number, version number, meaning code, evidence status.
  - Extend record detail dialog with file hashes, evidence hash, canonical payload version and verify result.
  - Extend `签名授权` tab with authorization state, lock state, latest change reason, latest changed by, latest changed at.
  - Add authorization audit drawer or dialog from each user row.

- Existing route: `dcc/controlled-file/detail/index`
  - Extend signature dialog to show file number, revision/version, stage, signature meaning and evidence prerequisites.
  - Extend `签名留痕` table with version, meaning, source hash short code, controlled-copy hash short code and evidence status.
  - Add visible disabled state when current user is unauthorized or locked, with backend error surfaced after submit.

- Existing export or archive entry
  - Add sign evidence summary preview before export when supported by backend.
  - Do not add hidden test-only controls.

## Components

- `SignatureActionDialog`
  - Inputs: password, comment/reason.
  - Readonly context: file number, version, stage, signature meaning.
  - Error area: authorization, lock, password, evidence prerequisite.

- `SignatureEvidenceTag`
  - Displays `已校验`, `待校验`, `历史记录`, `校验失败`.
  - Uses compact rectangular tags.

- `AuthorizationChangeDialog`
  - Requires reason before enabling, disabling or unlocking.
  - Shows target user and target state.

- `AuthorizationAuditDrawer`
  - Table columns: operation time, operator, target user, before state, after state, reason.

- `SignatureRecordDetailDialog`
  - Shows immutable evidence fields and verification action.

## State and Data Flow

1. File detail loads controlled file detail and current signature summaries.
2. User opens signature dialog from current approval task.
3. Frontend submits password, reason and task ID to the DCC task action endpoint.
4. Backend returns `CommonResult<DccSignatureActionRespVO>` or an explicit failure code.
5. On success, frontend reads `taskActionResult`, `signatureId`, `controlledFileId`, `revisionId`, `versionNo`, `meaningCode`, `controlledCopyHashStatus`, `evidenceStatus`, `evidenceHashShort`, `signedAt` and `nextStatus`, then reloads file detail, approval tasks and signature summaries.
6. On failure, frontend keeps the dialog open and displays field-specific or banner error.

Action response field mapping:

| Backend field | Frontend usage |
| --- | --- |
| `taskActionResult` | Decide approve/reject success copy and prevent boolean ambiguity. |
| `signatureId` | Link success toast/detail refresh to the newly created signature row. |
| `controlledFileId` | Validate response belongs to current detail page before refreshing. |
| `revisionId` | Refresh and highlight the signed revision. |
| `versionNo` | Show signed version in dialog success state and signature trace. |
| `meaningCode` | Render signature meaning tag. |
| `controlledCopyHashStatus` | Render whether controlled-copy hash is bound or not applicable; never infer status locally. |
| `evidenceStatus` | Render `SignatureEvidenceTag`; action success expects `VALID`. |
| `evidenceHashShort` | Show compact hash in signature trace; full hash only appears in detail dialog. |
| `signedAt` | Show persisted signing time. |
| `nextStatus` | Update local status label after reload completes. |

Authorization flow:

1. Admin loads authorization page.
2. Admin toggles authorization or lock state.
3. Frontend opens reason dialog.
4. Backend persists state and audit.
5. Frontend refreshes row and audit metadata.

## Error States

- Unauthorized: display backend message, keep dialog open, no optimistic success.
- Locked: display lock reason and lock until time when returned.
- Wrong password: mark password field and show inline error.
- Reject reason missing: mark reason field and keep dialog open.
- Missing file evidence: show banner error and keep task unchanged.
- Evidence verification failure: show danger tag and prevent export if backend marks export blocked.
- Authorization reason missing: block submit on frontend before API call.
- Signature configuration missing: show backend fail-fast message; do not retry with alternate algorithm or local hash calculation.

## API Field Contracts

The frontend implementation may proceed with these phase-1 backend fields:

- `approve-task` and `reject-task` return `CommonResult<DccSignatureActionRespVO>` with `taskActionResult`, `signatureId`, `controlledFileId`, `revisionId`, `versionNo`, `meaningCode`, `controlledCopyHashStatus`, `evidenceStatus`, `evidenceHashShort`, `signedAt`, `nextStatus`.
- Signature list rows return `sourceFileHashShort`, `controlledCopyHashStatus`, `controlledCopyHashShort`, `evidenceHashShort`, `payloadVersion`, `hashAlgorithm`, `keyVersion`, `evidenceStatus` and `signedAt`.
- Evidence detail returns immutable `canonicalPayload`, `canonicalPayloadFieldOrder`, `verificationStatus` and `verifiedAt`.
- Authorization rows return `authorizationState`, `electronicSignatureEnabled`, `locked`, `lockedUntil`, `latestAuditReason`, `latestAuditAt`, `latestAuditOperatorId`, `latestAuditOperatorName`.
- Authorization audit rows return `beforeState`, `afterState`, `reason`, `operatorName`, `operatedAt`.

The frontend maps `controlledCopyHashStatus=BOUND` to a visible controlled-copy hash short code and `controlledCopyHashStatus=NOT_APPLICABLE` to an empty controlled-copy hash display. It must not compute a local controlled-copy hash or infer `BOUND` from local state.

The frontend must not synthesize success, hash values, authorization state, controlled-copy hash status or evidence status when these fields are absent. Missing required response fields are integration failures and must be surfaced during testing.

## Accessibility and Responsive Behavior

- Dialogs must keep labels visible and inputs keyboard reachable.
- Tables must use explicit widths for identifiers, dates, hashes and actions.
- Hash values use monospace short code with full value in tooltip or detail dialog.
- Buttons remain text or icon+text commands; no marketing copy inside operational pages.
- On smaller screens, filters wrap without overlapping table content.

## Open Questions

- Whether signature evidence verification should run automatically on page load or only on demand.
- Whether authorization audit appears as drawer, dialog or separate tab.
- Whether export evidence preview belongs in DCC detail or export dialog.
- Exact production secret channel remains deployment-owned; it does not block frontend phase-1 implementation.

## Design Blockers

- None for the phase-1 frontend implementation. Backend response fields, evidence status, hash short codes, lock state and authorization audit mappings are defined above.
