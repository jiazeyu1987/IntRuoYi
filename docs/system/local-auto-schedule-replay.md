# Local Replay: Auto Schedule First Loop

## Purpose

This runbook reproduces the first-loop auto-schedule flow in a local IntRuoyi environment with:

- schema patch
- repeatable demo MES data
- local backend/frontend startup
- browser verification
- database verification

The demo data uses the `900xxx` id range under tenant `1`.

## Prerequisites

- MySQL container `int-ruoyi-mysql`
- Redis container `int-ruoyi-redis`
- Backend branch checked out at `D:\wt\intsched-be`
- Frontend branch checked out at `D:\ProjectPackage\Int\IntRuoyi-worktrees\auto-schedule-first-loop\yudao-ui-admin-vue3`

## Database Setup

Helper script:

```powershell
powershell -ExecutionPolicy Bypass -File D:\wt\intsched-be\script\shell\mes-auto-schedule-first-loop-demo.ps1 -Action Replay
```

The helper supports `ApplySchema`, `Clean`, `Seed`, `Verify`, `Replay`, `ExerciseApiFlow`, and `ReplayAndExercise`.

Apply schema patch:

```powershell
Get-Content D:\wt\intsched-be\sql\mysql\mes-auto-schedule-first-loop.sql -Raw |
  docker exec -i int-ruoyi-mysql mysql --force -uroot -p123456 ruoyi-vue-pro
```

Reset and load demo data:

```powershell
Get-Content D:\wt\intsched-be\sql\mysql\mes-auto-schedule-first-loop-demo-clean.sql -Raw |
  docker exec -i int-ruoyi-mysql mysql -uroot -p123456 ruoyi-vue-pro

Get-Content D:\wt\intsched-be\sql\mysql\mes-auto-schedule-first-loop-demo-data.sql -Raw |
  docker exec -i int-ruoyi-mysql mysql -uroot -p123456 ruoyi-vue-pro
```

One-command reset plus API success-path replay:

```powershell
powershell -ExecutionPolicy Bypass -File D:\wt\intsched-be\script\shell\mes-auto-schedule-first-loop-demo.ps1 -Action ReplayAndExercise
```

Expected seed:

- work order `AUTO-WO-001`
- one route, one process, one line, one workstation
- one capacity row
- one task auto-code rule
- no formal `mes_pro_task` row before publish

## Start Services

Package backend:

```powershell
mvn -pl yudao-server -am "-Dmaven.test.skip=true" package
```

Start backend on `48080` using a runtime copy, not the mutable target jar:

```powershell
$java = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot\bin\java.exe'
$builtJar = 'D:\wt\intsched-be\yudao-server\target\yudao-server.jar'
$runtimeJar = 'D:\wt\intsched-be\output\runtime\backend-auto-schedule-replay.jar'

New-Item -ItemType Directory -Force -Path (Split-Path -Parent $runtimeJar) | Out-Null
Copy-Item -LiteralPath $builtJar -Destination $runtimeJar -Force

Start-Process -FilePath $java -ArgumentList @(
  '-jar', $runtimeJar,
  '--server.port=48080',
  '--spring.profiles.active=local',
  '--spring.datasource.dynamic.datasource.master.url=jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true',
  '--spring.datasource.dynamic.datasource.master.username=root',
  '--spring.datasource.dynamic.datasource.master.password=123456',
  '--spring.datasource.dynamic.datasource.slave.url=jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&rewriteBatchedStatements=true&nullCatalogMeansCurrent=true',
  '--spring.datasource.dynamic.datasource.slave.username=root',
  '--spring.datasource.dynamic.datasource.slave.password=123456',
  '--spring.data.redis.host=127.0.0.1',
  '--spring.data.redis.port=26379'
) -WindowStyle Hidden
```

Start frontend on `3100`:

```powershell
cmd /c mklink /J D:\ProjectPackage\Int\IntRuoyi-worktrees\auto-schedule-first-loop\yudao-ui-admin-vue3\node_modules D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\node_modules

Start-Process -FilePath 'C:\Users\BJB110\AppData\Roaming\npm\pnpm.cmd' -ArgumentList @(
  'exec', 'vite', '--mode', 'env.local', '--host', '0.0.0.0', '--port', '3100'
) -WorkingDirectory 'D:\ProjectPackage\Int\IntRuoyi-worktrees\auto-schedule-first-loop\yudao-ui-admin-vue3' -WindowStyle Hidden
```

## Browser Verification

1. Open [http://localhost:3100/](http://localhost:3100/)
2. Login with:
   - tenant: `芋道源码`
   - username: `admin`
   - password: `admin123`
3. Open `/mes/pro/task`
4. Confirm the table contains work order `AUTO-WO-001`
5. Click `自动排产`
6. Click `生成预览`
7. Confirm:
   - work order count = `1`
   - generated task count = `1`
   - blocking issue count = `0`
   - preview Gantt contains one generated production task
8. Click `确认发布`
9. Confirm the publish dialog and finish publish

## Database Verification

Formal task and quantity sync:

```powershell
docker exec int-ruoyi-mysql mysql -t -uroot -p123456 ruoyi-vue-pro -e "
SELECT id, code, work_order_id, workstation_id, route_id, process_id, item_id, quantity, start_time, end_time, duration, status, remark
FROM mes_pro_task
WHERE work_order_id = 900080
ORDER BY id;

SELECT task_id, schedule_source, generated_request_id, risk_status
FROM mes_pro_task_schedule_ext
WHERE task_id IN (SELECT id FROM mes_pro_task WHERE work_order_id = 900080)
ORDER BY task_id;

SELECT id, code, quantity_scheduled
FROM mes_pro_work_order
WHERE id = 900080;
"
```

Expected result:

- one `mes_pro_task` row
- `schedule_source = AUTO`
- `quantity_scheduled = 1.00`

## Cleanup

Remove demo data:

```powershell
Get-Content D:\wt\intsched-be\sql\mysql\mes-auto-schedule-first-loop-demo-clean.sql -Raw |
  docker exec -i int-ruoyi-mysql mysql -uroot -p123456 ruoyi-vue-pro
```
