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
