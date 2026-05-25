logic_status: BLOCKED

usability_status: BLOCKED

ui_status: NOT_APPLICABLE

blocking_issues:

- G8 rollback-app cannot be released because the Go/No-Go document still marks G8 as `BLOCKED`: `rollbackTriggerId`, `rollbackTriggerCondition`, `SelectedImageTag`, `imageTagSelectionRule`, `releaseOwnerApproval`, `backupRecoveryOperatorApproval`, and `rollbackValidationEvidence` are all `未指定（BLOCKED）`.
- Required real G8 inputs are missing. There is no real `rollbackTriggerCondition`, `SelectedImageTag`, `imageTagSelectionRule`, `releaseOwnerApproval`, `backupRecoveryOperatorApproval`, or `rollbackValidationEvidence`; per the task rule, this alone requires `BLOCKED`.
- The only available confirmation JSON is `script/release-readiness/templates/g8-g9-confirmation.example.json`, which is an example template with blocked placeholders. Running the allowed validator against it returned `decision=BLOCKED`.
- Existing Worker B evidence explicitly states tooling is complete but the real G8 gate remains `BLOCKED` until real owners provide approvals and rollback validation evidence.
- No real rollback report evidence was found in this workspace. The review did not and must not execute `rollback-app`, `backup-ops.ps1`, `docker compose`, publish, restart, or any production action.

non_blocking_suggestions:

- When an approved rollback incident exists, provide a real confirmation JSON separate from the example template and validate it with `script/release-readiness/validate-g8-g9-confirmations.ps1`.
- Keep G8 and G9 approvals separate; `rollback-app` must remain application-only and must not include data restore fields as success criteria.
- Add reviewer-readable links to the actual rollback log/report paths once a real approved rollback has been executed outside this review.

required_changes:

- Fill a real G8 confirmation record with `rollbackTriggerCondition`, `SelectedImageTag`, and `imageTagSelectionRule`.
- Record release owner approval and backup recovery operator approval with owner/operator names, approval time, and approval evidence.
- Provide `rollbackValidationEvidence` from a real approved rollback report containing `action=rollback-app`, `status=success`, `code=INTBK-0000`, `context.imageTag=<SelectedImageTag>`, `logPath`, `reportPath`, backend health evidence, and frontend access evidence.
- Re-run the allowed confirmation validator against the real confirmation file and attach the output before asking for G8 release approval.

final_decision: fail

evidence_commands:

- `Test-Path docs\releases\20260524-int-ruoyi-ops-go-no-go.md; Test-Path docs\recovery\rollback-app.md; Test-Path ..\docs\releases\20260524-int-ruoyi-ops-go-no-go.md; Test-Path ..\docs\recovery\rollback-app.md` -> backend-local docs were absent; worktree-root docs both existed.
- `Get-Content -Encoding utf8 ..\docs\releases\20260524-int-ruoyi-ops-go-no-go.md` -> G8 checklist and confirmation interface show `BLOCKED` with all required fields unresolved.
- `Get-Content -Encoding utf8 ..\docs\recovery\rollback-app.md` -> runbook requires real release owner approval, backup recovery operator approval, rollback trigger condition, selected image tag, image tag selection rule, and rollback validation evidence before G8 can proceed.
- `Get-Content -Encoding utf8 doc\tasks\20260524-release-readiness-gates-dev\worker-b-g8-g9-evidence.md` -> Worker B reports validator tooling PASS but real G8 remains `BLOCKED` until real approvals and evidence exist.
- `rg --files .. | rg "(g8-g9.*\.json|confirmation.*\.json|confirmations.*\.json|go-no-go.*\.json|rollback.*evidence|rollback.*report|g8.*report|worker-b-g8-g9-evidence\.md)"` -> only confirmation template JSON and Worker B evidence were found; no real G8 confirmation/report artifact was found.
- `powershell -NoProfile -ExecutionPolicy Bypass -File script\release-readiness\validate-g8-g9-confirmations.ps1 -ConfirmationPath script\release-readiness\templates\g8-g9-confirmation.example.json` -> exit code 1, JSON output `decision=BLOCKED`; G8 blockers included missing `rollbackTriggerId`, `rollbackTriggerCondition`, `SelectedImageTag`, `imageTagSelectionRule`, owner/operator approvals, rollback report status/code/imageTag/log/report/backend/frontend evidence, plus success-code equality failures.
