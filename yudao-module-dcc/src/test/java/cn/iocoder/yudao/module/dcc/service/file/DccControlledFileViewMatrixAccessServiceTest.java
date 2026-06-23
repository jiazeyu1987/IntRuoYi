package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccApprovalPositionDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccPositionAssignmentDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccCategoryViewMatrixRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccApprovalPositionMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccPositionAssignmentMapper;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.module.dcc.service.file.DccControlledFileViewMatrixAccessService.SUBJECT_DCC_POSITION;
import static cn.iocoder.yudao.module.dcc.service.file.DccControlledFileViewMatrixAccessService.SUBJECT_DEPT;
import static cn.iocoder.yudao.module.dcc.service.file.DccControlledFileViewMatrixAccessService.SUBJECT_POST;
import static cn.iocoder.yudao.module.dcc.service.file.DccControlledFileViewMatrixAccessService.SUBJECT_UNMAPPED_EXCEL;
import static cn.iocoder.yudao.module.dcc.service.file.DccControlledFileViewMatrixAccessService.SUBJECT_USER;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileViewMatrixAccessService.ViewMatrixRuleInput;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class DccControlledFileViewMatrixAccessServiceTest extends BaseMockitoUnitTest {

    @Mock
    private DccCategoryViewMatrixRuleMapper ruleMapper;
    @Mock
    private DccPositionAssignmentMapper positionAssignmentMapper;
    @Mock
    private DccApprovalPositionMapper approvalPositionMapper;
    @Mock
    private AdminUserApi adminUserApi;

    @InjectMocks
    private DccControlledFileViewMatrixAccessService accessService;

    @Test
    void previewViewMatrixAccessDetails_resolvesUserDepartmentPostAndReportsDuplicateUser() {
        when(adminUserApi.getUser(201L)).thenReturn(user(201L, "文控"));
        when(adminUserApi.getUserListByDeptIds(List.of(300L))).thenReturn(List.of(user(201L, "文控"), user(202L, "QA")));
        when(adminUserApi.getUserListByPostIds(List.of(400L))).thenReturn(List.of(user(203L, "工艺")));

        var result = accessService.previewViewMatrixAccessDetails(10L, List.of(
                rule("A", "文控", "●", SUBJECT_USER, 201L),
                rule("B", "QA", "●", SUBJECT_DEPT, 300L),
                rule("C", "生产", "●", SUBJECT_POST, 400L)));

        assertEquals(List.of(201L, 201L, 202L, 203L),
                result.subjects().stream().map(DccControlledFileViewMatrixAccessService.ViewMatrixAccessSubject::userId)
                        .toList());
        assertTrue(result.risks().stream().anyMatch(risk -> "VIEW_MATRIX_DUPLICATE_USER".equals(risk.code())));
        assertFalse(result.risks().stream().anyMatch(DccControlledFileViewMatrixAccessService.ViewMatrixAccessRisk::blocking));
        assertTrue(result.subjects().stream().allMatch(subject ->
                DccControlledFileViewMatrixAccessService.SOURCE_CURRENT_VIEW_MATRIX.equals(subject.source())));
    }

    @Test
    void previewViewMatrixAccessDetails_blocksUnmappedExcelAndManagerScopeWithoutExplicitUserRule() {
        var result = accessService.previewViewMatrixAccessDetails(10L, List.of(
                rule("D", "市场 / 注册", "●", SUBJECT_UNMAPPED_EXCEL, null),
                rule("E", "生产主管及以上", "▲", SUBJECT_DEPT, 300L)));

        assertTrue(result.subjects().isEmpty());
        assertEquals(Set.of("VIEW_MATRIX_SUBJECT_UNMAPPED", "VIEW_MATRIX_MANAGER_SCOPE_UNRESOLVED"),
                riskCodes(result));
        assertTrue(result.risks().stream().allMatch(DccControlledFileViewMatrixAccessService.ViewMatrixAccessRisk::blocking));
    }

    @Test
    void previewViewMatrixAccessDetails_blocksEmptyPostAndMissingSubjectId() {
        when(adminUserApi.getUserListByPostIds(List.of(400L))).thenReturn(List.of());

        var result = accessService.previewViewMatrixAccessDetails(10L, List.of(
                rule("F", "空岗位", "●", SUBJECT_POST, 400L),
                rule("G", "缺少主体", "●", SUBJECT_USER, null)));

        assertTrue(result.subjects().isEmpty());
        assertEquals(Set.of("VIEW_MATRIX_SUBJECT_EMPTY", "VIEW_MATRIX_SUBJECT_ID_MISSING"), riskCodes(result));
        assertTrue(result.risks().stream().allMatch(DccControlledFileViewMatrixAccessService.ViewMatrixAccessRisk::blocking));
    }

    @Test
    void previewViewMatrixAccessDetails_resolvesDccPositionAssignmentsAndFillsUserNames() {
        when(approvalPositionMapper.selectById(500L)).thenReturn(DccApprovalPositionDO.builder()
                .id(500L).name("文档管理员").build());
        when(positionAssignmentMapper.selectActiveListByPositionId(500L)).thenReturn(List.of(
                DccPositionAssignmentDO.builder().id(1L).positionId(500L).assignmentType("USER")
                        .userId(301L).active(Boolean.TRUE).build(),
                DccPositionAssignmentDO.builder().id(2L).positionId(500L).assignmentType("POST")
                        .systemPostId(401L).active(Boolean.TRUE).build()));
        when(adminUserApi.getUserListByPostIds(List.of(401L))).thenReturn(List.of(user(302L, null)));
        when(adminUserApi.getUserList(List.of(301L, 302L))).thenReturn(List.of(user(301L, "赵杰"), user(302L, "瑛泰管理员")));

        var result = accessService.previewViewMatrixAccessDetails(10L, List.of(
                rule("H", "文档管理员", "●", SUBJECT_DCC_POSITION, 500L)));

        assertEquals(List.of(301L, 302L),
                result.subjects().stream().map(DccControlledFileViewMatrixAccessService.ViewMatrixAccessSubject::userId)
                        .toList());
        assertEquals(List.of("赵杰", "瑛泰管理员"),
                result.subjects().stream().map(DccControlledFileViewMatrixAccessService.ViewMatrixAccessSubject::userName)
                        .toList());
        assertTrue(result.risks().isEmpty());
    }

    private ViewMatrixRuleInput rule(String column, String label, String marker, String subjectType, Long subjectId) {
        return new ViewMatrixRuleInput(null, 10L, "电子文控系统推进计划及需求表.xlsx", 12, column, label,
                label, null, marker, null, subjectType, subjectId, Boolean.TRUE, null);
    }

    private AdminUserRespDTO user(Long id, String nickname) {
        return new AdminUserRespDTO().setId(id).setNickname(nickname);
    }

    private Set<String> riskCodes(DccControlledFileViewMatrixAccessService.ViewMatrixAccessResolution result) {
        return result.risks().stream()
                .map(DccControlledFileViewMatrixAccessService.ViewMatrixAccessRisk::code)
                .collect(Collectors.toSet());
    }
}
