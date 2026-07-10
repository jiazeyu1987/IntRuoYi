package cn.iocoder.yudao.module.dcc.dal.mysql.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileRecognitionFailureSummaryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileRecognitionRecordDO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DccControlledFileRecognitionRecordMapperTest extends BaseDbUnitTest {

    @Resource
    private DccControlledFileRecognitionRecordMapper mapper;

    @Test
    void selectFailureSummariesByBatchTaskIdGroupsAndOrdersRepeatedReasons() {
        mapper.upsert(record(1001L, 9001L, "FAILED", "AI classification request timed out"));
        mapper.upsert(record(1002L, 9001L, "FAILED", "AI classification request timed out"));
        mapper.upsert(record(1003L, 9001L, "FAILED", "source file missing"));
        mapper.upsert(record(1004L, 9001L, "SUCCESS", null));
        mapper.upsert(record(1005L, 9002L, "FAILED", "other task failure"));

        List<DccControlledFileRecognitionFailureSummaryDO> summaries =
                mapper.selectFailureSummariesByBatchTaskId(9001L, 3);

        assertEquals(2, summaries.size());
        assertEquals("AI classification request timed out", summaries.get(0).getFailureMessage());
        assertEquals(2L, summaries.get(0).getFailureCount());
        assertEquals("source file missing", summaries.get(1).getFailureMessage());
        assertEquals(1L, summaries.get(1).getFailureCount());
    }

    private DccControlledFileRecognitionRecordDO record(Long fileId, Long taskId,
                                                        String status, String failureMessage) {
        return DccControlledFileRecognitionRecordDO.builder()
                .tenantId(0L)
                .controlledFileId(fileId)
                .recognitionScope("FILE_CATEGORY")
                .recognitionMethod("BATCH_FILE_CATEGORY")
                .recognitionVersion("file-category-v1")
                .status(status)
                .batchTaskId(taskId)
                .failureMessage(failureMessage)
                .recognizedBy(99L)
                .recognizedTime(LocalDateTime.now())
                .build();
    }
}
