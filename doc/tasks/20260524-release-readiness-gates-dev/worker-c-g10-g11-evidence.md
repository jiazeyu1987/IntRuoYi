# Worker C G10/G11 confirmation evidence

## Task Goal

- Create a fail-closed G10/G11 confirmation validator for release readiness.
- Validate only confirmation input files.
- Do not send webhook requests, publish releases, run rollback, or run restore.

## Milestones

1. Record BDD scenarios for G10 alert routing and G11 owner matrix confirmation.
2. Add failing contract tests for missing webhook route evidence, bad notification status, incomplete owner matrix, and candidate-only owner input.
3. Implement the minimal PowerShell validator and example confirmation template.
4. Run targeted RED/GREEN verification and record evidence.

## Expected Verification

- RED: `python -X utf8 -m pytest script\tests\test_release_readiness_g10_g11_contracts.py -q`
- GREEN: `python -X utf8 -m pytest script\tests\test_release_readiness_g10_g11_contracts.py -q`

## BDD

- BDD: G10 alert routing fails closed -> Given notify is disabled, pending, unsupported, failed, missing webhook URL, missing alert target, missing alert owner, missing route coverage, or missing sent evidence / When the release reviewer validates the confirmation file / Then G10 must return `BLOCKED` and must not send a webhook.
- BDD: G11 owner matrix fails closed -> Given any required role lacks ownerName, contact, approvalTime, approvalEvidence, or currentDecision / When the release reviewer validates the confirmation file / Then G11 must return `BLOCKED`.
- BDD: owner candidates are not approvals -> Given `jiazeyu` and `tangbin` are provided only as PROD owner candidates / When the release reviewer validates the owner matrix / Then the validator must keep G11 `BLOCKED` until every required role has explicit approval evidence.

## TDD Evidence

- RED: `python -X utf8 -m pytest script\tests\test_release_readiness_g10_g11_contracts.py -q` -> FAIL, 7 tests failed because `validate-g10-g11-confirmations.ps1` and the example confirmation template were not implemented, so the validator did not output the required JSON contract.
- GREEN: `python -X utf8 -m pytest script\tests\test_release_readiness_g10_g11_contracts.py -q` -> PASS, 7 tests passed.
- REVIEW RED: `python -X utf8 -m pytest script\tests\test_release_readiness_g10_g11_contracts.py -q` -> FAIL, 3 tests failed because example webhook URLs and placeholder tokens were accepted, and prodOwnerCandidates blocked fully approved roles.
- REVIEW GREEN: `python -X utf8 -m pytest script\tests\test_release_readiness_g10_g11_contracts.py -q` -> PASS, 11 tests passed.

## Current Status

- Status: completed
- Remaining blockers: real webhook URL, alert target, send evidence, and approved owner matrix are external release prerequisites.
