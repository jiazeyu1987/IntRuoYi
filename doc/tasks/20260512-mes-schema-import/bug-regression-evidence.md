# Bug Regression Evidence: MES schema import

## Bug

After the MES module routes were enabled, the admin UI could reach the MES controllers but the material item and MES home pages returned system exceptions.

Affected paths:

- `/admin-api/mes/md/item-type/simple-list`
- `/admin-api/mes/md/item/page?pageNo=1&pageSize=10`
- `/admin-api/mes/home-statistics/summary`
- `/admin-api/mes/home-statistics/work-order-status`
- `/admin-api/mes/home-statistics/production-trend`

## Expected

The affected endpoints must execute real MySQL queries and return normal business responses with `code=0`.

## Reproduction

Open the MES home page or MES material item page after enabling the MES module. Backend logs show missing-table SQL exceptions for MES tables, and the frontend displays system exception toasts.

## Root Cause

The local MySQL database had not imported the MES tables required by the now-enabled MES module. The routes existed, but mapper queries failed against missing tables such as `mes_md_item`, `mes_md_item_type`, `mes_pro_work_order`, and `mes_pro_feedback`. MES home statistics also queries `mes_dv_machinery`, `mes_pro_andon_record`, and `mes_dv_repair`.

## RED:

- `docker exec int-ruoyi-mysql mysql -uroot -p123456 -D ruoyi-vue-pro -N -e "SELECT table_name FROM information_schema.tables WHERE table_schema = 'ruoyi-vue-pro' AND table_name IN ('mes_md_item','mes_md_item_type','mes_pro_work_order','mes_pro_feedback','mes_dv_machinery','mes_pro_andon_record','mes_dv_repair') ORDER BY table_name;"` -> FAIL, no required MES tables returned.
- Backend log `D:\ProjectPackage\Int\IntRuoyi\output\runtime\backend-20260512-200448.out.log` showed `SQLSyntaxErrorException` for missing MES tables during real frontend paths.

## GREEN:

- `cmd /c "docker exec -i int-ruoyi-mysql mysql -uroot -p123456 ruoyi-vue-pro < sql\mysql\20260512_mes_schema.sql"` -> PASS.
- MySQL `information_schema.tables` check returned all seven required MES tables.
- Mapper-equivalent SQL for the affected item and MES home queries executed successfully.
- Authenticated API checks with local `admin/admin123`, `tenant-id: 1` returned `code=0` for all affected paths.

## Verification

Verified against local backend `http://localhost:48081` using a real login token. Backend log tail after the authenticated requests showed the expected prepared SQL and no new `SQLSyntaxErrorException` for the fixed tables.

## Blockers

None for this MES bug fix.
