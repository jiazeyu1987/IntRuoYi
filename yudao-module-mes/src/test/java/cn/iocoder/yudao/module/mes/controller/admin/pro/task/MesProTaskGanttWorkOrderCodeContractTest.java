package cn.iocoder.yudao.module.mes.controller.admin.pro.task;

import cn.iocoder.yudao.module.mes.controller.admin.pro.task.vo.GanttDataRespVO;
import io.swagger.v3.oas.annotations.media.Schema;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProTaskGanttWorkOrderCodeContractTest {

    private static final Path PROJECT_DIR = Path.of("").toAbsolutePath();

    @Test
    void ganttRespVo_shouldExposeWorkOrderCodeForFrontendIdentity() throws Exception {
        Field field = GanttDataRespVO.class.getDeclaredField("workOrderCode");
        Schema schema = field.getAnnotation(Schema.class);

        assertEquals("生产工单编码", schema.description());
        assertEquals("MO-GANTT-001", new GanttDataRespVO().setWorkOrderCode("MO-GANTT-001").getWorkOrderCode());
    }

    @Test
    void currentAndPreviewGanttPaths_shouldPopulateWorkOrderCodeFromWorkOrder() throws Exception {
        String controller = readSource("src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/task/MesProTaskController.java");
        String currentGanttMethod = between(
                controller,
                "public CommonResult<List<GanttDataRespVO>> listGanttTaskList",
                "private List<MesProTaskRespVO> buildTaskRespVOList");

        assertEquals(2, count(currentGanttMethod, ".setWorkOrderCode(workOrder.getCode())"),
                "当前排产甘特图的工单项目行和任务行都必须使用正式工单编码");

        String autoScheduleService = readSource(
                "src/main/java/cn/iocoder/yudao/module/mes/service/pro/schedule/MesProAutoScheduleServiceImpl.java");
        String previewBuildMethod = between(
                autoScheduleService,
                "private List<GanttDataRespVO> buildPreviewTasks",
                "private List<GanttLinkRespVO> buildPreviewLinks");

        assertTrue(previewBuildMethod.contains(".setWorkOrderCode(workOrder.getCode())"),
                "自动排产预览的工单项目行必须使用正式工单编码");
        assertTrue(previewBuildMethod.contains("workOrder.getCode()))"),
                "自动排产预览任务行必须从对应工单传递正式工单编码");
        assertTrue(autoScheduleService.contains("String workOrderCode"),
                "自动排产预览任务行转换方法必须接收对应工单编码");
        assertTrue(autoScheduleService.contains(".setWorkOrderCode(workOrderCode)"),
                "自动排产预览任务行 VO 必须继承对应工单编码");
    }

    @Test
    void currentGanttPath_shouldResolveProcessFromScheduleSnapshotAndSkipLegacyNonProcessRows() throws Exception {
        String controller = readSource("src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/task/MesProTaskController.java");
        String currentGanttMethod = between(
                controller,
                "public CommonResult<List<GanttDataRespVO>> listGanttTaskList",
                "private List<MesProTaskRespVO> buildTaskRespVOList");

        assertTrue(currentGanttMethod.contains("scheduleOrderProcessMapper.selectListByIds("),
                "当前排产甘特图必须按任务排产扩展批量加载冻结的排产工序快照");
        assertTrue(currentGanttMethod.contains("MesProTaskScheduleExtDO::getScheduleOrderProcessId"),
                "当前排产甘特图必须从任务排产扩展提取 scheduleOrderProcessId");
        assertTrue(currentGanttMethod.contains("GanttTaskRange workOrderRange = resolveWorkOrderGanttRange(woTasks);"),
                "工单 project 行必须聚合全部子任务时间，历史非工序任务仍能贡献折叠摘要范围");
        assertTrue(currentGanttMethod.contains(".setStartDate(workOrderRange.startDate()).setEndDate(workOrderRange.endDate())"),
                "工单 project 行必须输出聚合后的起止时间");
        assertTrue(currentGanttMethod.contains("if (!shouldRenderGanttProcessTask(task, taskExt))"),
                "历史 process_id=0 且无排产快照的旧任务不能作为工序 task 行输出");
        assertTrue(currentGanttMethod.contains(".setProcess(resolveGanttTaskProcessName(task, taskExt, scheduleOrderProcessMap, processMap))"),
                "工序 task 行必须通过统一解析器输出真实工序名称");
        assertTrue(controller.contains("private boolean shouldRenderGanttProcessTask(MesProTaskDO task, MesProTaskScheduleExtDO taskExt)"),
                "历史非工序任务过滤必须集中在命名清晰的 helper 中");
        assertTrue(controller.contains("private String resolveGanttTaskProcessName("),
                "工序名解析必须集中在命名清晰的 helper 中");
        assertTrue(controller.contains("生产排产甘特图任务引用不存在的排产工序快照"),
                "缺少排产工序快照时必须 fail fast，不能返回空工序给前端");
        assertTrue(controller.contains("生产排产甘特图任务缺少工序名称"),
                "缺少工序名称时必须 fail fast，不能返回空工序给前端");

        String mapper = readSource(
                "src/main/java/cn/iocoder/yudao/module/mes/dal/mysql/pro/scheduleorder/MesProScheduleOrderProcessMapper.java");
        assertTrue(mapper.contains("default List<MesProScheduleOrderProcessDO> selectListByIds(Collection<Long> ids)"),
                "排产工序 mapper 必须提供按快照 ID 批量读取方法");
        assertTrue(mapper.contains(".in(MesProScheduleOrderProcessDO::getId, ids)"),
                "排产工序快照批量读取必须按 ID 精确查询");
    }

    private static String readSource(String relativePath) throws Exception {
        return Files.readString(PROJECT_DIR.resolve(relativePath), StandardCharsets.UTF_8);
    }

    private static String between(String source, String startToken, String endToken) {
        int start = source.indexOf(startToken);
        int end = source.indexOf(endToken, start);
        assertTrue(start >= 0, "缺少源码片段起点: " + startToken);
        assertTrue(end > start, "缺少源码片段终点: " + endToken);
        return source.substring(start, end);
    }

    private static int count(String source, String needle) {
        int count = 0;
        int index = source.indexOf(needle);
        while (index >= 0) {
            count++;
            index = source.indexOf(needle, index + needle.length());
        }
        return count;
    }
}
