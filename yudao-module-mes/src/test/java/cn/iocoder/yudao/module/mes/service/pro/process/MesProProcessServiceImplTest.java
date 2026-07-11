package cn.iocoder.yudao.module.mes.service.pro.process;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.process.vo.MesProProcessPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.process.vo.MesProProcessMachineryRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.process.vo.MesProProcessRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.process.vo.MesProProcessSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrProcessFormPermissionRuleDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.repair.MesDvRepairMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrProcessFormPermissionRuleMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessConfigMapper;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.dept.dto.DeptRespDTO;
import cn.iocoder.yudao.module.system.api.permission.RoleApi;
import cn.iocoder.yudao.module.system.api.permission.dto.RoleRespDTO;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_PROCESS_CODE_EXISTS;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProProcessServiceImplTest {

    @Mock
    private MesProProcessMapper processMapper;
    @Mock
    private MesDvMachineryProcessMapper machineryProcessMapper;
    @Mock
    private MesDvMachineryMapper machineryMapper;
    @Mock
    private MesDvRepairMapper repairMapper;
    @Mock
    private MesProRouteMapper routeMapper;
    @Mock
    private MesProRouteFlowProcessConfigMapper routeFlowProcessConfigMapper;
    @Mock
    private MesProRouteFlowProcessBatchRecordMapper routeFlowProcessBatchRecordMapper;
    @Mock
    private MesProBatchRecordReportMapper batchRecordReportMapper;
    @Mock
    private MesProEdhrProcessFormPermissionRuleMapper processFormPermissionRuleMapper;
    @Mock
    private RoleApi roleApi;
    @Mock
    private AdminUserApi adminUserApi;
    @Mock
    private DeptApi deptApi;
    @Mock
    private MesProProcessContentService processContentService;
    @Mock
    private MesProRouteProcessService routeProcessService;
    @InjectMocks
    private MesProProcessServiceImpl processService;

    @BeforeEach
    void setUpProcessIdentity() {
        org.mockito.Mockito.lenient().when(routeProcessService.getProcessIdentityMap(anyCollection()))
                .thenAnswer(invocation -> {
                    Map<Long, Long> result = new java.util.LinkedHashMap<>();
                    java.util.Collection<Long> processIds = invocation.getArgument(0);
                    processIds.stream().filter(java.util.Objects::nonNull).forEach(id -> result.put(id, id));
                    return result;
                });
    }

    @Test
    @SuppressWarnings("unchecked")
    void buildMachineryRespMap_mapsLegacyProcessBindingToCurrentIdentity() throws Exception {
        when(routeProcessService.getProcessIdentityMap(List.of(901L)))
                .thenReturn(Map.of(900L, 901L, 901L, 901L));
        when(machineryProcessMapper.selectListByProcessIds(anyCollection())).thenReturn(List.of(
                MesDvMachineryProcessDO.builder()
                        .machineryId(11L)
                        .processId(900L)
                        .tenHalfHourDailyCapacity(new BigDecimal("80"))
                        .build()));
        when(machineryMapper.selectBatchIds(Set.of(11L))).thenReturn(List.of(
                MesDvMachineryDO.builder().id(11L).code("M-11").name("设备 11").status(0).build()));
        when(repairMapper.selectListByMachineryIdsAndStatuses(anyCollection(), anyCollection()))
                .thenReturn(List.of());
        Method method = MesProProcessServiceImpl.class.getDeclaredMethod(
                "buildMachineryRespMap", java.util.Collection.class);
        method.setAccessible(true);

        Map<Long, List<MesProProcessMachineryRespVO>> result =
                (Map<Long, List<MesProProcessMachineryRespVO>>) method.invoke(processService, List.of(901L));

        assertEquals(1, result.get(901L).size());
        assertEquals(11L, result.get(901L).get(0).getMachineryId());
    }

    @Test
    void createProcess_shouldAllowDuplicateNameWhenCodeIsUnique() {
        MesProProcessSaveReqVO reqVO = baseReq("Balloon", "PROC-CLEAN-002", "清洗");
        when(processMapper.selectByProductNameAndCode("Balloon", "PROC-CLEAN-002")).thenReturn(null);

        assertDoesNotThrow(() -> processService.createProcess(reqVO));

        ArgumentCaptor<MesProProcessDO> processCaptor = ArgumentCaptor.forClass(MesProProcessDO.class);
        verify(processMapper).insert(processCaptor.capture());
        assertEquals("PROC-CLEAN-002", processCaptor.getValue().getCode());
        assertEquals("清洗", processCaptor.getValue().getName());
        verify(processMapper, never()).selectByProductNameAndName("Balloon", "清洗");
    }

    @Test
    void createProcess_shouldRejectDuplicateCodeEvenWhenNameDiffers() {
        MesProProcessSaveReqVO reqVO = baseReq("Balloon", "PROC-CLEAN-001", "终检");
        when(processMapper.selectByProductNameAndCode("Balloon", "PROC-CLEAN-001"))
                .thenReturn(MesProProcessDO.builder()
                        .id(1L)
                        .productName("Balloon")
                        .code("PROC-CLEAN-001")
                        .name("清洗")
                        .build());

        ServiceException exception = assertThrows(ServiceException.class, () -> processService.createProcess(reqVO));

        assertEquals(PRO_PROCESS_CODE_EXISTS.getCode(), exception.getCode());
        verify(processMapper, never()).insert(org.mockito.ArgumentMatchers.any(MesProProcessDO.class));
    }

    @Test
    void getProcessPageWithCapacity_shouldAttachAllRouteNamesForPageProcesses() {
        MesProProcessPageReqVO reqVO = new MesProProcessPageReqVO();
        MesProProcessDO processWithRoutes = MesProProcessDO.builder()
                .id(10L)
                .code("PROC-PRESS-001")
                .name("压力泵装配")
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build();
        MesProProcessDO processWithoutRoutes = MesProProcessDO.builder()
                .id(20L)
                .code("PROC-FREE-001")
                .name("独立工序")
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build();
        when(processMapper.selectPage(reqVO)).thenReturn(new PageResult<>(List.of(processWithRoutes, processWithoutRoutes), 2L));
        when(machineryProcessMapper.selectListByProcessIds(anyCollection())).thenReturn(List.of());
        when(routeProcessService.getRouteProcessListByProcessIds(anyCollection())).thenReturn(List.of(
                MesProRouteProcessDO.builder().id(1001L).routeId(101L).processId(10L).sort(1).build(),
                MesProRouteProcessDO.builder().id(1002L).routeId(102L).processId(10L).sort(2).build()
        ));
        when(routeMapper.selectBatchIds(anyCollection())).thenReturn(List.of(
                MesProRouteDO.builder().id(101L).code("ROUTE-PUMP").name("压力泵").build(),
                MesProRouteDO.builder().id(102L).code("ROUTE-TEST").name("测试路线").build()
        ));

        PageResult<MesProProcessRespVO> result = processService.getProcessPageWithCapacity(reqVO);

        assertEquals(2L, result.getTotal());
        assertEquals(2, result.getList().get(0).getRouteList().size());
        assertEquals(101L, result.getList().get(0).getRouteList().get(0).getId());
        assertEquals("ROUTE-PUMP", result.getList().get(0).getRouteList().get(0).getCode());
        assertEquals("压力泵", result.getList().get(0).getRouteList().get(0).getName());
        assertEquals("测试路线", result.getList().get(0).getRouteList().get(1).getName());
        assertEquals(List.of(), result.getList().get(1).getRouteList());
    }

    @Test
    void getProcessPageWithCapacity_shouldPassRouteIdToMapperForRouteFilter() {
        MesProProcessPageReqVO reqVO = new MesProProcessPageReqVO();
        reqVO.setRouteId(101L);
        when(processMapper.selectPage(reqVO)).thenReturn(new PageResult<>(List.of(), 0L));

        PageResult<MesProProcessRespVO> result = processService.getProcessPageWithCapacity(reqVO);

        assertEquals(0L, result.getTotal());
        verify(processMapper).selectPage(reqVO);
        assertNull(reqVO.getCode());
    }

    @Test
    void getProcessPageWithCapacity_shouldAttachStructuredBatchRecordFormsAndFillers() {
        MesProProcessPageReqVO reqVO = new MesProProcessPageReqVO();
        MesProProcessDO process = MesProProcessDO.builder()
                .id(30L)
                .code("PROC-RT000006-001")
                .name("组装Ⅰ工序生产记录")
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build();
        when(processMapper.selectPage(reqVO)).thenReturn(new PageResult<>(List.of(process), 1L));
        when(machineryProcessMapper.selectListByProcessIds(anyCollection())).thenReturn(List.of());
        when(routeProcessService.getRouteProcessListByProcessIds(anyCollection())).thenReturn(List.of(
                MesProRouteProcessDO.builder().id(922665L).routeId(922067L).processId(30L).sort(5).build()
        ));
        when(routeMapper.selectBatchIds(anyCollection())).thenReturn(List.of(
                MesProRouteDO.builder().id(922067L).code("RT000006").name("球囊扩张压力泵").build()
        ));
        when(routeFlowProcessConfigMapper.selectListByRouteProcessIdsAndUseType(anyCollection(), org.mockito.ArgumentMatchers.eq("BATCH")))
                .thenReturn(List.of(MesProRouteFlowProcessConfigDO.builder()
                        .id(9001L)
                        .routeId(922067L)
                        .routeProcessId(922665L)
                        .useType("BATCH")
                        .enabled(true)
                        .build()));
        when(routeFlowProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(anyCollection(), org.mockito.ArgumentMatchers.eq("BATCH")))
                .thenReturn(List.of(MesProRouteFlowProcessBatchRecordDO.builder()
                        .routeFlowProcessConfigId(9001L)
                        .routeId(922067L)
                        .routeProcessId(922665L)
                        .useType("BATCH")
                        .batchRecordReportId("report-assembly-1")
                        .reportSort(1)
                        .build()));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection())).thenReturn(List.of(
                report("report-assembly-1", "组装Ⅰ工序生产记录")
        ));
        when(processFormPermissionRuleMapper.selectEnabledFillRules(922665L, "report-assembly-1")).thenReturn(List.of(
                new MesProEdhrProcessFormPermissionRuleDO()
                        .setRuleType("FILL")
                        .setCandidateSourceType("ROLE")
                        .setCandidateSourceIds("910297")
                        .setEnabled(true),
                new MesProEdhrProcessFormPermissionRuleDO()
                        .setRuleType("QUALITY_FILL")
                        .setCandidateSourceType("DEPT")
                        .setCandidateSourceIds("1001")
                        .setEnabled(true),
                new MesProEdhrProcessFormPermissionRuleDO()
                        .setRuleType("EQUIPMENT_FILL")
                        .setCandidateSourceType("USER")
                        .setCandidateSourceIds("2001")
                        .setEnabled(true)
        ));
        when(roleApi.getRoleMap(anyCollection())).thenReturn(Map.of(
                910297L, role(910297L, "压力泵生产填写员")
        ));
        when(deptApi.getDeptMap(anyCollection())).thenReturn(Map.of(
                1001L, dept(1001L, "压力泵质量部")
        ));
        when(adminUserApi.getUserMap(anyCollection())).thenReturn(Map.of(
                2001L, user(2001L, "压力泵设备员")
        ));

        PageResult<MesProProcessRespVO> result = processService.getProcessPageWithCapacity(reqVO);

        MesProProcessRespVO row = result.getList().get(0);
        assertEquals("组装Ⅰ工序生产记录", row.getBatchRecordFormNames());
        assertEquals("压力泵生产填写员", row.getProductionFillerNames());
        assertEquals("压力泵质量部", row.getQualityFillerNames());
        assertEquals("压力泵设备员", row.getEquipmentFillerNames());
        assertEquals("report-assembly-1", row.getBatchRecordForms().get(0).getReportId());
        assertEquals("组装Ⅰ工序生产记录", row.getBatchRecordForms().get(0).getReportName());
        assertEquals("ROLE", row.getProductionFillers().get(0).getSourceType());
        assertEquals(910297L, row.getProductionFillers().get(0).getSourceId());
        assertEquals("压力泵生产填写员", row.getProductionFillers().get(0).getSourceName());
        assertEquals("DEPT", row.getQualityFillers().get(0).getSourceType());
        assertEquals(1001L, row.getQualityFillers().get(0).getSourceId());
        assertEquals("压力泵质量部", row.getQualityFillers().get(0).getSourceName());
        assertEquals("USER", row.getEquipmentFillers().get(0).getSourceType());
        assertEquals(2001L, row.getEquipmentFillers().get(0).getSourceId());
        assertEquals("压力泵设备员", row.getEquipmentFillers().get(0).getSourceName());
    }

    @Test
    void getProcessPageWithCapacity_whenRouteFiltered_shouldAttachOnlyCurrentRouteBatchRecords() {
        MesProProcessPageReqVO reqVO = new MesProProcessPageReqVO();
        reqVO.setRouteId(922067L);
        MesProProcessDO process = MesProProcessDO.builder()
                .id(30L)
                .code("ER130A41E19498")
                .name("大包装工序生产记录")
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build();
        when(processMapper.selectPage(reqVO)).thenReturn(new PageResult<>(List.of(process), 1L));
        when(machineryProcessMapper.selectListByProcessIds(anyCollection())).thenReturn(List.of());
        when(routeProcessService.getRouteProcessListByProcessIds(anyCollection())).thenReturn(List.of(
                MesProRouteProcessDO.builder().id(922051L).routeId(922051L).processId(30L).sort(1).build(),
                MesProRouteProcessDO.builder().id(922784L).routeId(922067L).processId(30L).sort(14).build()
        ));
        when(routeMapper.selectBatchIds(anyCollection())).thenReturn(List.of(
                MesProRouteDO.builder().id(922051L).code("RT000001").name("E2E-WORD-ROUTE-20260707174807").build(),
                MesProRouteDO.builder().id(922067L).code("RT000006").name("球囊扩张压力泵").build()
        ));
        when(routeFlowProcessConfigMapper.selectListByRouteProcessIdsAndUseType(anyCollection(), org.mockito.ArgumentMatchers.eq("BATCH")))
                .thenReturn(List.of(
                        MesProRouteFlowProcessConfigDO.builder()
                                .id(9001L)
                                .routeId(922051L)
                                .routeProcessId(922051L)
                                .useType("BATCH")
                                .enabled(true)
                                .build(),
                        MesProRouteFlowProcessConfigDO.builder()
                                .id(9002L)
                                .routeId(922067L)
                                .routeProcessId(922784L)
                                .useType("BATCH")
                                .enabled(true)
                                .build()
                ));
        when(routeFlowProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(anyCollection(), org.mockito.ArgumentMatchers.eq("BATCH")))
                .thenReturn(List.of(
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeFlowProcessConfigId(9001L)
                                .routeId(922051L)
                                .routeProcessId(922051L)
                                .useType("BATCH")
                                .batchRecordReportId("report-e2e")
                                .reportSort(1)
                                .build(),
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeFlowProcessConfigId(9002L)
                                .routeId(922067L)
                                .routeProcessId(922784L)
                                .useType("BATCH")
                                .batchRecordReportId("report-pressure-pump")
                                .reportSort(1)
                                .build()
                ));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection())).thenReturn(List.of(
                report("report-e2e", "大包装工序生产记录"),
                report("report-pressure-pump", "大包装工序生产记录")
        ));
        when(processFormPermissionRuleMapper.selectEnabledFillRules(922784L, "report-pressure-pump")).thenReturn(List.of(
                new MesProEdhrProcessFormPermissionRuleDO()
                        .setRuleType("FILL")
                        .setCandidateSourceType("ROLE")
                        .setCandidateSourceIds("910297")
                        .setEnabled(true)
        ));
        when(roleApi.getRoleMap(anyCollection())).thenReturn(Map.of(
                910297L, role(910297L, "压力泵生产填写员")
        ));

        PageResult<MesProProcessRespVO> result = processService.getProcessPageWithCapacity(reqVO);

        MesProProcessRespVO row = result.getList().get(0);
        assertEquals("大包装工序生产记录", row.getBatchRecordFormNames());
        assertEquals(1, row.getBatchRecordForms().size());
        assertEquals("report-pressure-pump", row.getBatchRecordForms().get(0).getReportId());
        assertEquals("压力泵生产填写员", row.getProductionFillerNames());
        verify(processFormPermissionRuleMapper, never()).selectEnabledFillRules(922051L, "report-e2e");
        verify(routeFlowProcessBatchRecordMapper).selectListByRouteProcessIdsAndUseType(
                argThat(ids -> ids.size() == 1 && ids.contains(922784L)), org.mockito.ArgumentMatchers.eq("BATCH"));
    }

    @Test
    void getProcessWithCapacity_shouldAttachRouteScopedBatchRecordAndFillers() {
        Long processId = 50L;
        Long routeId = 940000L;
        MesProProcessDO process = MesProProcessDO.builder()
                .id(processId)
                .code("PROC-JINGXI")
                .name("精洗工序")
                .status(CommonStatusEnum.ENABLE.getStatus())
                .manualShiftCapacity(new BigDecimal("740"))
                .build();
        when(processMapper.selectById(processId)).thenReturn(process);
        when(machineryProcessMapper.selectListByProcessIds(anyCollection())).thenReturn(List.of());
        when(routeProcessService.getRouteProcessListByProcessIds(anyCollection())).thenReturn(List.of(
                MesProRouteProcessDO.builder().id(940901L).routeId(940900L).processId(processId).sort(1).build(),
                MesProRouteProcessDO.builder().id(940001L).routeId(routeId).processId(processId).sort(2).build()
        ));
        when(routeMapper.selectBatchIds(anyCollection())).thenReturn(List.of(
                MesProRouteDO.builder().id(940900L).code("RT-OTHER").name("其他路线").build(),
                MesProRouteDO.builder().id(routeId).code("RT-JINGXI").name("精洗路线").build()
        ));
        when(routeFlowProcessConfigMapper.selectListByRouteProcessIdsAndUseType(anyCollection(), org.mockito.ArgumentMatchers.eq("BATCH")))
                .thenReturn(List.of(
                        MesProRouteFlowProcessConfigDO.builder()
                                .id(940010L)
                                .routeId(routeId)
                                .routeProcessId(940001L)
                                .useType("BATCH")
                                .enabled(true)
                                .build(),
                        MesProRouteFlowProcessConfigDO.builder()
                                .id(940910L)
                                .routeId(940900L)
                                .routeProcessId(940901L)
                                .useType("BATCH")
                                .enabled(true)
                                .build()
                ));
        when(routeFlowProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(anyCollection(), org.mockito.ArgumentMatchers.eq("BATCH")))
                .thenReturn(List.of(
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeId(940900L)
                                .routeProcessId(940901L)
                                .useType("BATCH")
                                .formSlotType("MAIN")
                                .batchRecordReportId("main-other")
                                .reportSort(1)
                                .build(),
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeId(routeId)
                                .routeProcessId(940001L)
                                .useType("BATCH")
                                .formSlotType("MAIN")
                                .batchRecordReportId("main-target")
                                .reportSort(1)
                                .build(),
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeId(routeId)
                                .routeProcessId(940001L)
                                .useType("BATCH")
                                .formSlotType("LOSS_REPORT")
                                .batchRecordReportId("loss-target")
                                .reportSort(2)
                                .build(),
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeId(routeId)
                                .routeProcessId(940001L)
                                .useType("BATCH")
                                .formSlotType("PROCESS_INSPECTION")
                                .batchRecordReportId("inspection-target")
                                .reportSort(3)
                                .build(),
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeId(routeId)
                                .routeProcessId(940001L)
                                .useType("BATCH")
                                .formSlotType("PARAMETER_RECORD")
                                .batchRecordReportId("parameter-target")
                                .reportSort(4)
                                .build()
                ));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection())).thenReturn(List.of(
                report("main-other", "其他路线生产记录"),
                report("main-target", "精洗工序生产记录"),
                report("loss-target", "精洗损耗单"),
                report("inspection-target", "精洗过程检验单"),
                report("parameter-target", "精洗参数记录表")
        ));
        when(processFormPermissionRuleMapper.selectEnabledFillRules(940001L, "main-target"))
                .thenReturn(List.of(
                        MesProEdhrProcessFormPermissionRuleDO.builder()
                                .id(940101L)
                                .routeProcessId(940001L)
                                .batchRecordReportId("main-target")
                                .ruleType("FILL")
                                .candidateSourceType("ROLE")
                                .candidateSourceIds("710")
                                .enabled(true)
                                .build(),
                        MesProEdhrProcessFormPermissionRuleDO.builder()
                                .id(940102L)
                                .routeProcessId(940001L)
                                .batchRecordReportId("main-target")
                                .ruleType("QUALITY_FILL")
                                .candidateSourceType("USER")
                                .candidateSourceIds("720")
                                .enabled(true)
                                .build(),
                        MesProEdhrProcessFormPermissionRuleDO.builder()
                                .id(940103L)
                                .routeProcessId(940001L)
                                .batchRecordReportId("main-target")
                                .ruleType("EQUIPMENT_FILL")
                                .candidateSourceType("DEPT")
                                .candidateSourceIds("730")
                                .enabled(true)
                                .build()
                ));
        when(roleApi.getRoleMap(List.of(710L))).thenReturn(Map.of(710L, role(710L, "生产填写角色")));
        when(adminUserApi.getUserMap(List.of(720L))).thenReturn(Map.of(720L, user(720L, "质量填写人")));
        when(deptApi.getDeptMap(List.of(730L))).thenReturn(Map.of(730L, dept(730L, "设备填写部门")));

        MesProProcessRespVO detail = processService.getProcessWithCapacity(processId, routeId);

        assertEquals("精洗工序生产记录", detail.getBatchRecordFormNames());
        assertEquals("main-target", detail.getBatchRecordForms().get(0).getReportId());
        assertEquals("精洗损耗单", detail.getLossReportFormNames());
        assertEquals("精洗过程检验单", detail.getProcessInspectionFormNames());
        assertEquals("精洗参数记录表", detail.getParameterRecordFormNames());
        assertEquals("生产填写角色", detail.getProductionFillerNames());
        assertEquals("质量填写人", detail.getQualityFillerNames());
        assertEquals("设备填写部门", detail.getEquipmentFillerNames());
        assertEquals(new BigDecimal("740"), detail.getAvailableShiftCapacityTotal());
        assertEquals("WORKER", detail.getCapacitySource());
        verify(routeFlowProcessBatchRecordMapper).selectListByRouteProcessIdsAndUseType(
                argThat(ids -> ids.size() == 1 && ids.contains(940001L)), org.mockito.ArgumentMatchers.eq("BATCH"));
    }

    @Test
    void getProcessPageWithCapacity_shouldReturnSingleMainBatchRecordPerProcess() {
        MesProProcessPageReqVO reqVO = new MesProProcessPageReqVO();
        MesProProcessDO process = MesProProcessDO.builder()
                .id(30L)
                .code("ER130A41E19498")
                .name("大包装工序生产记录")
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build();
        when(processMapper.selectPage(reqVO)).thenReturn(new PageResult<>(List.of(process), 1L));
        when(machineryProcessMapper.selectListByProcessIds(anyCollection())).thenReturn(List.of());
        when(routeProcessService.getRouteProcessListByProcessIds(anyCollection())).thenReturn(List.of(
                MesProRouteProcessDO.builder().id(922051L).routeId(922051L).processId(30L).sort(1).build(),
                MesProRouteProcessDO.builder().id(922784L).routeId(922067L).processId(30L).sort(14).build()
        ));
        when(routeMapper.selectBatchIds(anyCollection())).thenReturn(List.of(
                MesProRouteDO.builder().id(922051L).code("RT000001").name("E2E-WORD-ROUTE-20260707174807").build(),
                MesProRouteDO.builder().id(922067L).code("RT000006").name("球囊扩张压力泵").build()
        ));
        when(routeFlowProcessConfigMapper.selectListByRouteProcessIdsAndUseType(anyCollection(), org.mockito.ArgumentMatchers.eq("BATCH")))
                .thenReturn(List.of(
                        MesProRouteFlowProcessConfigDO.builder()
                                .id(9001L)
                                .routeId(922051L)
                                .routeProcessId(922051L)
                                .useType("BATCH")
                                .enabled(true)
                                .build(),
                        MesProRouteFlowProcessConfigDO.builder()
                                .id(9002L)
                                .routeId(922067L)
                                .routeProcessId(922784L)
                                .useType("BATCH")
                                .enabled(true)
                                .build()
                ));
        when(routeFlowProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(anyCollection(), org.mockito.ArgumentMatchers.eq("BATCH")))
                .thenReturn(List.of(
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeId(922051L)
                                .routeProcessId(922051L)
                                .useType("BATCH")
                                .formSlotType("MAIN")
                                .batchRecordReportId("report-e2e")
                                .reportSort(1)
                                .build(),
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeId(922067L)
                                .routeProcessId(922784L)
                                .useType("BATCH")
                                .formSlotType("MAIN")
                                .batchRecordReportId("report-pressure-pump")
                                .reportSort(1)
                                .build(),
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeId(922067L)
                                .routeProcessId(922784L)
                                .useType("BATCH")
                                .formSlotType("LOSS_REPORT")
                                .batchRecordReportId("loss-report")
                                .reportSort(2)
                                .build()
                ));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection())).thenReturn(List.of(
                report("report-e2e", "大包装工序生产记录"),
                report("report-pressure-pump", "大包装工序生产记录"),
                report("loss-report", "损耗单")
        ));

        PageResult<MesProProcessRespVO> result = processService.getProcessPageWithCapacity(reqVO);

        MesProProcessRespVO row = result.getList().get(0);
        assertEquals("大包装工序生产记录", row.getBatchRecordFormNames());
        assertEquals(1, row.getBatchRecordForms().size());
        assertEquals("report-pressure-pump", row.getBatchRecordForms().get(0).getReportId());
    }

    @Test
    void getProcessPageWithCapacity_shouldAttachExtraFormSlotColumns() {
        MesProProcessPageReqVO reqVO = new MesProProcessPageReqVO();
        MesProProcessDO process = MesProProcessDO.builder()
                .id(40L)
                .code("PROC-EXTRA-SLOT")
                .name("附属表单工序")
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build();
        when(processMapper.selectPage(reqVO)).thenReturn(new PageResult<>(List.of(process), 1L));
        when(machineryProcessMapper.selectListByProcessIds(anyCollection())).thenReturn(List.of());
        when(routeProcessService.getRouteProcessListByProcessIds(anyCollection())).thenReturn(List.of(
                MesProRouteProcessDO.builder().id(930001L).routeId(930000L).processId(40L).sort(1).build()
        ));
        when(routeMapper.selectBatchIds(anyCollection())).thenReturn(List.of(
                MesProRouteDO.builder().id(930000L).code("RT-EXTRA").name("附属表单路线").build()
        ));
        when(routeFlowProcessConfigMapper.selectListByRouteProcessIdsAndUseType(anyCollection(), org.mockito.ArgumentMatchers.eq("BATCH")))
                .thenReturn(List.of(MesProRouteFlowProcessConfigDO.builder()
                        .id(930010L)
                        .routeId(930000L)
                        .routeProcessId(930001L)
                        .useType("BATCH")
                        .enabled(true)
                        .build()));
        when(routeFlowProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(anyCollection(), org.mockito.ArgumentMatchers.eq("BATCH")))
                .thenReturn(List.of(
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeId(930000L)
                                .routeProcessId(930001L)
                                .useType("BATCH")
                                .formSlotType("MAIN")
                                .batchRecordReportId("main-report")
                                .reportSort(1)
                                .build(),
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeId(930000L)
                                .routeProcessId(930001L)
                                .useType("BATCH")
                                .formSlotType("LOSS_REPORT")
                                .batchRecordReportId("loss-report")
                                .reportSort(2)
                                .build(),
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeId(930000L)
                                .routeProcessId(930001L)
                                .useType("BATCH")
                                .formSlotType("PROCESS_INSPECTION")
                                .batchRecordReportId("inspection-report")
                                .reportSort(3)
                                .build(),
                        MesProRouteFlowProcessBatchRecordDO.builder()
                                .routeId(930000L)
                                .routeProcessId(930001L)
                                .useType("BATCH")
                                .formSlotType("PARAMETER_RECORD")
                                .batchRecordReportId("parameter-report")
                                .reportSort(4)
                                .build()
                ));
        when(batchRecordReportMapper.selectListByReportIds(anyCollection())).thenReturn(List.of(
                report("main-report", "生产主表"),
                report("loss-report", "损耗单"),
                report("inspection-report", "过程检验单"),
                report("parameter-report", "参数记录表")
        ));

        PageResult<MesProProcessRespVO> result = processService.getProcessPageWithCapacity(reqVO);

        MesProProcessRespVO row = result.getList().get(0);
        assertEquals("生产主表", row.getBatchRecordFormNames());
        assertEquals("main-report", row.getBatchRecordForms().get(0).getReportId());
        assertEquals("损耗单", row.getLossReportFormNames());
        assertEquals("loss-report", row.getLossReportForms().get(0).getReportId());
        assertEquals("过程检验单", row.getProcessInspectionFormNames());
        assertEquals("inspection-report", row.getProcessInspectionForms().get(0).getReportId());
        assertEquals("参数记录表", row.getParameterRecordFormNames());
        assertEquals("parameter-report", row.getParameterRecordForms().get(0).getReportId());
    }

    private MesProProcessSaveReqVO baseReq(String productName, String code, String name) {
        MesProProcessSaveReqVO reqVO = new MesProProcessSaveReqVO();
        reqVO.setProductName(productName);
        reqVO.setCode(code);
        reqVO.setName(name);
        reqVO.setAttention("按最新工艺要求执行");
        reqVO.setStatus(CommonStatusEnum.ENABLE.getStatus());
        reqVO.setManualShiftCapacity(new BigDecimal("740"));
        reqVO.setRemark("同名工序测试");
        return reqVO;
    }

    private RoleRespDTO role(Long id, String name) {
        RoleRespDTO role = new RoleRespDTO();
        role.setId(id);
        role.setName(name);
        role.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return role;
    }

    private DeptRespDTO dept(Long id, String name) {
        DeptRespDTO dept = new DeptRespDTO();
        dept.setId(id);
        dept.setName(name);
        dept.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return dept;
    }

    private AdminUserRespDTO user(Long id, String nickname) {
        AdminUserRespDTO user = new AdminUserRespDTO();
        user.setId(id);
        user.setNickname(nickname);
        user.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return user;
    }

    private MesProBatchRecordReportDO report(String reportId, String reportName) {
        MesProBatchRecordReportDO report = new MesProBatchRecordReportDO();
        report.setReportId(reportId);
        report.setReportName(reportName);
        return report;
    }
}
