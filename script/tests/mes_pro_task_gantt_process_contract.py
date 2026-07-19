from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
CONTROLLER = ROOT / "yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/task/MesProTaskController.java"
SCHEDULE_ORDER_PROCESS_MAPPER = ROOT / "yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/mysql/pro/scheduleorder/MesProScheduleOrderProcessMapper.java"


def require_contains(source: str, needle: str, message: str) -> None:
    if needle not in source:
        raise AssertionError(message)


def main() -> None:
    controller = CONTROLLER.read_text(encoding="utf-8")
    mapper = SCHEDULE_ORDER_PROCESS_MAPPER.read_text(encoding="utf-8")

    require_contains(
        controller,
        "import cn.hutool.core.util.StrUtil;",
        "gantt controller must use explicit blank validation for process names.",
    )
    require_contains(
        controller,
        "import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;",
        "gantt controller must load schedule-order process snapshots.",
    )
    require_contains(
        controller,
        "import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;",
        "gantt controller must inject the schedule-order process mapper.",
    )
    require_contains(
        controller,
        "private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;",
        "gantt controller must have a schedule-order process mapper dependency.",
    )
    require_contains(
        controller,
        "scheduleOrderProcessMapper.selectListByIds(",
        "gantt-list must batch-load schedule-order process snapshots by extension ids.",
    )
    require_contains(
        controller,
        "MesProTaskScheduleExtDO::getScheduleOrderProcessId",
        "gantt-list must derive snapshot ids from task schedule extensions.",
    )
    require_contains(
        controller,
        ".setProcess(resolveGanttTaskProcessName(task, taskExt, scheduleOrderProcessMap, processMap))",
        "task rows must resolve process names through the authoritative gantt helper.",
    )
    require_contains(
        controller,
        "GanttTaskRange workOrderRange = resolveWorkOrderGanttRange(woTasks);",
        "work-order project rows must aggregate schedule time from all child tasks, including legacy process_id=0 tasks.",
    )
    require_contains(
        controller,
        ".setStartDate(workOrderRange.startDate()).setEndDate(workOrderRange.endDate())",
        "work-order project rows must expose aggregate start/end dates so legacy non-process tasks still produce visible summaries.",
    )
    require_contains(
        controller,
        "if (!shouldRenderGanttProcessTask(task, taskExt))",
        "legacy tasks without process identity must not be emitted as process rows.",
    )
    require_contains(
        controller,
        "private boolean shouldRenderGanttProcessTask(MesProTaskDO task, MesProTaskScheduleExtDO taskExt)",
        "gantt controller must centralize the legacy non-process task guard.",
    )
    require_contains(
        controller,
        "private String resolveGanttTaskProcessName(",
        "gantt controller must centralize process-name resolution.",
    )
    require_contains(
        controller,
        "throw new IllegalStateException(\"生产排产甘特图任务引用不存在的排产工序快照",
        "missing schedule-order process snapshots must fail fast instead of returning null process.",
    )
    require_contains(
        controller,
        "throw new IllegalStateException(\"生产排产甘特图任务缺少工序名称",
        "missing process names must fail fast instead of returning null process.",
    )

    require_contains(
        mapper,
        "default List<MesProScheduleOrderProcessDO> selectListByIds(Collection<Long> ids)",
        "schedule-order process mapper must support batch loading by ids.",
    )
    require_contains(
        mapper,
        ".in(MesProScheduleOrderProcessDO::getId, ids)",
        "schedule-order process mapper batch loader must query ids explicitly.",
    )

    print("PASS: mes pro task gantt process contract")


if __name__ == "__main__":
    main()
