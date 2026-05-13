# Scope

- DCC approval completion
- DCC post-approval status transition
- DCC stamp generation and published binary readiness

## Contract

- Completing an approval task for a DCC-controlled process must advance the DCC file out of the pending approval state.
- If the category requires controlled publication, the backend must produce the expected publish artifact instead of leaving the record half-finished.
- Failures in post-approval finalization must be explicit in DCC state and logs.

## Validation

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileFinalizationServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- Real isolated-runtime approval verification -> PASS after notify-template seed repair and runtime seed application

## BDD:

- 审批人完成 DCC 审批后受控文件进入发布态

## RED:

- `PUT /admin-api/bpm/task/approve` for task `cbdacb80-4eca-11f1-a751-00155db32d8f` -> FAIL before the fix, returning `当前通知公告不存在`
- Database state after the failed approval remained:
  - `dcc_controlled_file.status = APPROVING`
  - no stamp row update
  - runtime task still present

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileFinalizationServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `PUT /admin-api/bpm/task/approve` for task `cbdacb80-4eca-11f1-a751-00155db32d8f` -> PASS after seed repair

## Verification

- The repaired notify-template seed now matches the real `system_notify_template` table shape.
- Approval completion now reaches DCC finalization without throwing on missing notify templates.
- The approved record moved to `STAMPED`, created a stamped `infra_file`, and no longer has a runtime todo task.

## Blockers

- Initial blocker: the DCC notify-template seed existed in the repo but was invalid for the current `system_notify_template` schema and therefore had never been applied successfully to the isolated runtime.
