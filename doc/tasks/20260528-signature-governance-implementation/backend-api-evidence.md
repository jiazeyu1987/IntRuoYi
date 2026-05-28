# Backend API Evidence：电子签名治理 API 契约

## Scope

- Controller：`cn.iocoder.yudao.module.dcc.controller.admin.signature.governance.SignatureGovernanceController`
- Service dependencies：
  - `SignatureGovernanceRetentionService`
  - `SignatureGovernanceReviewService`
  - `SignatureGovernanceCsvService`
- 本轮只交付后端 API 契约、权限边界、VO 到服务 command 映射，以及缺少统一策略权威源时的显式阻断返回。

## API Contract

| Endpoint | Method | Permission | Service contract |
| --- | --- | --- | --- |
| `/signature-governance/retention/precheck` | POST | `signature-governance:retention:query` | `SignatureGovernanceRetentionService.precheck` |
| `/signature-governance/periodic-review/batches` | POST | `signature-governance:periodic-review:manage` | `SignatureGovernanceReviewService.createBatch` |
| `/signature-governance/csv/packages/{releaseId}/release-gate` | POST | `signature-governance:csv-package:manage` | `SignatureGovernanceCsvService.evaluateReleaseGate` |
| `/signature-governance/policies/current` | GET | `signature-governance:policy:query` | Explicit `POLICY_SOURCE_MISSING` blocker until authoritative policy source is approved |

## Data Contract

- Retention precheck request includes MinIO endpoint, bucket, Object Lock, versioning, default retention, retention mode, permission verification, owner, DCC sample and eDHR sample.
- Periodic review batch request includes owner, period, rule version, due date, scope modules, permitted modules, source projections and review signature strategy flag.
- CSV release gate request includes quality owner, required quality materials, trace relations, training records, change controls, QA approval, recovery evidence reference and engineering verification flag.
- Current policy response intentionally returns `BLOCKED` and lists `DCC`、`EDHR`、`SHOWROOM`、`INTAUTH` until a single authoritative policy source is configured.

## Auth, Validation, And Error Behavior

- All endpoints carry `@PreAuthorize` permission checks matching the shared signature governance permission namespace.
- Required request fields use controller-level validation where the service contract needs immediate API preconditions.
- Missing business prerequisites are returned as typed blocker lists, not default success.
- `SignatureGovernancePolicyServiceImpl` remains not registered as a Spring service because `SignatureGovernancePolicySourceProvider` is not yet configured. This avoids a startup side effect and prevents a false production-ready signal.

## Required Config, Services, Fixtures, And Migrations

- No new database migration in this slice.
- No production MinIO/Object Lock, recovery runtime, live quality data, or authoritative policy source is required for this unit-level API contract.
- `SignatureGovernanceReviewServiceImpl` and `SignatureGovernanceCsvServiceImpl` are registered as Spring services because they have no external source-provider dependency.

## BDD Scenarios

BDD: API exposes retention precheck blocker -> Given Object Lock is missing, When a reviewer posts retention precheck data, Then the API returns `BLOCKED` with `OBJECT_LOCK_MISSING` and does not return default success.

BDD: API exposes periodic review blocker -> Given a review owner is missing, When a quality user creates a periodic review batch, Then the API returns `BLOCKED` with `REVIEW_OWNER_MISSING`.

BDD: API keeps QA approval separate from engineering verification -> Given engineering verification passed but QA approval is missing, When CSV release gate is evaluated, Then the API returns `BLOCKED` with `QA_APPROVAL_MISSING`.

BDD: API fails closed without authoritative policy source -> Given the unified policy source is not configured, When current policy is requested, Then the API returns `BLOCKED` with `POLICY_SOURCE_MISSING`.

## TDD Evidence

RED: `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` -> FAIL, expected reason: `SignatureGovernanceController` package and class were missing.

GREEN: `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` -> PASS, 5 tests run, 0 failures, 0 errors.

RED: `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` -> FAIL, expected reason: `SignatureGovernanceReviewServiceImpl` and `SignatureGovernanceCsvServiceImpl` were not registered as Spring services for controller injection.

GREEN: `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` -> PASS, 6 tests run, 0 failures, 0 errors.

RED: `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` -> FAIL, expected reason: blocked retention precheck response used an empty-string receipt id placeholder.

GREEN: `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` -> PASS, 6 tests run, 0 failures, 0 errors after returning null for absent receipt id.

REGRESSION: `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernance* test` -> PASS, 41 tests run, 0 failures, 0 errors.

## Integration Verification

- Controller route mappings and permission strings are reflection-tested.
- Request VO to service command delegation is verified through mocked service calls.
- Response blocker codes are verified for retention, periodic review, CSV release gate and policy source absence.
- Existing retention、policy、review、CSV service contract suites still pass after controller integration.

## Observability Touchpoints

- This slice does not add persistence, audit events, metrics, or logs.
- Follow-up backend slices must add audit logging and report persistence when real receipt creation, review batch persistence, CSV package persistence, and policy source administration are implemented.

## Blockers And Downstream Needs

- Frontend API clients, pages and real E2E are still pending.
- Policy source persistence/API is still pending; current policy endpoint must remain blocked until an authoritative source is approved.
- Real Object Lock bucket, recovery rehearsal environment, quality owner data, training records and test tenant data are required before production release can be considered.
