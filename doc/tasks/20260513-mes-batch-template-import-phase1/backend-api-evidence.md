# Backend API Evidence: MES batch record template import phase 1

## Scope

- `POST /mes/pro/batch-record-template/import/parse`
- `POST /mes/pro/batch-record-template/import/commit`
- `GET /mes/pro/batch-record-template/page`
- `GET /mes/pro/batch-record-template/get`
- `PUT /mes/pro/batch-record-template/update`
- `DELETE /mes/pro/batch-record-template/delete`

## API Contract And Data Contract

- Source of truth: `doc/tasks/20260513-mes-batch-template-import-phase1/api-contract.md`
- Persistence target: new MES batch-record import session and template tables in the `pro` domain
- Pilot input: the PP pressure-pump production record `.doc` sample must parse through the same upload flow as `.docx`

## Auth, Validation, And Error Behavior

- Follow existing `MES` admin permission and validation patterns
- Fail fast on missing file, unsupported content, missing import session, missing template, duplicate template code, or invalid selected source-table index
- No fallback parser path beyond the explicit `.doc`/`.docx` flow in scope

## Required Fixtures And Migrations

- Unit-test H2 schema updates for the new batch-record tables
- MySQL schema updates for the new batch-record tables
- Apache POI `.doc` and `.docx` parsing dependencies in `yudao-module-mes`

## BDD Scenarios

- `BDD: batch-processing document becomes multiple template previews`
- `BDD: commit persists only selected parsed tables`
- `BDD: template base information remains editable after import`

## RED / GREEN Evidence

- RED: `mvn -pl yudao-module-mes -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest,MesProBatchRecordTemplateControllerTest" test` -> FAIL, the resumed branch initially could not compile or execute Phase 1 tests because `ErrorCodeConstants.java` was broken, the commit request VO no longer matched the locked `selectedTableIndexes[]` contract, and the batch-record H2 schema lagged behind the DO fields.
- GREEN: `mvn -pl yudao-module-mes -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest,MesProBatchRecordTemplateControllerTest" test` -> PASS, the Phase 1 parser, import service, template CRUD, controller mappings, and focused DB checks all pass together.

## Contract Verification

- PASS. The parse endpoint still returns `candidates[]`, commit accepts `{ importId, selectedTableIndexes[] }`, and page/get/update/delete stay on the locked Phase 1 routes.

## Observability Touchpoints

- None added in Phase 1 beyond normal exception surfacing and request handling

## Blockers And Downstream Needs

- No remaining blockers inside the scoped Phase 1 backend slice.
