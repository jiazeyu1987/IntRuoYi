BDD: batch-processing document becomes candidate previews -> Given the pilot `.doc` file contains multiple top-level production-record tables, When the operator uploads it through the MES batch-record template import flow, Then the system returns a parse preview containing `candidates[]`, one candidate per top-level table, and does not yet create official template rows.

BDD: commit persists only selected source-table indexes -> Given a successful parse preview with multiple table candidates, When the operator submits `{ importId, selectedTableIndexes[] }`, Then the system creates template rows only for those source-table indexes using the parse-result default template code and name, and marks the import session as committed.

BDD: template base information remains editable after import -> Given imported template rows already exist, When the operator updates template code, template name, sort, status, process binding, product name, or remark, Then the system persists only those base-information changes without introducing execution, signoff, or export behavior in Phase 1.

RED: `mvn -f yudao-module-mes/pom.xml "-Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest,MesProBatchRecordTemplateControllerTest" test` -> FAIL, the initial Phase 1 worktree slice had malformed batch-record source files, a commit-request contract mismatch, and missing `.doc` parser wiring.

GREEN: `mvn -f yudao-module-mes/pom.xml "-Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest,MesProBatchRecordTemplateControllerTest" test` -> PASS

GREEN: `Get-FileHash 'C:\Users\BJB110\Desktop\2\2\RE-PP-ID-01（A 1）球囊扩张压力泵生产记录(1).doc' -Algorithm SHA256` and `Get-FileHash 'D:\wt\rbt-be-clean\yudao-module-mes\src\test\resources\fixtures\pressure-pump-record.doc' -Algorithm SHA256` -> PASS, both hashes are `830A89A2E116ACA4AB9ECD63A9345F5A288998DD1DDE4A434A612B7BA57C103E`.
