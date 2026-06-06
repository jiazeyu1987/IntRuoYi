# 复验报告：发布展柜产品矩形布局

## Objective

复验手动发布展厅时，后端发布输出必须携带每个展柜产品的矩形布局字段，并且缺失或非法布局必须 fail fast，不得生成默认平均网格。

## Requirement Checklist

- PASS：Website index 与 legacy projection 产品条目包含 `layoutX/layoutY/layoutWidth/layoutHeight`。
- PASS：发布阶段读取原始展柜产品映射，并复用画布布局校验，缺失或非法布局抛出 `SHOWROOM_RELEASE_HALL_BLOCKED`。
- PASS：发布 hash/signature 纳入布局字段，避免布局变化被发布完整性检查遗漏。
- PASS：本次复验未操作服务器、未修改远程环境、未引入 fallback。

## Commands

- `git show --stat --oneline --decorate -1` -> PASS，确认 HEAD 为 `459a890b47 任务: 发布展柜矩形布局`。
- `mvn -pl yudao-module-showroom "-Dtest=ShowroomReleaseWebsiteIndexAssemblyTest,ShowroomReleasePublisherServiceTest,ShowroomReleaseDocumentApiTest" test` -> PASS，13 tests passed。
- `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence doc\tasks\20260606-showroom-publish-hall-layout\backend-api-evidence.md` -> PASS。
- `python C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --task-id 20260606-showroom-publish-hall-layout --mode preview` -> PASS，delete/blocked/warnings 均为 `<none>`。

## Result

PASS。后端发布契约满足任务目标，无未覆盖的后端必需项。

## Blockers

无阻塞。
