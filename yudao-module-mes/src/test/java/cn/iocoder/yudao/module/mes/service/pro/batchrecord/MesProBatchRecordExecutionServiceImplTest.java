package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCellValueVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCreateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSaveDraftReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSubmitReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordTemplateDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordTemplateMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMapper;
import cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordJimuReportGateway;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_TEMPLATE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_WORK_ORDER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_BATCH_CODE_REQUIRED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_SNAPSHOT_SOURCE_UNAVAILABLE;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_STATUS_INVALID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Import(MesProBatchRecordExecutionServiceImpl.class)
class MesProBatchRecordExecutionServiceImplTest extends BaseDbUnitTest {

    @Resource
    private MesProBatchRecordExecutionService executionService;
    @Resource
    private MesProBatchRecordExecutionMapper executionMapper;
    @Resource
    private MesProBatchRecordTemplateMapper templateMapper;
    @Resource
    private MesProBatchRecordReportMapper reportMapper;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesProRouteMapper routeMapper;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesMdWorkstationMapper workstationMapper;

    @MockitoBean
    private MesProBatchRecordExecutionSignatureService executionSignatureService;
    @MockitoBean
    private MesProBatchRecordJimuReportGateway jimuReportGateway;

    @Test
    void createExecution_snapshotsTemplateAndStartsDraft() {
        MesProBatchRecordTemplateDO template = insertTemplate();
        MesProWorkOrderDO workOrder = insertWorkOrder();

        MesProBatchRecordExecutionCreateReqVO reqVO = new MesProBatchRecordExecutionCreateReqVO();
        reqVO.setTemplateId(template.getId());
        reqVO.setWorkOrderId(workOrder.getId());
        reqVO.setBatchCode("BATCH-20260513-01");

        MesProBatchRecordExecutionCreateRespVO response = executionService.createBatchRecordExecution(reqVO);

        assertNotNull(response.getId());
        assertNotNull(response.getExecutionCode());
        assertEquals(0, response.getStatus());

        MesProBatchRecordExecutionDO execution = executionMapper.selectById(response.getId());
        assertEquals(template.getId(), execution.getTemplateId());
        assertEquals(template.getTemplateCode(), execution.getTemplateCode());
        assertEquals(template.getTemplateName(), execution.getTemplateName());
        assertEquals(template.getSheetLayoutJson(), execution.getSheetLayoutJson());
        assertEquals(template.getMetaJson(), execution.getMetaJson());
        assertNotNull(execution.getExecutionSnapshotJson());
        assertEquals(workOrder.getId(), execution.getWorkOrderId());
        assertEquals(workOrder.getCode(), execution.getWorkOrderCode());
        assertEquals("BATCH-20260513-01", execution.getBatchCode());
        assertEquals(0, execution.getStatus());
    }

    @Test
    void createExecution_validatesTemplateWorkOrderAndExplicitBatchCode() {
        MesProWorkOrderDO workOrder = insertWorkOrder();

        MesProBatchRecordExecutionCreateReqVO missingTemplate = new MesProBatchRecordExecutionCreateReqVO();
        missingTemplate.setTemplateId(randomLongId());
        missingTemplate.setWorkOrderId(workOrder.getId());
        missingTemplate.setBatchCode("BATCH-20260513-01");
        assertServiceException(() -> executionService.createBatchRecordExecution(missingTemplate),
                PRO_BATCH_RECORD_TEMPLATE_NOT_EXISTS);

        MesProBatchRecordTemplateDO template = insertTemplate();
        MesProBatchRecordExecutionCreateReqVO missingWorkOrder = new MesProBatchRecordExecutionCreateReqVO();
        missingWorkOrder.setTemplateId(template.getId());
        missingWorkOrder.setWorkOrderId(randomLongId());
        missingWorkOrder.setBatchCode("BATCH-20260513-01");
        assertServiceException(() -> executionService.createBatchRecordExecution(missingWorkOrder),
                PRO_WORK_ORDER_NOT_EXISTS);

        MesProBatchRecordExecutionCreateReqVO blankBatchCode = new MesProBatchRecordExecutionCreateReqVO();
        blankBatchCode.setTemplateId(template.getId());
        blankBatchCode.setWorkOrderId(workOrder.getId());
        blankBatchCode.setBatchCode(" ");
        assertServiceException(() -> executionService.createBatchRecordExecution(blankBatchCode),
                PRO_BATCH_RECORD_EXECUTION_BATCH_CODE_REQUIRED);
    }

    @Test
    void pageGetSaveDraftAndSubmit_followDraftOnlyRules() {
        MesProBatchRecordTemplateDO template = insertTemplate();
        MesProWorkOrderDO workOrder = insertWorkOrder();

        MesProBatchRecordExecutionCreateReqVO createReqVO = new MesProBatchRecordExecutionCreateReqVO();
        createReqVO.setTemplateId(template.getId());
        createReqVO.setWorkOrderId(workOrder.getId());
        createReqVO.setBatchCode("BATCH-20260513-02");
        Long executionId = executionService.createBatchRecordExecution(createReqVO).getId();

        MesProBatchRecordExecutionSaveDraftReqVO saveDraftReqVO = new MesProBatchRecordExecutionSaveDraftReqVO();
        saveDraftReqVO.setId(executionId);
        saveDraftReqVO.setCellValues(List.of(
                new MesProBatchRecordExecutionCellValueVO().setRowIndex(2).setColumnIndex(1).setValue("BATCH-20260513-02"),
                new MesProBatchRecordExecutionCellValueVO().setRowIndex(2).setColumnIndex(3).setValue("120")));
        saveDraftReqVO.setRemark("draft note");
        executionService.saveBatchRecordExecutionDraft(saveDraftReqVO);

        MesProBatchRecordExecutionRespVO detail = executionService.getBatchRecordExecution(executionId);
        assertEquals(2, detail.getCellValues().size());
        assertEquals("draft note", detail.getRemark());
        assertEquals("120", detail.getCellValues().get(1).getValue());

        MesProBatchRecordExecutionPageReqVO pageReqVO = new MesProBatchRecordExecutionPageReqVO();
        pageReqVO.setPageNo(1);
        pageReqVO.setPageSize(10);
        pageReqVO.setTemplateId(template.getId());
        PageResult<MesProBatchRecordExecutionRespVO> page = executionService.getBatchRecordExecutionPage(pageReqVO);
        assertEquals(1, page.getTotal());
        assertEquals(workOrder.getCode(), page.getList().get(0).getWorkOrderCode());

        MesProBatchRecordExecutionSubmitReqVO submitReqVO = new MesProBatchRecordExecutionSubmitReqVO()
                .setId(executionId)
                .setPassword("secret")
                .setComment("submit note");
        executionService.submitBatchRecordExecution(submitReqVO);
        verify(executionSignatureService).recordSubmitSignature(executionId, "secret", "submit note");

        MesProBatchRecordExecutionRespVO submitted = executionService.getBatchRecordExecution(executionId);
        assertEquals(1, submitted.getStatus());

        assertServiceException(() -> executionService.saveBatchRecordExecutionDraft(saveDraftReqVO),
                PRO_BATCH_RECORD_EXECUTION_STATUS_INVALID);
        assertServiceException(() -> executionService.submitBatchRecordExecution(submitReqVO),
                PRO_BATCH_RECORD_EXECUTION_STATUS_INVALID);
        assertServiceException(() -> executionService.getBatchRecordExecution(randomLongId()),
                PRO_BATCH_RECORD_EXECUTION_NOT_EXISTS);
    }

    @Test
    void executionAggregate_contractRequiresRouteProcessAndDefaultReportContext() {
        requireGetter(MesProBatchRecordExecutionDO.class, "getRouteProcessId");
        requireGetter(MesProBatchRecordExecutionDO.class, "getTaskId");
        requireGetter(MesProBatchRecordExecutionDO.class, "getWorkstationId");
        requireGetter(MesProBatchRecordExecutionDO.class, "getBatchRecordReportId");
        requireGetter(MesProBatchRecordExecutionDO.class, "getExecutionSnapshotJson");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getRouteProcessId");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getTaskId");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getWorkstationId");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getBatchRecordReportId");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getExecutionSnapshotJson");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getProcessCode");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getProcessName");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getWorkstationCode");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getWorkstationName");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getBatchRecordReportCode");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getBatchRecordReportName");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getActiveContextKey");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getBindingResolved");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getCanOpen");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getRouteCode");
        requireGetter(MesProBatchRecordExecutionRespVO.class, "getRouteName");
    }

    @Test
    void serviceContract_requiresContextOpenAndSignatureAwareSubmit() {
        Class<?> openReqClass = requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextReqVO");
        requireGetter(openReqClass, "getWorkOrderId");
        requireGetter(openReqClass, "getRouteProcessId");
        requireGetter(openReqClass, "getTaskId");
        requireGetter(openReqClass, "getWorkstationId");
        requireGetter(openReqClass, "getBatchCode");
        requireMethod(MesProBatchRecordExecutionService.class, "openOrCreateByContext", openReqClass);

        requireGetter(MesProBatchRecordExecutionSubmitReqVO.class, "getPassword");
        requireGetter(MesProBatchRecordExecutionSubmitReqVO.class, "getComment");
        requireMethod(MesProBatchRecordExecutionService.class, "submitBatchRecordExecution",
                MesProBatchRecordExecutionSubmitReqVO.class);
    }

    @Test
    void entryContextContract_requiresResolvedDefaultBatchRecordBinding() {
        Class<?> reqClass = requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextReqVO");
        Class<?> respClass = requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextRespVO");

        requireGetter(reqClass, "getWorkOrderId");
        requireGetter(reqClass, "getRouteProcessId");
        requireGetter(respClass, "getRouteProcessId");
        requireGetter(respClass, "getTaskId");
        requireGetter(respClass, "getWorkstationId");
        requireGetter(respClass, "getBatchRecordReportId");
        requireGetter(respClass, "getBatchCode");
        requireGetter(respClass, "getCanOpen");
        requireGetter(respClass, "getBindingResolved");
        requireGetter(respClass, "getActiveExecutionId");
        requireGetter(respClass, "getActiveExecutionStatus");
        requireGetter(respClass, "getActiveContextKey");
        requireGetter(respClass, "getProcessCode");
        requireGetter(respClass, "getProcessName");
        requireGetter(respClass, "getWorkstationCode");
        requireGetter(respClass, "getWorkstationName");
        requireGetter(respClass, "getBatchRecordReportCode");
        requireGetter(respClass, "getBatchRecordReportName");
        requireGetter(respClass, "getRouteCode");
        requireGetter(respClass, "getRouteName");
        requireMethod(MesProBatchRecordExecutionService.class, "getEntryContext", reqClass);
    }

    @Test
    void openOrCreateByContext_missingDefaultBatchRecordBinding_mustFailFast() throws Exception {
        MesProWorkOrderDO workOrder = insertWorkOrder();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .routeId(1001L)
                .processId(2002L)
                .sort(1)
                .batchRecordReportId(" ")
                .remark("missing default batch record binding")
                .build();
        routeProcessMapper.insert(routeProcess);

        Class<?> reqClass = requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextReqVO");
        Method openMethod = requireMethod(MesProBatchRecordExecutionService.class, "openOrCreateByContext", reqClass);
        Object reqVO = reqClass.getDeclaredConstructor().newInstance();
        setValue(reqVO, "setWorkOrderId", Long.class, workOrder.getId());
        setValue(reqVO, "setRouteProcessId", Long.class, routeProcess.getId());
        setValue(reqVO, "setBatchCode", String.class, "BATCH-20260523-RED");

        InvocationTargetException thrown = assertThrows(InvocationTargetException.class,
                () -> openMethod.invoke(executionService, reqVO));
        assertNotNull(thrown.getCause(), "openOrCreateByContext 缺少默认批记录绑定时必须抛出明确业务异常");
    }

    @Test
    void openOrCreateByContext_missingReportRuntimeSnapshot_mustFailFast() throws Exception {
        MesProWorkOrderDO workOrder = insertWorkOrder();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .routeId(1001L)
                .processId(2002L)
                .sort(1)
                .batchRecordReportId("report-2002")
                .remark("default binding")
                .build();
        routeProcessMapper.insert(routeProcess);
        reportMapper.insert(report("report-2002"));
        when(jimuReportGateway.getReportJson("report-2002")).thenReturn(" ");

        Class<?> reqClass = requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextReqVO");
        Method openMethod = requireMethod(MesProBatchRecordExecutionService.class, "openOrCreateByContext", reqClass);
        Object reqVO = reqClass.getDeclaredConstructor().newInstance();
        setValue(reqVO, "setWorkOrderId", Long.class, workOrder.getId());
        setValue(reqVO, "setRouteProcessId", Long.class, routeProcess.getId());
        setValue(reqVO, "setBatchCode", String.class, "BATCH-CTX-FAIL");

        InvocationTargetException thrown = assertThrows(InvocationTargetException.class,
                () -> openMethod.invoke(executionService, reqVO));
        assertServiceException(() -> {
            throw (RuntimeException) thrown.getCause();
        }, PRO_BATCH_RECORD_EXECUTION_SNAPSHOT_SOURCE_UNAVAILABLE);
    }

    @Test
    void openOrCreateByContext_shouldNormalizeExecutionSnapshotJsonStructure() throws Exception {
        MesProWorkOrderDO workOrder = insertWorkOrder();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .routeId(1001L)
                .processId(2002L)
                .sort(1)
                .batchRecordReportId("report-snapshot")
                .remark("default binding")
                .build();
        routeProcessMapper.insert(routeProcess);
        MesProBatchRecordReportDO report = report("report-snapshot");
        report.setReportCode("EBR-SNAPSHOT");
        report.setReportName("标准化快照报表");
        reportMapper.insert(report);
        when(jimuReportGateway.getReportJson("report-snapshot")).thenReturn(sampleEditableReportJson());

        Class<?> openReqClass = requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextReqVO");
        Method openMethod = requireMethod(MesProBatchRecordExecutionService.class, "openOrCreateByContext", openReqClass);
        Object openReqVO = openReqClass.getDeclaredConstructor().newInstance();
        setValue(openReqVO, "setWorkOrderId", Long.class, workOrder.getId());
        setValue(openReqVO, "setRouteProcessId", Long.class, routeProcess.getId());
        setValue(openReqVO, "setBatchCode", String.class, "BATCH-SNAPSHOT-01");

        Object openResp = openMethod.invoke(executionService, openReqVO);
        Long executionId = (Long) invokeGetter(openResp, "getId");
        MesProBatchRecordExecutionDO execution = executionMapper.selectById(executionId);
        JSONObject snapshot = JSON.parseObject(execution.getExecutionSnapshotJson());

        assertEquals("EDHR_EXECUTION_V1", snapshot.getString("snapshotVersion"));
        assertEquals("JMREPORT", snapshot.getJSONObject("source").getString("type"));
        assertEquals("report-snapshot", snapshot.getJSONObject("source").getString("reportId"));
        assertNotNull(snapshot.getJSONObject("layout"));
        assertNotNull(snapshot.getJSONObject("meta"));
        JSONArray fields = snapshot.getJSONArray("fields");
        assertEquals(2, fields.size());
        assertEquals("ebr_snapshot_r0_c1", fields.getJSONObject(0).getString("fieldKey"));
        assertEquals("操作员", fields.getJSONObject(0).getString("label"));
        assertEquals(0, fields.getJSONObject(0).getIntValue("rowIndex"));
        assertEquals(1, fields.getJSONObject(0).getIntValue("columnIndex"));
        assertEquals("input-text", fields.getJSONObject(0).getString("component"));
        assertEquals(true, fields.getJSONObject(0).getBooleanValue("required"));
        assertEquals("备注", fields.getJSONObject(1).getString("label"));
        assertEquals("input-textarea", fields.getJSONObject(1).getString("component"));
    }

    @Test
    void openOrCreateByContext_shouldIgnoreNonNumericLenKeysInReportRowsAndCells() throws Exception {
        MesProWorkOrderDO workOrder = insertWorkOrder();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .routeId(1002L)
                .processId(2003L)
                .sort(1)
                .batchRecordReportId("report-with-len")
                .remark("default binding")
                .build();
        routeProcessMapper.insert(routeProcess);
        MesProBatchRecordReportDO report = report("report-with-len");
        report.setReportCode("EBR-LEN");
        report.setReportName("包含 len 键的报表");
        reportMapper.insert(report);
        when(jimuReportGateway.getReportJson("report-with-len")).thenReturn(sampleEditableReportJsonWithLenKeys());

        Class<?> openReqClass = requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextReqVO");
        Method openMethod = requireMethod(MesProBatchRecordExecutionService.class, "openOrCreateByContext", openReqClass);
        Object openReqVO = openReqClass.getDeclaredConstructor().newInstance();
        setValue(openReqVO, "setWorkOrderId", Long.class, workOrder.getId());
        setValue(openReqVO, "setRouteProcessId", Long.class, routeProcess.getId());
        setValue(openReqVO, "setBatchCode", String.class, "BATCH-LEN-01");

        Object openResp = openMethod.invoke(executionService, openReqVO);
        Long executionId = (Long) invokeGetter(openResp, "getId");
        MesProBatchRecordExecutionDO execution = executionMapper.selectById(executionId);
        JSONObject snapshot = JSON.parseObject(execution.getExecutionSnapshotJson());
        JSONArray fields = snapshot.getJSONArray("fields");

        assertEquals(2, fields.size());
        assertEquals("ebr_len_r0_c1", fields.getJSONObject(0).getString("fieldKey"));
        assertEquals("操作员", fields.getJSONObject(0).getString("label"));
        assertEquals("ebr_len_r1_c1", fields.getJSONObject(1).getString("fieldKey"));
        assertEquals("备注", fields.getJSONObject(1).getString("label"));
    }

    @Test
    void entryContextAndOpenOrCreateByContext_reuseActiveExecutionByUniqueContext() throws Exception {
        MesProWorkOrderDO workOrder = insertWorkOrder();
        MesProRouteDO route = MesProRouteDO.builder().code("ROUTE-CTX").name("执行路线").status(0).remark("").build();
        routeMapper.insert(route);
        MesProProcessDO process = MesProProcessDO.builder().code("PROC-CTX").name("焊接").status(0).remark("").build();
        processMapper.insert(process);
        MesMdWorkstationDO workstation = MesMdWorkstationDO.builder()
                .code("WS-CTX").name("焊接工位").processId(process.getId()).status(0).remark("").build();
        workstationMapper.insert(workstation);
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .routeId(route.getId())
                .processId(process.getId())
                .sort(1)
                .batchRecordReportId("report-2002")
                .remark("default binding")
                .build();
        routeProcessMapper.insert(routeProcess);
        reportMapper.insert(report("report-2002"));

        Class<?> entryReqClass = requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionEntryContextReqVO");
        Method entryMethod = requireMethod(MesProBatchRecordExecutionService.class, "getEntryContext", entryReqClass);
        Object entryReqVO = entryReqClass.getDeclaredConstructor().newInstance();
        setValue(entryReqVO, "setWorkOrderId", Long.class, workOrder.getId());
        setValue(entryReqVO, "setRouteProcessId", Long.class, routeProcess.getId());
        setValue(entryReqVO, "setTaskId", Long.class, 3003L);
        setValue(entryReqVO, "setWorkstationId", Long.class, workstation.getId());
        setValue(entryReqVO, "setBatchCode", String.class, "BATCH-CTX-01");

        Object entryResp = entryMethod.invoke(executionService, entryReqVO);
        assertEquals(routeProcess.getId(), invokeGetter(entryResp, "getRouteProcessId"));
        assertEquals(3003L, invokeGetter(entryResp, "getTaskId"));
        assertEquals(workstation.getId(), invokeGetter(entryResp, "getWorkstationId"));
        assertEquals("report-2002", invokeGetter(entryResp, "getBatchRecordReportId"));
        assertEquals("PROC-CTX", invokeGetter(entryResp, "getProcessCode"));
        assertEquals("焊接", invokeGetter(entryResp, "getProcessName"));
        assertEquals("WS-CTX", invokeGetter(entryResp, "getWorkstationCode"));
        assertEquals("焊接工位", invokeGetter(entryResp, "getWorkstationName"));
        assertEquals("EBR-001", invokeGetter(entryResp, "getBatchRecordReportCode"));
        assertEquals("电子批记录", invokeGetter(entryResp, "getBatchRecordReportName"));
        assertEquals("ROUTE-CTX", invokeGetter(entryResp, "getRouteCode"));
        assertEquals("执行路线", invokeGetter(entryResp, "getRouteName"));
        assertEquals("BATCH-CTX-01", invokeGetter(entryResp, "getBatchCode"));
        assertEquals(Boolean.TRUE, invokeGetter(entryResp, "getCanOpen"));
        assertEquals(Boolean.TRUE, invokeGetter(entryResp, "getBindingResolved"));
        assertEquals(existingContextKey(workOrder.getId(), 3003L, routeProcess.getId(), workstation.getId(), "BATCH-CTX-01"),
                invokeGetter(entryResp, "getActiveContextKey"));

        MesProBatchRecordExecutionDO existing = MesProBatchRecordExecutionDO.builder()
                .executionCode("BRE-CONTEXT-001")
                .workOrderId(workOrder.getId())
                .workOrderCode(workOrder.getCode())
                .routeProcessId(routeProcess.getId())
                .taskId(3003L)
                .workstationId(workstation.getId())
                .batchRecordReportId("report-2002")
                .batchCode("BATCH-CTX-01")
                .status(0)
                .sheetLayoutJson("{}")
                .metaJson("{}")
                .executionSnapshotJson("{\"from\":\"existing\"}")
                .cellValuesJson("[]")
                .remark(null)
                .build();
        executionMapper.insert(existing);

        Class<?> openReqClass = requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextReqVO");
        Method openMethod = requireMethod(MesProBatchRecordExecutionService.class, "openOrCreateByContext", openReqClass);
        Object openReqVO = openReqClass.getDeclaredConstructor().newInstance();
        setValue(openReqVO, "setWorkOrderId", Long.class, workOrder.getId());
        setValue(openReqVO, "setRouteProcessId", Long.class, routeProcess.getId());
        setValue(openReqVO, "setTaskId", Long.class, 3003L);
        setValue(openReqVO, "setWorkstationId", Long.class, workstation.getId());
        setValue(openReqVO, "setBatchCode", String.class, "BATCH-CTX-01");

        Object openResp = openMethod.invoke(executionService, openReqVO);
        assertEquals(existing.getId(), invokeGetter(openResp, "getId"));
        assertEquals(existing.getExecutionCode(), invokeGetter(openResp, "getExecutionCode"));
        assertEquals(Boolean.FALSE, invokeGetter(openResp, "getCreated"));
        assertEquals(existingContextKey(workOrder.getId(), 3003L, routeProcess.getId(), workstation.getId(), "BATCH-CTX-01"),
                invokeGetter(openResp, "getActiveContextKey"));
        assertEquals(1L, executionMapper.selectCount());
    }

    @Test
    void openOrCreateByContext_reusesSubmittedExecutionForActiveStatus() throws Exception {
        assertReuseForActiveStatus(1);
    }

    @Test
    void openOrCreateByContext_reusesRejectedExecutionForActiveStatus() throws Exception {
        assertReuseForActiveStatus(2);
    }

    @Test
    void getExecutionAndPage_shouldExposeProcessWorkstationReportAndContextFields() throws Exception {
        MesProWorkOrderDO workOrder = insertWorkOrder();
        MesProRouteDO route = MesProRouteDO.builder().code("ROUTE-01").name("焊接路线").status(0).remark("").build();
        routeMapper.insert(route);
        MesProProcessDO process = MesProProcessDO.builder().code("PROC-01").name("焊接").status(0).remark("").build();
        processMapper.insert(process);
        MesMdWorkstationDO workstation = MesMdWorkstationDO.builder()
                .code("WS-01").name("焊接工位").processId(process.getId()).status(0).remark("").build();
        workstationMapper.insert(workstation);
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .routeId(route.getId()).processId(process.getId()).sort(1).batchRecordReportId("report-detail").build();
        routeProcessMapper.insert(routeProcess);
        MesProBatchRecordReportDO detailReport = report("report-detail");
        detailReport.setReportCode("EBR-DET");
        detailReport.setReportName("执行报表");
        reportMapper.insert(detailReport);

        MesProBatchRecordExecutionDO execution = MesProBatchRecordExecutionDO.builder()
                .executionCode("BRE-DETAIL-01")
                .workOrderId(workOrder.getId())
                .workOrderCode(workOrder.getCode())
                .routeProcessId(routeProcess.getId())
                .taskId(3003L)
                .workstationId(workstation.getId())
                .batchRecordReportId("report-detail")
                .batchCode("BATCH-DETAIL-01")
                .status(0)
                .sheetLayoutJson("{}")
                .metaJson("{}")
                .executionSnapshotJson("{\"from\":\"detail\"}")
                .cellValuesJson("[]")
                .remark(null)
                .build();
        executionMapper.insert(execution);

        MesProBatchRecordExecutionRespVO detail = executionService.getBatchRecordExecution(execution.getId());
        assertEquals("PROC-01", detail.getProcessCode());
        assertEquals("焊接", detail.getProcessName());
        assertEquals("ROUTE-01", detail.getRouteCode());
        assertEquals("焊接路线", detail.getRouteName());
        assertEquals("WS-01", detail.getWorkstationCode());
        assertEquals("焊接工位", detail.getWorkstationName());
        assertEquals("EBR-DET", detail.getBatchRecordReportCode());
        assertEquals("执行报表", detail.getBatchRecordReportName());
        assertEquals(Boolean.TRUE, detail.getBindingResolved());
        assertEquals(Boolean.TRUE, detail.getCanOpen());
        assertEquals(existingContextKey(workOrder.getId(), 3003L, routeProcess.getId(), workstation.getId(), "BATCH-DETAIL-01"),
                detail.getActiveContextKey());

        MesProBatchRecordExecutionPageReqVO pageReqVO = new MesProBatchRecordExecutionPageReqVO();
        pageReqVO.setPageNo(1);
        pageReqVO.setPageSize(10);
        pageReqVO.setActiveContextKey(existingContextKey(workOrder.getId(), 3003L, routeProcess.getId(),
                workstation.getId(), "BATCH-DETAIL-01"));
        PageResult<MesProBatchRecordExecutionRespVO> page = executionService.getBatchRecordExecutionPage(pageReqVO);
        assertEquals(1L, page.getTotal());
        assertEquals(execution.getId(), page.getList().get(0).getId());
        assertEquals("PROC-01", page.getList().get(0).getProcessCode());
        assertEquals("ROUTE-01", page.getList().get(0).getRouteCode());
        assertEquals(Boolean.TRUE, page.getList().get(0).getBindingResolved());
        assertEquals(Boolean.TRUE, page.getList().get(0).getCanOpen());
    }

    private MesProBatchRecordTemplateDO insertTemplate() {
        return insertTemplate(null);
    }

    private MesProBatchRecordTemplateDO insertTemplate(Long processId) {
        MesProBatchRecordTemplateDO template = MesProBatchRecordTemplateDO.builder()
                .templateCode("BR-TPL-001")
                .templateName("Pressure Pump Template")
                .importId(1L)
                .sort(1)
                .status(0)
                .processId(processId)
                .productName("Pressure Pump")
                .sourceTableIndex(1)
                .tableTitle("Product Information")
                .sheetLayoutJson("{\"rows\":[{\"rowIndex\":0,\"cells\":[{\"columnIndex\":0,\"text\":\"Header\",\"rowSpan\":1,\"colSpan\":2}]}]}")
                .metaJson("{\"source\":\"fixture\"}")
                .remark("")
                .build();
        templateMapper.insert(template);
        return template;
    }

    private MesProWorkOrderDO insertWorkOrder() {
        MesProWorkOrderDO workOrder = MesProWorkOrderDO.builder()
                .code("MO-20260513-001")
                .name("Pressure Pump WO")
                .batchCode("WO-BATCH-01")
                .status(0)
                .remark("")
                .build();
        workOrderMapper.insert(workOrder);
        return workOrder;
    }

    private MesProBatchRecordReportDO report(String reportId) {
        MesProBatchRecordReportDO report = new MesProBatchRecordReportDO();
        report.setSampleKey("sample-key");
        report.setRouteKey("route-key");
        report.setSourceFileName("fixture.docx");
        report.setSourceFileSha256("sha256");
        report.setSourceTableIndex(1);
        report.setTableTitle("Product Information");
        report.setReportId(reportId);
        report.setReportCode("EBR-001");
        report.setReportName("电子批记录");
        report.setReportCategoryId("cat-1");
        report.setLastImportTime(LocalDateTime.now());
        return report;
    }

    private void assertReuseForActiveStatus(int status) throws Exception {
        MesProWorkOrderDO workOrder = insertWorkOrder();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .routeId(1001L)
                .processId(2002L)
                .sort(1)
                .batchRecordReportId("report-active-" + status)
                .remark("default binding")
                .build();
        routeProcessMapper.insert(routeProcess);
        reportMapper.insert(report("report-active-" + status));

        MesProBatchRecordExecutionDO existing = MesProBatchRecordExecutionDO.builder()
                .executionCode("BRE-ACTIVE-" + status)
                .workOrderId(workOrder.getId())
                .workOrderCode(workOrder.getCode())
                .routeProcessId(routeProcess.getId())
                .taskId(3003L)
                .workstationId(4004L)
                .batchRecordReportId("report-active-" + status)
                .batchCode("BATCH-ACTIVE-" + status)
                .status(status)
                .sheetLayoutJson("{}")
                .metaJson("{}")
                .executionSnapshotJson("{\"from\":\"existing\"}")
                .cellValuesJson("[]")
                .remark(null)
                .build();
        executionMapper.insert(existing);

        Class<?> openReqClass = requireClass(
                "cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionOpenOrCreateByContextReqVO");
        Method openMethod = requireMethod(MesProBatchRecordExecutionService.class, "openOrCreateByContext", openReqClass);
        Object openReqVO = openReqClass.getDeclaredConstructor().newInstance();
        setValue(openReqVO, "setWorkOrderId", Long.class, workOrder.getId());
        setValue(openReqVO, "setRouteProcessId", Long.class, routeProcess.getId());
        setValue(openReqVO, "setTaskId", Long.class, 3003L);
        setValue(openReqVO, "setWorkstationId", Long.class, 4004L);
        setValue(openReqVO, "setBatchCode", String.class, "BATCH-ACTIVE-" + status);

        Object openResp = openMethod.invoke(executionService, openReqVO);
        assertEquals(existing.getId(), invokeGetter(openResp, "getId"));
        assertEquals(existing.getExecutionCode(), invokeGetter(openResp, "getExecutionCode"));
        assertEquals((long) status, ((Integer) invokeGetter(openResp, "getStatus")).longValue());
        assertEquals(Boolean.FALSE, invokeGetter(openResp, "getCreated"));
        assertEquals(1L, executionMapper.selectCount());
    }

    private String existingContextKey(Long workOrderId, Long taskId, Long routeProcessId, Long workstationId, String batchCode) {
        return "0:" + workOrderId + ":" + taskId + ":" + routeProcessId + ":" + workstationId + ":" + batchCode;
    }

    private String sampleEditableReportJson() {
        return """
                {
                  "name":"snapshot-demo",
                  "rows":{
                    "0":{
                      "cells":{
                        "0":{"text":"操作员"},
                        "1":{"text":"","fillForm":{"field":"ebr_snapshot_r0_c1","component":"Input","componentFlag":"input-text","required":true,"label":"","labelText":""}},
                        "2":{"text":"备注"},
                        "3":{"text":"","fillForm":{"field":"ebr_snapshot_r0_c3","component":"Input","componentFlag":"input-textarea","required":false,"label":"","labelText":""}}
                      },
                      "height":24
                    }
                  },
                  "cols":{
                    "0":{"width":100},
                    "1":{"width":120},
                    "2":{"width":100},
                    "3":{"width":180},
                    "len":4
                  },
                  "merges":[],
                  "fillFormInfo":{"layout":{"direction":"horizontal","width":180,"height":32}},
                  "printConfig":{"paper":"A4"},
                  "dataRectWidth":500
                }
                """;
    }

    private String sampleEditableReportJsonWithLenKeys() {
        return """
                {
                  "name":"snapshot-len-demo",
                  "rows":{
                    "0":{
                      "cells":{
                        "0":{"text":"操作员"},
                        "1":{"text":"","fillForm":{"field":"ebr_len_r0_c1","component":"Input","componentFlag":"input-text","required":true,"label":"","labelText":""}},
                        "len":2
                      },
                      "height":24
                    },
                    "1":{
                      "cells":{
                        "0":{"text":"备注"},
                        "1":{"text":"","fillForm":{"field":"ebr_len_r1_c1","component":"Input","componentFlag":"input-textarea","required":false,"label":"","labelText":""}},
                        "len":2
                      },
                      "height":24
                    },
                    "len":2
                  },
                  "cols":{
                    "0":{"width":100},
                    "1":{"width":180},
                    "len":2
                  },
                  "merges":[],
                  "fillFormInfo":{"layout":{"direction":"horizontal","width":180,"height":32}},
                  "printConfig":{"paper":"A4"},
                  "dataRectWidth":500
                }
                """;
    }

    private Class<?> requireClass(String className) {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException ex) {
            return fail("Expected eDHR execution contract class to exist: " + className, ex);
        }
    }

    private Method requireMethod(Class<?> type, String methodName, Class<?>... parameterTypes) {
        try {
            return type.getMethod(methodName, parameterTypes);
        } catch (NoSuchMethodException ex) {
            return fail("Expected method to exist: " + type.getName() + "#" + methodName, ex);
        }
    }

    private Method requireGetter(Class<?> type, String methodName) {
        try {
            return type.getMethod(methodName);
        } catch (NoSuchMethodException ex) {
            return fail("Expected getter to exist: " + type.getName() + "#" + methodName, ex);
        }
    }

    private void setValue(Object target, String methodName, Class<?> parameterType, Object value) {
        try {
            Method method = target.getClass().getMethod(methodName, parameterType);
            method.invoke(target, value);
        } catch (ReflectiveOperationException ex) {
            fail("Expected setter to exist: " + target.getClass().getName() + "#" + methodName, ex);
        }
    }

    private Object invokeGetter(Object target, String methodName) {
        try {
            return target.getClass().getMethod(methodName).invoke(target);
        } catch (ReflectiveOperationException ex) {
            return fail("Expected getter to exist: " + target.getClass().getName() + "#" + methodName, ex);
        }
    }
}
