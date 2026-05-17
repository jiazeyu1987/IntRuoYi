# Backend API Evidence

## Scope

- Backend/API slice under test:
  - training recipient inheritance from distribution
  - training progress/session heartbeat endpoints
  - 600-second acknowledgement threshold
  - training execution/my-task queries
  - upload-name option read-side compile blocker repair

## RED:

- Focused DCC tests -> FAIL initially because:
  - the new training progress/session model was missing
  - existing acknowledgement only checked pending assignments
  - dedicated training-task APIs did not exist
  - read-side assignment progress fields did not exist

## GREEN:

- Focused DCC backend tests -> PASS
- `yudao-server` packaging with `-Dmaven.test.skip=true` -> PASS
- Runtime facts already observed on the isolated backend after restart:
  - training progress rows are created for distribution recipients
  - heartbeats accumulate seconds into both session and progress rows
  - acknowledgement writes `acknowledged_at` when `accumulated_view_seconds >= 600`

## Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccTrainingTaskServiceTest,DccTrainingAssignmentAckServiceTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileQueryServiceTest,DccBaseSchemaTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package` -> PASS
- Manual runtime restart on `48081` using the newly packaged jar -> PASS

## Blockers

- Clean task-only commit is still pending because this backend repository
  contains many unrelated in-progress dirty changes outside this task scope.
