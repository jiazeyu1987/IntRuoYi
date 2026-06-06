# Backend API Evidence: DCC 基础信息维护权限收紧

## Scope

- Endpoints:
  - `PUT /dcc/controlled-files/{id}/metadata`
  - `POST /dcc/controlled-files/{id}/recognize-product-name`
- Services:
  - `DccControlledFileMetadataUpdateServiceImpl`
  - `DccControlledFileProductNameRecognitionServiceImpl`

## API Contract

- Request and response bodies are unchanged.
- Authorization changed from `doc_control OR super_admin` to `doc_control` only.
- Validation, persistence, Codex CLI behavior, and existing error codes are unchanged.

## Auth And Failure Behavior

- Controller annotations now use `@ss.hasRole('doc_control')`.
- Service guard uses `permissionApi.hasAnyRoles(userId, "doc_control")` only.
- A user without `doc_control`, including `super_admin`, is rejected before file read, database update, source file read, or Codex CLI invocation.

## BDD Scenarios

- BDD: 文控可维护基础信息 -> Given `doc_control` / When metadata update is called / Then existing metadata validation and update proceed.
- BDD: 超管不能维护基础信息 -> Given only `super_admin` / When metadata update is called / Then reject before reading file.
- BDD: 文控可识别产品名称 -> Given `doc_control` / When recognition is called / Then existing recognition flow proceeds.
- BDD: 超管不能识别产品名称 -> Given only `super_admin` / When recognition is called / Then reject before source file read or Codex CLI.

## Verification

- RED: `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileMetadataUpdateControllerTest,DccControlledFileMetadataUpdateServiceTest,DccControlledFileProductNameRecognitionControllerTest,DccControlledFileProductNameRecognitionServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，old annotations/service guards still allowed `super_admin`.
- GREEN: same command -> PASS，13 tests.

## Config, Migrations, Observability

- No config changes.
- No database migrations.
- No new logging or metrics.

## Blockers

- No blockers.
