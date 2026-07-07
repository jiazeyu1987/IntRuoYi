package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrReleasePrecheckReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrReleaseRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionSignatureDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionTaskDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionSignatureMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrBatchExecutionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrBatchExecutionTaskMapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Import(MesProEdhrReleaseServiceImpl.class)
class MesProEdhrReleaseServiceImplTest extends BaseDbUnitTest {

    @Resource
    private MesProEdhrReleaseService releaseService;
    @Resource
    private MesProEdhrBatchExecutionMapper batchExecutionMapper;
    @Resource
    private MesProEdhrBatchExecutionTaskMapper batchTaskMapper;
    @Resource
    private MesProBatchRecordExecutionMapper executionMapper;
    @Resource
    private MesProBatchRecordExecutionSignatureMapper signatureMapper;

    @Test
    void precheckFailsWhenOrdinaryProcessMissingSubmitSignature() {
        MesProEdhrBatchExecutionDO batch = insertClosedBatch("BATCH-REL-NO-SUBMIT-SIGNATURE");
        MesProEdhrBatchExecutionTaskDO task = insertApprovedOrdinaryTask(batch.getId(), 7101L);
        insertCompletedExecution(task.getExecutionId(), false);

        MesProEdhrReleaseRespVO result = releaseService.precheck(new MesProEdhrReleasePrecheckReqVO()
                .setBatchExecutionId(batch.getId()));

        assertEquals(MesProEdhrReleaseServiceImpl.CHECK_RESULT_FAIL, result.getDhrStatus());
    }

    @Test
    void precheckDhrCompletenessPassesWithoutOrdinaryReviewApproveTasksWhenFillSignedAndClosed() {
        MesProEdhrBatchExecutionDO batch = insertClosedBatch("BATCH-REL-SUBMIT-SIGNED");
        MesProEdhrBatchExecutionTaskDO task = insertApprovedOrdinaryTask(batch.getId(), 7201L);
        insertCompletedExecution(task.getExecutionId(), true);

        MesProEdhrReleaseRespVO result = releaseService.precheck(new MesProEdhrReleasePrecheckReqVO()
                .setBatchExecutionId(batch.getId()));

        assertEquals(MesProEdhrReleaseServiceImpl.CHECK_RESULT_PASS, result.getDhrStatus());
    }

    private MesProEdhrBatchExecutionDO insertClosedBatch(String batchCode) {
        MesProEdhrBatchExecutionDO batch = MesProEdhrBatchExecutionDO.builder()
                .batchExecutionCode("EDHR-BATCH-" + randomLongId())
                .workOrderId(randomLongId())
                .workOrderCode("WO-" + randomLongId())
                .batchCode(batchCode)
                .productId(randomLongId())
                .productCode("PRODUCT-" + randomLongId())
                .productName("测试产品")
                .routeId(randomLongId())
                .routeCode("ROUTE-" + randomLongId())
                .routeName("测试路线")
                .status(MesProEdhrBatchExecutionServiceImpl.BATCH_STATUS_CLOSED)
                .taskTotal(1)
                .taskApprovedCount(1)
                .blockedCount(0)
                .aggregateHash("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa")
                .closedBy(10001L)
                .closedAt(LocalDateTime.now())
                .build();
        batchExecutionMapper.insert(batch);
        return batch;
    }

    private MesProEdhrBatchExecutionTaskDO insertApprovedOrdinaryTask(Long batchExecutionId, Long executionId) {
        MesProEdhrBatchExecutionTaskDO task = MesProEdhrBatchExecutionTaskDO.builder()
                .batchExecutionId(batchExecutionId)
                .nodeType("ROUTE_FORM")
                .routeProcessId(randomLongId())
                .routeProcessSort(1)
                .processId(randomLongId())
                .processCode("PROC-" + randomLongId())
                .processName("普通工序")
                .batchRecordReportId("RPT-" + randomLongId())
                .batchRecordReportName("普通工序记录")
                .batchRecordSort(1)
                .executionMode("SEQUENTIAL")
                .recordCategory("BATCH_RECORD")
                .validationProfile("CONTROLLED_BATCH")
                .requiredPolicy("REQUIRED")
                .ownerRoleKey("PRODUCTION")
                .archiveVisibility("FINAL_DHR")
                .executionId(executionId)
                .status(MesProEdhrBatchExecutionServiceImpl.TASK_STATUS_APPROVED)
                .requiredFlag(Boolean.TRUE)
                .submittedAt(LocalDateTime.now())
                .approvedAt(LocalDateTime.now())
                .build();
        batchTaskMapper.insert(task);
        return task;
    }

    private void insertCompletedExecution(Long executionId, boolean includeSubmitSignature) {
        executionMapper.insert(MesProBatchRecordExecutionDO.builder()
                .id(executionId)
                .executionCode("BRE-" + randomLongId())
                .templateId(randomLongId())
                .templateCode("TPL-" + randomLongId())
                .templateName("普通工序模板")
                .workOrderId(randomLongId())
                .workOrderCode("WO-" + randomLongId())
                .routeProcessId(randomLongId())
                .batchRecordReportId("RPT-" + randomLongId())
                .batchCode("BATCH")
                .status(3)
                .sheetLayoutJson("{\"rows\":{}}")
                .metaJson("{}")
                .executionSnapshotJson("{\"layout\":{\"rows\":{}},\"fields\":[]}")
                .cellValuesJson("[{\"rowIndex\":1,\"columnIndex\":1,\"value\":\"已填写\"}]")
                .cellValuesHash("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb")
                .fieldAuditRevision(1L)
                .fieldAuditHeadHash("cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc")
                .submittedBy(10001L)
                .submittedAt(LocalDateTime.now())
                .approvedBy(10001L)
                .approvedAt(LocalDateTime.now())
                .closedAt(LocalDateTime.now())
                .domainTraceStatus("VERIFIED")
                .build());
        if (includeSubmitSignature) {
            signatureMapper.insert(MesProBatchRecordExecutionSignatureDO.builder()
                    .executionId(executionId)
                    .actorId(10001L)
                    .actorName("生产填写人")
                    .actionType("SUBMIT")
                    .signatureMode("PASSWORD")
                    .passwordVerified(Boolean.TRUE)
                    .signedAt(LocalDateTime.now())
                    .fieldAuditRevision(1L)
                    .fieldAuditHeadHash("cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc")
                    .cellValuesHash("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb")
                    .build());
        }
    }
}
