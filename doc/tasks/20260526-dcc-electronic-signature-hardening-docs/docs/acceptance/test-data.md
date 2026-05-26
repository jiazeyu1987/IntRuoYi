# Test Data: DCC 电子签名强化

## Purpose and Scope

本文定义后续实现和 E2E 所需真实测试数据。所有数据必须属于独立测试租户，禁止修改芋道源码租户数据，禁止用备份数据方案代替真实测试环境。

## Evidence Reviewed

- `docs/acceptance/e2e-plan.md`
- `docs/acceptance/subagent-driven-plan.md`
- `docs/login-access.md`
- `docs/server-access.md`
- Project baseline: E2E must use real data and real user paths.

## Required Test Data

Users:

- `dcc_signature_admin`
  - Has `dcc:controlled-file:signature:manage`.
  - Can enable/disable authorization and view audits.
- `dcc_signature_reviewer`
  - Has DCC review permission.
  - Known password for signature.
  - Initially enabled for happy path.
- `dcc_signature_approver`
  - Has DCC approve permission.
  - Known password for release approval.
- `dcc_signature_unauthorized`
  - Has assigned DCC task but no signature authorization record.
- `dcc_signature_locked`
  - Used for password failure lock scenario.

DCC data:

- One category with approval route covering review and approval stages.
- One controlled file with source file, revision/version, and generated readable/controlled copy artifact.
- One pending review task assigned to `dcc_signature_reviewer`.
- One pending approval task assigned to `dcc_signature_approver`.
- One pending task assigned to `dcc_signature_unauthorized`.
- One completed file for export evidence path.

Policy/config:

- Password failure window: 15 minutes.
- Password failure threshold: 5 consecutive wrong passwords within the window.
- Lock duration: 30 minutes unless an administrator unlocks with a recorded reason.
- Evidence payload version: `v1`.
- Evidence hash algorithm: `HMAC_SHA256` over the Worker D canonical evidence payload.
- Evidence key version and HMAC secret from the deployment configuration; missing config must fail fast during implementation or runtime verification.
- Required permissions and menu role mapping for DCC electronic signature page.

Expected records:

- Authorization row for enabled users.
- No authorization row for unauthorized user.
- Authorization audit rows created during tests.
- Failure audit rows created during wrong-password tests.
- Signature rows created during successful signing tests.

## Reset Procedure

1. Delete test-created signature rows by controlled file IDs used by this suite.
2. Delete authorization audit rows for test users.
3. Delete failure audit rows for test users.
4. Reset authorization states:
   - admin remains enabled if needed.
   - reviewer and approver enabled.
   - unauthorized user has no authorization record.
   - locked user unlocked unless the specific test starts from locked state.
5. Reset DCC files and BPM tasks to the fixture state through approved test data scripts.
6. Do not modify live approval matrix or non-test tenant rows.

## Data Ownership

- Test tenant data owner: DCC test operator.
- Code owner: IntRuoyi DCC backend/frontend maintainers.
- QA owner: DCC E2E verifier.
- Any SQL reset script must be scoped by tenant ID and test identifiers.

## Subagent Data Gate

- Worker A owns data model and tenant-scoped fixture/reset requirements.
- Worker B2/Worker B owns frontend/API entry readiness for the data-driven paths.
- Worker C consumes only confirmed real test tenant data and records blockers when data is missing.
- Reviewer must verify reset SQL or scripts include tenant ID and test identifiers before any destructive reset.
- No Worker may modify 芋道源码 tenant data, live approval matrix rows, or non-test tenant files to make E2E pass.

## Test Blockers

- The following are implementation/E2E PRECONDITIONS, not documentation package release blockers.
- PRECONDITION: Missing known passwords for test users blocks signature E2E.
- PRECONDITION: Missing readable source file or required controlled-copy/export artifact blocks evidence and export tests.
- PRECONDITION: Missing DCC approval task assignment blocks the browser signing path.
- PRECONDITION: Missing export entry blocks export evidence E2E.
- PRECONDITION: Unknown tenant ID blocks safe reset procedure.
