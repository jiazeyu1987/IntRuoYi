# Execution Log: 修复展厅讲解提交链路自动推进发布

BDD: 讲解提交后不得自动生效 -> Given 一个已生成讲解稿和讲解音频的讲解版本 / When 用户在讲解工作台执行提交动作 / Then 后端只能把状态推进到待主管审批，不能在同一次请求里自动完成主管审批、高昕审批和发布。

BDD: 讲解只有人工审批并确认发布后才生效 -> Given 一个讲解版本已经依次完成主管审批和高昕审批 / When 用户显式执行发布确认 / Then 讲解版本才允许进入 `PUBLISHED` 并被 live 读取链路使用。

BDD: 已批准但未发布的讲解不能被误判为已生效 -> Given 一个讲解版本状态为 `APPROVED` 但尚未发布 / When 后台工作台展示当前状态 / Then 界面必须明确显示“已批准待发布”而不是“已发布”或成功生效。

BLOCKED: 2026-05-20 live showroom 产品页回归故障 -> 当前用户请求切换到更高优先级的运行问题，`/admin-api/showroom/product/page` 再次出现 `Unknown column 'cover_image' in 'field list'`。影响：本任务暂停，待 live schema 回归问题修复后从 RED 测试继续。
