package cn.iocoder.yudao.module.mes.service.pro.schedulerworkbench;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProSchedulerWorkbenchMapperXmlTest {

    private static final Path MAPPER_XML = Path.of("src", "main", "resources",
            "mapper", "pro", "schedulerworkbench", "MesProSchedulerWorkbenchMapper.xml");

    @Test
    void selectTodayAvailableCapacity_shouldFilterBySelectedDateThroughScheduledTasks() throws IOException {
        String mapperXml = Files.readString(MAPPER_XML, StandardCharsets.UTF_8);
        String sql = selectSql(mapperXml, "selectTodayAvailableCapacity");

        assertTrue(sql.contains("EXISTS"), "今日可用产能必须通过当天已排任务限定工序快照");
        assertTrue(sql.contains("mes_pro_task_schedule_ext"), "今日可用产能必须关联任务排程扩展表");
        assertTrue(sql.contains("mes_pro_task"), "今日可用产能必须关联生产任务表");
        assertTrue(sql.contains("task.start_time &gt;= #{beginTime}"), "今日可用产能必须使用 beginTime");
        assertTrue(sql.contains("task.start_time &lt; #{endTime}"), "今日可用产能必须使用 endTime");
        assertTrue(sql.contains("task_ext.schedule_order_process_id = process_snapshot.id"),
                "今日可用产能必须按排产工序快照关联任务，避免全量统计");
    }

    @Test
    void selectBottlenecks_shouldPointToScheduleRoute() throws IOException {
        String mapperXml = Files.readString(MAPPER_XML, StandardCharsets.UTF_8);
        String sql = selectSql(mapperXml, "selectBottlenecks");

        assertTrue(sql.contains("'/mes/pro/schedule-route' AS targetPath"),
                "工作台瓶颈入口必须指向工艺路线正式路由");
        assertTrue(!sql.contains("'/mes/pro/route' AS targetPath"),
                "工作台瓶颈入口不得再指向旧工艺路线路由");
    }

    private static String selectSql(String mapperXml, String selectId) {
        Pattern pattern = Pattern.compile("<select id=\"" + selectId + "\"[\\s\\S]*?</select>");
        Matcher matcher = pattern.matcher(mapperXml);
        assertTrue(matcher.find(), "Mapper XML 缺少 select: " + selectId);
        return matcher.group();
    }

}
