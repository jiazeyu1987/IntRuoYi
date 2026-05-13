BDD: batch-processing document becomes candidate previews -> Given the pilot `.doc` file contains multiple top-level production-record tables, When the operator uploads it through the MES batch-record template import flow, Then the system returns a parse preview containing `candidates[]`, one candidate per selected top-level table, and does not yet create official template rows.

BDD: commit persists only selected source-table indexes -> Given a successful parse preview with multiple table candidates, When the operator submits `{ importId, selectedTableIndexes[] }`, Then the system creates template rows only for those source-table indexes using the parse-result default template code and name, and marks the import session as committed.

BDD: template base information remains editable after import -> Given imported template rows already exist, When the operator updates template code, template name, sort, status, process binding, product name, or remark, Then the system persists only those base-information changes without introducing execution, signoff, or export behavior in Phase 1.

RED: `mvn -f yudao-module-mes/pom.xml "-Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest,MesProBatchRecordTemplateControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, the initial Phase 1 slice had malformed sample handling, contract drift, and missing parser/runtime integration.

GREEN: `mvn -f yudao-module-mes/pom.xml "-Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest,MesProBatchRecordTemplateControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS

RED: clean `yudao-server` packaging -> FAIL, the clean worktree root `pom.xml` and `yudao-server/pom.xml` did not include `yudao-module-mes`, so the packaged backend jar contained no MES controllers.

GREEN: clean `yudao-server` packaging -> PASS, after restoring `yudao-module-mes` to the root reactor and server dependencies, `mvn -pl yudao-server -am -DskipTests package` produced a runnable jar with MES runtime support.

GREEN: pilot sample fixture integrity -> PASS, the SHA-256 of the source pilot `.doc` and the checked-in fixture `pressure-pump-record.doc` matched: `830A89A2E116ACA4AB9ECD63A9345F5A288998DD1DDE4A434A612B7BA57C103E`.

GREEN: pilot sample parse reality -> PASS, the verified pilot `.doc` produces `3` candidate templates in system flow, and the locked contract document was updated to match the verified result.

GREEN: backend HTTP verification -> PASS, direct calls to `/admin-api/mes/pro/batch-record-template/page`, `/import/parse`, and `/import/commit` succeeded against the clean backend after runtime schema alignment.

GREEN: integrated Playwright smoke support -> PASS, the clean backend on `http://127.0.0.1:48083` successfully backed the frontend real-user flow for `import -> preview -> commit -> edit -> delete`.
