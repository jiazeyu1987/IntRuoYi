# Bug Regression Evidence: BPM schema repair

## Bug Summary

The BPM admin pages returned `[工作流模块 yudao-module-bpm - 表结构未导入]` because the live MySQL database used by the backend did not contain the BPM `bpm_*` tables.

## Expected Behavior

After `yudao-module-bpm` is enabled, real BPM UI paths should query `bpm_*` tables successfully and return business responses (`code=0`) instead of the schema-not-imported response.

## Reproduction

- RED: Playwright login and navigation to `/bpm/manager/model` triggered `GET /admin-api/bpm/category/simple-list` and returned `{"code":501,"msg":"[工作流模块 yudao-module-bpm - 表结构未导入][参考 https://cloud.iocoder.cn/bpm/ 开启]","data":null}`.
- RED: `docker exec int-ruoyi-mysql mysql -uroot -p123456 -D ruoyi-vue-pro -N -e "SHOW TABLES LIKE 'bpm_%';"` returned no rows.

## Root Cause

The backend module was already enabled, but the live MySQL instance at `127.0.0.1:23306` did not contain the BPM base tables. `bpm_category` was missing first, which caused the global BPM missing-schema handler to return the 501 response.

## Regression Test

- `node doc/tasks/20260512-bpm-schema-repair/scripts/generate-bpm-base-schema.cjs`
- `node doc/tasks/20260512-bpm-schema-repair/scripts/validate-bpm-schema.cjs`
- `doc/tasks/20260512-bpm-schema-repair/scripts/MysqlSchemaRunner.java`
- Real Playwright smoke on `/bpm/manager/model` and `/bpm/manager/process-tasnk`

These checks guarantee the BPM schema file exists, covers every BPM DO table, imports cleanly, and keeps the real UI paths on `code=0`.

## GREEN

- GREEN: `node doc/tasks/20260512-bpm-schema-repair/scripts/validate-bpm-schema.cjs` -> PASS.
- GREEN: `java -cp "C:\Users\BJB110\.m2\repository\com\mysql\mysql-connector-j\8.0.33\mysql-connector-j-8.0.33.jar" doc\tasks\20260512-bpm-schema-repair\scripts\MysqlSchemaRunner.java "jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true" root 123456 sql\mysql\20260512_bpm_base_schema.sql` -> PASS.
- GREEN: Playwright BPM model and task pages -> PASS, both real UI paths return `code=0`.
- `node doc/tasks/20260512-bpm-schema-repair/scripts/generate-bpm-base-schema.cjs` -> PASS.
- `node doc/tasks/20260512-bpm-schema-repair/scripts/validate-bpm-schema.cjs` -> PASS.
- `java -cp "C:\Users\BJB110\.m2\repository\com\mysql\mysql-connector-j\8.0.33\mysql-connector-j-8.0.33.jar" doc\tasks\20260512-bpm-schema-repair\scripts\MysqlSchemaRunner.java "jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true" root 123456 sql\mysql\20260512_bpm_base_schema.sql` -> PASS.
- `docker exec int-ruoyi-mysql mysql -uroot -p123456 -D ruoyi-vue-pro -e "SELECT table_name FROM information_schema.tables WHERE table_schema = 'ruoyi-vue-pro' AND table_name LIKE 'bpm_%' ORDER BY table_name;"` -> PASS, 8 BPM tables exist.
- Playwright `/bpm/manager/model` -> `/admin-api/bpm/category/simple-list` returned `{"code":0,"msg":"","data":[]}`.
- Playwright `/bpm/manager/process-tasnk` -> `/admin-api/bpm/task/manager-page?pageNo=1&pageSize=10&name=` returned `{"code":0,"msg":"","data":{"total":0,"list":[]}}`.

## Verification

- `node doc/tasks/20260512-bpm-schema-repair/scripts/validate-bpm-schema.cjs` -> PASS.
- `java -cp "C:\Users\BJB110\.m2\repository\com\mysql\mysql-connector-j\8.0.33\mysql-connector-j-8.0.33.jar" doc\tasks\20260512-bpm-schema-repair\scripts\MysqlSchemaRunner.java "jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true" root 123456 sql\mysql\20260512_bpm_base_schema.sql` -> PASS.
- `docker exec int-ruoyi-mysql mysql -uroot -p123456 -D ruoyi-vue-pro -e "SELECT table_name FROM information_schema.tables WHERE table_schema = 'ruoyi-vue-pro' AND table_name LIKE 'bpm_%' ORDER BY table_name;"` -> PASS.
- Playwright BPM pages -> PASS, both model and task paths return `code=0`.

## Risk And Regression Scope

Risk is limited to BPM base schema creation in MySQL. No fallback branch, mock data path, or API contract was added.

## Blockers And Follow-Up

No blocker remains. Any fresh local database still needs the BPM SQL import before BPM pages can work.
