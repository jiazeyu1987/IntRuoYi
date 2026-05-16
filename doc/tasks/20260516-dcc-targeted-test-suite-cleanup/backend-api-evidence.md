# Backend API Evidence

## Scope

This task repairs the DCC backend test suite just enough to unblock targeted
viewer-related regression execution. It is not the implementation task for the
separate upload-name/version-linkage feature.

## Contract

- Target regression command:
  `mvn -pl yudao-module-dcc "-Dtest=DccControlledFileQueryServiceTest,DccControlledFilePreviewDownloadApiTest" test`
- Protected preview contract under preservation:
  - preview returns bytes plus `X-DCC-Preview-Watermark`
  - query service still resolves preview watermark metadata
- Failure behavior:
  - compile/test drift is fixed minimally
  - separate missing-feature tests are reported as blockers instead of being
    silently bypassed by fake production code

## Validation

- Primary command:
  - `mvn -pl yudao-module-dcc "-Dtest=DccControlledFileQueryServiceTest,DccControlledFilePreviewDownloadApiTest" test`

BDD: targeted viewer regressions can run after cleanup -> Given unrelated DCC test drift exists, When targeted Maven verification runs, Then cleanup removes the incidental compile blockers so the protected preview regression pair can reach execution.

BDD: resumed missing feature unblocks targeted regressions -> Given the targeted Maven suite becomes blocked only by the missing upload-name-option feature, When that feature slice is resumed and implemented, Then the targeted viewer-related regression suite can finish green.

RED: initial targeted Maven run -> FAIL, compile blocked by unrelated training/signature/distribution test drift and a checked-exception boundary in `DccTrainingTaskServiceImpl`.

GREEN: production/test cleanup for current drift -> PASS, after minimal fixes the targeted Maven run compiled the DCC module, executed `DccControlledFilePreviewDownloadApiTest` fully green, and advanced `DccControlledFileQueryServiceTest` to assertion-level failures instead of compile failure.

RED: final targeted Maven run still blocked by separate missing-feature tests -> FAIL, `DccControlledFileUploadNameOptionApiTest` and `DccControlledFileUploadNameOptionQueryServiceTest` reference `DccControlledFileUploadNameOptionRespVO` and corresponding production API not present in the checked-out DCC main code.

GREEN: resumed upload-name/version-linkage feature slice -> PASS, once the missing upload-name-option controller/query/VO path was aligned, the upload-name-option tests passed.

GREEN: `mvn -pl yudao-module-dcc "-Dtest=DccControlledFileQueryServiceTest,DccControlledFilePreviewDownloadApiTest,DccControlledFileUploadNameOptionApiTest,DccControlledFileUploadNameOptionQueryServiceTest" test` -> PASS, the targeted DCC backend regression suite now runs fully green.

## Verification

- The cleanup fixed:
  - checked exception handling in `DccTrainingTaskServiceImpl`
  - missing import in `DccControlledFileQueryServiceImpl`
  - stale ambiguous matcher in `DccTrainingTaskServiceTest`
  - stale distribution-medium fixture/assertion drift in DCC tests
  - stale query/finalization test setup mismatches
- The targeted viewer regression pair is no longer blocked by the original
  training/signature/distribution drift.

## Blockers

- No remaining backend regression blocker exists for the targeted DCC Maven scope.
- Commit isolation remains pending because the service worktree still contains
  adjacent dirty DCC slices outside this task.
