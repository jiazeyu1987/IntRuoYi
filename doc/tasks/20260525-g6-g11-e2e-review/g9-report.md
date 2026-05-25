logic_status: BLOCKED

usability_status: BLOCKED

ui_status: NOT_APPLICABLE

blocking_issues:

- G9 restore-data cannot be released because the Go/No-Go document explicitly marks G9 as `BLOCKED`; `restoreTriggerId`, `restoreTriggerCondition`, `SelectedBackupId`, `backupIdSelectionRule`, `preRestoreSnapshotId`, `dataOwnerApproval`, `businessImpactScope`, and `restoreValidationEvidence` are all `未指定（BLOCKED）`.
- Required real G9 inputs are missing. There is no real `restoreTriggerCondition`, `SelectedBackupId`, `backupIdSelectionRule`, `preRestoreSnapshotId`, `dataOwnerApproval`, `businessImpactScope`, or `restoreValidationEvidence`; per the task rule, this alone requires `BLOCKED`.
- The restore-data runbook defines destructive recovery requirements: same `backupId`, pre-restore snapshot, business impact scope, data owner approval, release owner approval, backup recovery operator approval, and post-restore validation evidence. Those prerequisites are not satisfied by the available evidence.
- The only available G8/G9 confirmation JSON is `script/release-readiness/templates/g8-g9-confirmation.example.json`, which is an example template with blocked placeholders. Running the allowed validator against it returned `decision=BLOCKED`.
- Existing Worker B evidence states the validator tooling passes, but real G8/G9 gates remain `BLOCKED` until real owners provide approvals and validation evidence.
- No real restore-data confirmation JSON or restore-data report artifact was found in this workspace. This review did not and must not execute `restore-data`, `backup-ops.ps1`, `docker compose`, publish, restart, or any production action.

non_blocking_suggestions:

- When a real approved data recovery incident exists, provide a real confirmation JSON separate from the example template and validate it with `script/release-readiness/validate-g8-g9-confirmations.ps1`.
- Keep G9 approval evidence separate from backup/rehearsal success evidence; backup availability does not prove restore-data approval or destructive restore completion.
- Add reviewer-readable links to the actual restore log/report paths, pre-restore snapshot evidence, MySQL/object restore evidence, login validation, and sample file validation once a real approved restore has been executed outside this review.

required_changes:

- Fill a real G9 confirmation record with `restoreTriggerCondition`, `SelectedBackupId`, `backupIdSelectionRule`, `preRestoreSnapshotId`, `dataOwnerApproval`, `businessImpactScope`, and `restoreValidationEvidence`.
- Record release owner approval and backup recovery operator approval with owner/operator names, approval time, and approval evidence.
- Provide `restoreValidationEvidence` from a real approved restore-data report containing `action=restore-data`, `status=success`, `code=INTBK-0000`, `context.backupId=<SelectedBackupId>`, `context.restorePoint=<SelectedBackupId>`, `context.preRestoreSnapshotId=<preRestoreSnapshotId>`, `logPath`, `reportPath`, MySQL restore evidence, object restore evidence, backend health evidence, frontend access evidence, login validation evidence, and sample file evidence.
- Re-run the allowed confirmation validator against the real confirmation file and attach the output before asking for G9 release approval.

final_decision: fail

evidence_commands:

- `Test-Path ..\docs\releases\20260524-int-ruoyi-ops-go-no-go.md; Test-Path ..\docs\recovery\restore-data.md; Get-ChildItem -Force ..\docs` -> both required contract documents exist at the worktree root `..\docs`, not under backend-local `docs`.
- `Get-Content -Encoding utf8 ..\docs\releases\20260524-int-ruoyi-ops-go-no-go.md` -> G9 checklist and confirmation interface show `BLOCKED`; required fields are unresolved and `restore-data` requires same `backupId` plus `preRestoreSnapshotId`.
- `Get-Content -Encoding utf8 ..\docs\recovery\restore-data.md` -> runbook requires data owner approval, release owner approval, selected backup, selection rule, business impact scope, pre-restore snapshot, same `backupId`, and restore validation evidence before G9 can proceed.
- `Get-Content -Encoding utf8 doc\tasks\20260524-release-readiness-gates-dev\worker-b-g8-g9-evidence.md` -> Worker B reports validator tooling PASS but real G9 remains `BLOCKED` until real approvals and evidence exist.
- `rg --files .. | rg '(g8-g9.*\.json|confirmation.*\.json|confirmations.*\.json|go-no-go.*\.json|restore.*evidence|restore.*report|g9.*report|worker-b-g8-g9-evidence\.md)'` -> only confirmation template JSON and Worker B evidence were found; no real G9 confirmation/report artifact was found.
- `powershell -NoProfile -ExecutionPolicy Bypass -File script\release-readiness\validate-g8-g9-confirmations.ps1 -ConfirmationPath script\release-readiness\templates\g8-g9-confirmation.example.json` -> exit code 1, JSON output `decision=BLOCKED`; G9 blockers included missing `restoreTriggerId`, `restoreTriggerCondition`, `SelectedBackupId`, `backupIdSelectionRule`, `preRestoreSnapshotId`, owner/operator approvals, `businessImpactScope`, restore report status/code/backupId/restorePoint/preRestoreSnapshotId/log/report/MySQL/object/backend/frontend/login/sample evidence, plus success-code and same-backup equality failures.
