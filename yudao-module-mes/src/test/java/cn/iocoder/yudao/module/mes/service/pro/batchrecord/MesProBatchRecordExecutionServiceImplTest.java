package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCellValueVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCreateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSaveDraftReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordTemplateDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordTemplateMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_TEMPLATE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_WORK_ORDER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_BATCH_CODE_REQUIRED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_STATUS_INVALID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Import(MesProBatchRecordExecutionServiceImpl.class)
class MesProBatchRecordExecutionServiceImplTest extends BaseDbUnitTest {

    @Resource
    private MesProBatchRecordExecutionService executionService;
    @Resource
    private MesProBatchRecordExecutionMapper executionMapper;
    @Resource
    private MesProBatchRecordTemplateMapper templateMapper;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;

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

        executionService.submitBatchRecordExecution(executionId);

        MesProBatchRecordExecutionRespVO submitted = executionService.getBatchRecordExecution(executionId);
        assertEquals(1, submitted.getStatus());

        assertServiceException(() -> executionService.saveBatchRecordExecutionDraft(saveDraftReqVO),
                PRO_BATCH_RECORD_EXECUTION_STATUS_INVALID);
        assertServiceException(() -> executionService.submitBatchRecordExecution(executionId),
                PRO_BATCH_RECORD_EXECUTION_STATUS_INVALID);
        assertServiceException(() -> executionService.getBatchRecordExecution(randomLongId()),
                PRO_BATCH_RECORD_EXECUTION_NOT_EXISTS);
    }

    private MesProBatchRecordTemplateDO insertTemplate() {
        MesProBatchRecordTemplateDO template = MesProBatchRecordTemplateDO.builder()
                .templateCode("BR-TPL-001")
                .templateName("Pressure Pump Template")
                .importId(1L)
                .sort(1)
                .status(0)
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
}
