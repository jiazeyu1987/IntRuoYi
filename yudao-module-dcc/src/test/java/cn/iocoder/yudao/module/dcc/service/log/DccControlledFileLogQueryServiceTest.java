package cn.iocoder.yudao.module.dcc.service.log;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.log.vo.DccControlledFileLogPageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.log.vo.DccControlledFileLogRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileAccessLogDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileMetadataChangeDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileMetadataChangeItemDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileTrainingProgressDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.projectcode.DccProjectCodeAssignmentDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.projectcode.DccProjectCodeDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.protection.DccControlledFileAccessEventDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileAccessLogMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMetadataChangeItemMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMetadataChangeMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileTrainingProgressMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.projectcode.DccProjectCodeAssignmentMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.projectcode.DccProjectCodeMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.protection.DccControlledFileAccessEventMapper;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@Import(DccControlledFileLogQueryServiceImpl.class)
class DccControlledFileLogQueryServiceTest extends BaseDbUnitTest {

    @Resource
    private DccControlledFileLogQueryService logQueryService;
    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private DccControlledFileAccessEventMapper accessEventMapper;
    @Resource
    private DccControlledFileAccessLogMapper accessLogMapper;
    @Resource
    private DccProjectCodeMapper projectCodeMapper;
    @Resource
    private DccProjectCodeAssignmentMapper assignmentMapper;
    @Resource
    private DccControlledFileMetadataChangeMapper changeMapper;
    @Resource
    private DccControlledFileMetadataChangeItemMapper changeItemMapper;
    @Resource
    private DccControlledFileTrainingProgressMapper trainingProgressMapper;
    @MockitoBean
    private AdminUserApi adminUserApi;

    @BeforeEach
    void setUpUsers() {
        when(adminUserApi.getUserList(ArgumentMatchers.<Collection<Long>>any())).thenAnswer(invocation -> {
            Collection<Long> ids = invocation.getArgument(0);
            return ids.stream()
                    .map(id -> new AdminUserRespDTO().setId(id).setNickname("用户" + id))
                    .toList();
        });
    }

    @Test
    void getLogPage_sortsMultipleSourcesAndFiltersByTypeKeywordAndTime() {
        DccControlledFileDO file = insertControlledFile(1001L, "DOC-1001", "离心泵SOP", "A");
        insertAccessAudit(file, 2001L, "PREVIEW", "SUCCESS",
                LocalDateTime.of(2026, 7, 14, 9, 0));
        DccProjectCodeDO projectCode = insertProjectCode(3001L, "IR-PTC", "PTC-A");
        DccProjectCodeAssignmentDO assignment = insertAssignment(projectCode, 2002L,
                LocalDateTime.of(2026, 7, 14, 10, 0));
        insertProjectCodeChange(file, projectCode, assignment, 2003L,
                LocalDateTime.of(2026, 7, 14, 11, 0));
        insertTrainingProgress(file, 2004L, LocalDateTime.of(2026, 7, 14, 12, 0));

        DccControlledFileLogPageReqVO allReq = new DccControlledFileLogPageReqVO();
        allReq.setPageNo(1);
        allReq.setPageSize(20);
        PageResult<DccControlledFileLogRespVO> allPage = logQueryService.getLogPage(allReq);

        assertEquals(4L, allPage.getTotal());
        assertEquals(List.of("TRAINING_EXECUTION", "PROJECT_CODE_CHANGE", "PROJECT_CODE_ASSIGNMENT",
                "CONTROLLED_FILE_AUDIT"), allPage.getList().stream()
                .map(DccControlledFileLogRespVO::getLogType).toList());

        DccControlledFileLogPageReqVO changeReq = new DccControlledFileLogPageReqVO();
        changeReq.setLogType("PROJECT_CODE_CHANGE");
        changeReq.setFieldName("fileTypeLevel2");
        PageResult<DccControlledFileLogRespVO> changePage = logQueryService.getLogPage(changeReq);

        assertEquals(1L, changePage.getTotal());
        DccControlledFileLogRespVO changeRow = changePage.getList().get(0);
        assertEquals("字段修改", changeRow.getActionLabel());
        assertEquals("成功", changeRow.getResultLabel());
        assertEquals("DOC-1001", changeRow.getFileNumber());
        assertEquals("离心泵SOP", changeRow.getFileName());
        assertEquals("用户2003", changeRow.getOperatorName());
        assertEquals("旧阶段", changeRow.getOldValueText());
        assertEquals("新阶段", changeRow.getNewValueText());
        assertTrue(changeRow.getDetailJson().contains("\"fieldName\":\"fileTypeLevel2\""));

        DccControlledFileLogPageReqVO keywordReq = new DccControlledFileLogPageReqVO();
        keywordReq.setKeyword("IR-PTC");
        PageResult<DccControlledFileLogRespVO> keywordPage = logQueryService.getLogPage(keywordReq);
        assertEquals(Set.of("PROJECT_CODE_ASSIGNMENT", "PROJECT_CODE_CHANGE"),
                Set.copyOf(keywordPage.getList().stream().map(DccControlledFileLogRespVO::getLogType).toList()));

        DccControlledFileLogPageReqVO timeReq = new DccControlledFileLogPageReqVO();
        timeReq.setOccurredAt(new LocalDateTime[]{
                LocalDateTime.of(2026, 7, 14, 10, 30),
                LocalDateTime.of(2026, 7, 14, 12, 30)
        });
        PageResult<DccControlledFileLogRespVO> timePage = logQueryService.getLogPage(timeReq);
        assertEquals(List.of("TRAINING_EXECUTION", "PROJECT_CODE_CHANGE"), timePage.getList().stream()
                .map(DccControlledFileLogRespVO::getLogType).toList());
    }

    private DccControlledFileDO insertControlledFile(Long id, String fileNumber, String fileName, String versionNo) {
        DccControlledFileDO file = DccControlledFileDO.builder()
                .id(id)
                .masterId(7000L + id)
                .categoryId(11L)
                .directoryId(31L)
                .sourceFileId(8000L + id)
                .originalFileId(9000L + id)
                .fileName(fileName)
                .title(fileName)
                .fileNumber(fileNumber)
                .processType("CONTROLLED_FILE")
                .versionNo(versionNo)
                .status("ACTIVE")
                .submitterId(100L)
                .requesterId(101L)
                .fileTypeLevel2("新阶段")
                .build();
        controlledFileMapper.insert(file);
        return file;
    }

    private void insertAccessAudit(DccControlledFileDO file, Long userId, String actionType, String result,
                                   LocalDateTime occurredAt) {
        DccControlledFileAccessEventDO accessEvent = DccControlledFileAccessEventDO.builder()
                .accessEventCode("AE-" + file.getId())
                .controlledFileId(file.getId())
                .fileVersionNo(file.getVersionNo())
                .userId(userId)
                .accessType(actionType)
                .purpose("CONTROLLED_PREVIEW")
                .result(result)
                .requestId("REQ-" + file.getId())
                .occurredAt(occurredAt)
                .build();
        accessEventMapper.insert(accessEvent);
        accessLogMapper.insert(DccControlledFileAccessLogDO.builder()
                .controlledFileId(file.getId())
                .accessEventId(accessEvent.getId())
                .accessEventCode(accessEvent.getAccessEventCode())
                .fileVersionNo(file.getVersionNo())
                .userId(userId)
                .actionType(actionType)
                .purpose("CONTROLLED_PREVIEW")
                .result(result)
                .requestId(accessEvent.getRequestId())
                .build());
    }

    private DccProjectCodeDO insertProjectCode(Long id, String projectName, String projectCodeText) {
        DccProjectCodeDO projectCode = DccProjectCodeDO.builder()
                .id(id)
                .projectName(projectName)
                .projectCode(projectCodeText)
                .status("ENABLE")
                .build();
        projectCodeMapper.insert(projectCode);
        return projectCode;
    }

    private DccProjectCodeAssignmentDO insertAssignment(DccProjectCodeDO projectCode, Long assigneeUserId,
                                                        LocalDateTime assignedTime) {
        DccProjectCodeAssignmentDO assignment = DccProjectCodeAssignmentDO.builder()
                .id(4001L)
                .assignmentNo("DCC-A-4001")
                .projectCodeId(projectCode.getId())
                .scopeMode("PROJECT_CODE_CURRENT_FILES")
                .assigneeUserId(assigneeUserId)
                .assignedBy(1999L)
                .assignedTime(assignedTime)
                .status("ACTIVE")
                .assignmentReason("修正项目代码")
                .fileCount(1)
                .changedFileCount(0)
                .changedFieldCount(0)
                .build();
        assignmentMapper.insert(assignment);
        return assignment;
    }

    private void insertProjectCodeChange(DccControlledFileDO file, DccProjectCodeDO projectCode,
                                         DccProjectCodeAssignmentDO assignment, Long operatorUserId,
                                         LocalDateTime changedTime) {
        DccControlledFileMetadataChangeDO change = DccControlledFileMetadataChangeDO.builder()
                .id(5001L)
                .assignmentId(assignment.getId())
                .projectCodeId(projectCode.getId())
                .controlledFileId(file.getId())
                .masterId(file.getMasterId())
                .operatorUserId(operatorUserId)
                .source("ASSIGNMENT_USER")
                .changeReason("纠正阶段")
                .changedFieldCount(1)
                .changedTime(changedTime)
                .build();
        changeMapper.insert(change);
        changeItemMapper.insert(DccControlledFileMetadataChangeItemDO.builder()
                .id(5002L)
                .changeId(change.getId())
                .assignmentId(assignment.getId())
                .projectCodeId(projectCode.getId())
                .controlledFileId(file.getId())
                .operatorUserId(operatorUserId)
                .fieldName("fileTypeLevel2")
                .fieldLabel("文件类别 II")
                .oldValueText("旧阶段")
                .newValueText("新阶段")
                .changedTime(changedTime)
                .build());
    }

    private void insertTrainingProgress(DccControlledFileDO file, Long userId, LocalDateTime acknowledgedAt) {
        trainingProgressMapper.insert(DccControlledFileTrainingProgressDO.builder()
                .id(6001L)
                .controlledFileId(file.getId())
                .userId(userId)
                .requiredViewSeconds(600)
                .accumulatedViewSeconds(600)
                .firstViewedAt(acknowledgedAt.minusMinutes(20))
                .lastViewedAt(acknowledgedAt.minusMinutes(1))
                .acknowledgedAt(acknowledgedAt)
                .build());
    }
}
