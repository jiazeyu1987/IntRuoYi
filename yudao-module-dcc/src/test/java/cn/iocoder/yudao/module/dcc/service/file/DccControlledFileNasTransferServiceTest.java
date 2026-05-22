package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileNasTransferReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileNasTransferRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileSubmitReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccCategoryDirectoryBindingDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDistributionRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryPermissionRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryTrainingRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccDirectoryAccessRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteNodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccCategoryDirectoryBindingMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryDistributionRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryPermissionRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryTrainingRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccDirectoryAccessRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccFileDirectoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteNodeMapper;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasListRespVO;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.infra.service.file.NasBrowserService;
import cn.iocoder.yudao.module.infra.service.file.NasFileReadResult;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccControlledFileNasTransferServiceTest extends BaseMockitoUnitTest {

    @Mock
    private NasBrowserService nasBrowserService;
    @Mock
    private FileService fileService;
    @Mock
    private DccControlledFileWorkflowService workflowService;
    @Mock
    private DccFileDirectoryMapper directoryMapper;
    @Mock
    private DccDirectoryAccessRuleMapper directoryAccessRuleMapper;
    @Mock
    private DccFileCategoryMapper categoryMapper;
    @Mock
    private DccCategoryDirectoryBindingMapper categoryDirectoryBindingMapper;
    @Mock
    private DccFileCategoryPermissionRuleMapper permissionRuleMapper;
    @Mock
    private DccFileCategoryDistributionRuleMapper distributionRuleMapper;
    @Mock
    private DccFileCategoryTrainingRuleMapper trainingRuleMapper;
    @Mock
    private DccCategoryApprovalRouteMapper routeMapper;
    @Mock
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;
    @Mock
    private DccControlledFileNasTransferFailureReportService failureReportService;

    @InjectMocks
    private DccControlledFileNasTransferServiceImpl transferService;

    @Test
    void transferNasDirectories_createsDirectoriesCategoriesAndFiles() {
        mockTemplateCategory();
        when(directoryMapper.selectList()).thenReturn(List.of(
                directory(1L, null, "3.DMR", 1)
        ));
        when(categoryMapper.selectList()).thenReturn(List.of(templateCategory()));
        when(categoryDirectoryBindingMapper.selectList()).thenReturn(List.of(
                DccCategoryDirectoryBindingDO.builder().id(301L).categoryId(900250L).directoryId(902634L).active(Boolean.TRUE).build()
        ));
        when(permissionRuleMapper.selectList()).thenReturn(List.of(
                DccFileCategoryPermissionRuleDO.builder().id(401L).categoryId(900250L).actionType("VIEW").subjectType("ROLE").subjectId(1L).active(Boolean.TRUE).remark("tpl").build()
        ));
        when(distributionRuleMapper.selectList()).thenReturn(List.of(
                DccFileCategoryDistributionRuleDO.builder().id(501L).categoryId(900250L).departmentId(10L).distributionMedium("PUBLIC_FOLDER").active(Boolean.TRUE).build()
        ));
        when(trainingRuleMapper.selectList()).thenReturn(List.of(
                DccFileCategoryTrainingRuleDO.builder().id(601L).categoryId(900250L).departmentId(10L).active(Boolean.TRUE).build()
        ));
        when(routeMapper.selectList()).thenReturn(List.of(
                DccCategoryApprovalRouteDO.builder().id(701L).categoryId(900250L).versionNo(1).active(Boolean.TRUE).remark("tpl-route").build()
        ));
        when(routeNodeMapper.selectList()).thenReturn(List.of(
                DccCategoryApprovalRouteNodeDO.builder().id(801L).routeId(701L).stageNo(1).stageCode("DOC_CONTROL_REVIEW").stageName("文控复核").candidateSourceType("USER").candidateSourceId(99L).approveMethod("ANY").required(Boolean.TRUE).sort(1).build()
        ));
        when(directoryAccessRuleMapper.selectList()).thenReturn(List.of());
        when(nasBrowserService.listFiles("3.DMR/01.图纸")).thenReturn(new FileNasListRespVO().setItems(List.of(
                new FileNasListRespVO.Item().setName("Spec.docx").setPath("3.DMR/01.图纸/Spec.docx").setDir(false).setSize(10L),
                new FileNasListRespVO.Item().setName("子目录").setPath("3.DMR/01.图纸/子目录").setDir(true).setSize(0L)
        )));
        when(nasBrowserService.listFiles("3.DMR/01.图纸/子目录")).thenReturn(new FileNasListRespVO().setItems(List.of(
                new FileNasListRespVO.Item().setName("Check.pdf").setPath("3.DMR/01.图纸/子目录/Check.pdf").setDir(false).setSize(12L)
        )));
        when(nasBrowserService.readFile("3.DMR/01.图纸/Spec.docx"))
                .thenReturn(new NasFileReadResult("Spec.docx", "3.DMR/01.图纸/Spec.docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx".getBytes()));
        when(nasBrowserService.readFile("3.DMR/01.图纸/子目录/Check.pdf"))
                .thenReturn(new NasFileReadResult("Check.pdf", "3.DMR/01.图纸/子目录/Check.pdf",
                        "application/pdf", "pdf".getBytes()));
        when(fileService.createFileAndReturnId(eq("docx".getBytes()), eq("Spec.docx"), eq("dcc/original"),
                eq("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))).thenReturn(5001L);
        when(fileService.createFileAndReturnId(eq("pdf".getBytes()), eq("Check.pdf"), eq("dcc/original"),
                eq("application/pdf"))).thenReturn(5002L);
        when(workflowService.submitControlledFileWithoutApproval(eq(99L), any(DccControlledFileSubmitReqVO.class)))
                .thenReturn(6001L, 6002L);

        AtomicLong nextDirectoryId = new AtomicLong(100L);
        doAnswer(invocation -> {
            DccFileDirectoryDO entity = invocation.getArgument(0);
            entity.setId(nextDirectoryId.getAndIncrement());
            return 1;
        }).when(directoryMapper).insert(any(DccFileDirectoryDO.class));
        AtomicLong nextCategoryId = new AtomicLong(200L);
        doAnswer(invocation -> {
            DccFileCategoryDO entity = invocation.getArgument(0);
            entity.setId(nextCategoryId.getAndIncrement());
            return 1;
        }).when(categoryMapper).insert(any(DccFileCategoryDO.class));
        AtomicLong nextBindingId = new AtomicLong(3000L);
        doAnswer(invocation -> {
            DccCategoryDirectoryBindingDO entity = invocation.getArgument(0);
            entity.setId(nextBindingId.getAndIncrement());
            return 1;
        }).when(categoryDirectoryBindingMapper).insert(any(DccCategoryDirectoryBindingDO.class));
        AtomicLong nextRouteId = new AtomicLong(4000L);
        doAnswer(invocation -> {
            DccCategoryApprovalRouteDO entity = invocation.getArgument(0);
            entity.setId(nextRouteId.getAndIncrement());
            return 1;
        }).when(routeMapper).insert(any(DccCategoryApprovalRouteDO.class));

        DccControlledFileNasTransferRespVO result = transferService.transfer(99L, buildReq());

        assertEquals(2, result.getCreatedDirectoryCount());
        assertEquals(1, result.getReusedDirectoryCount());
        assertEquals(2, result.getCreatedCategoryCount());
        assertEquals(0, result.getReusedCategoryCount());
        assertEquals(2, result.getCreatedFileCount());
        assertEquals(0, result.getFailedFileCount());
        assertTrue(result.getFailures().isEmpty());

        ArgumentCaptor<DccControlledFileSubmitReqVO> submitCaptor = ArgumentCaptor.forClass(DccControlledFileSubmitReqVO.class);
        verify(workflowService, org.mockito.Mockito.times(2)).submitControlledFileWithoutApproval(eq(99L), submitCaptor.capture());
        assertEquals(List.of("Spec", "Check"),
                submitCaptor.getAllValues().stream().map(DccControlledFileSubmitReqVO::getFileNumber).toList());
        assertEquals(List.of("V1.0", "V1.0"),
                submitCaptor.getAllValues().stream().map(DccControlledFileSubmitReqVO::getVersionNo).toList());
        assertEquals(LocalDate.of(2026, 5, 22),
                submitCaptor.getAllValues().get(0).getEffectiveDate());
    }

    @Test
    void transferNasDirectories_fileNumberConflict_recordsFailure() {
        mockTemplateCategory();
        when(directoryMapper.selectList()).thenReturn(List.of(directory(1L, null, "3.DMR", 1)));
        when(categoryMapper.selectList()).thenReturn(List.of(templateCategory()));
        when(categoryDirectoryBindingMapper.selectList()).thenReturn(List.of(
                DccCategoryDirectoryBindingDO.builder().id(301L).categoryId(900250L).directoryId(902634L).active(Boolean.TRUE).build()
        ));
        when(permissionRuleMapper.selectList()).thenReturn(List.of());
        when(distributionRuleMapper.selectList()).thenReturn(List.of());
        when(trainingRuleMapper.selectList()).thenReturn(List.of());
        when(routeMapper.selectList()).thenReturn(List.of());
        when(routeNodeMapper.selectList()).thenReturn(List.of());
        when(directoryAccessRuleMapper.selectList()).thenReturn(List.of());
        when(nasBrowserService.listFiles("3.DMR/01.图纸")).thenReturn(new FileNasListRespVO().setItems(List.of(
                new FileNasListRespVO.Item().setName("Spec.docx").setPath("3.DMR/01.图纸/Spec.docx").setDir(false).setSize(10L)
        )));
        when(nasBrowserService.readFile("3.DMR/01.图纸/Spec.docx"))
                .thenReturn(new NasFileReadResult("Spec.docx", "3.DMR/01.图纸/Spec.docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx".getBytes()));
        when(fileService.createFileAndReturnId(eq("docx".getBytes()), eq("Spec.docx"), eq("dcc/original"),
                eq("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))).thenReturn(5001L);
        when(workflowService.submitControlledFileWithoutApproval(eq(99L), any(DccControlledFileSubmitReqVO.class)))
                .thenThrow(new ServiceException(new ErrorCode(1080000012, "file number conflict")));
        doAnswer(invocation -> {
            DccFileDirectoryDO entity = invocation.getArgument(0);
            entity.setId(100L);
            return 1;
        }).when(directoryMapper).insert(any(DccFileDirectoryDO.class));
        doAnswer(invocation -> {
            DccFileCategoryDO entity = invocation.getArgument(0);
            entity.setId(200L);
            return 1;
        }).when(categoryMapper).insert(any(DccFileCategoryDO.class));

        DccControlledFileNasTransferRespVO result = transferService.transfer(99L, buildReq());

        assertEquals(0, result.getCreatedFileCount());
        assertEquals(1, result.getFailedFileCount());
        assertEquals(1, result.getFailures().size());
        assertEquals("3.DMR/01.图纸/Spec.docx", result.getFailures().get(0).getNasPath());
        assertEquals("submit", result.getFailures().get(0).getStage());
    }

    @Test
    void transferNasDirectories_partialFailureContinuesAndWritesFailureReport() throws Exception {
        mockTemplateCategory();
        when(directoryMapper.selectList()).thenReturn(List.of(directory(1L, null, "3.DMR", 1)));
        when(categoryMapper.selectList()).thenReturn(List.of(templateCategory()));
        when(categoryDirectoryBindingMapper.selectList()).thenReturn(List.of(
                DccCategoryDirectoryBindingDO.builder().id(301L).categoryId(900250L).directoryId(902634L).active(Boolean.TRUE).build()
        ));
        when(permissionRuleMapper.selectList()).thenReturn(List.of());
        when(distributionRuleMapper.selectList()).thenReturn(List.of());
        when(trainingRuleMapper.selectList()).thenReturn(List.of());
        when(routeMapper.selectList()).thenReturn(List.of());
        when(routeNodeMapper.selectList()).thenReturn(List.of());
        when(directoryAccessRuleMapper.selectList()).thenReturn(List.of());
        when(nasBrowserService.listFiles("3.DMR/01.图纸")).thenReturn(new FileNasListRespVO().setItems(List.of(
                new FileNasListRespVO.Item().setName("Spec.docx").setPath("3.DMR/01.图纸/Spec.docx").setDir(false).setSize(10L),
                new FileNasListRespVO.Item().setName("Check.pdf").setPath("3.DMR/01.图纸/Check.pdf").setDir(false).setSize(12L)
        )));
        when(nasBrowserService.readFile("3.DMR/01.图纸/Spec.docx"))
                .thenReturn(new NasFileReadResult("Spec.docx", "3.DMR/01.图纸/Spec.docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx".getBytes()));
        when(nasBrowserService.readFile("3.DMR/01.图纸/Check.pdf"))
                .thenReturn(new NasFileReadResult("Check.pdf", "3.DMR/01.图纸/Check.pdf",
                        "application/pdf", "pdf".getBytes()));
        when(fileService.createFileAndReturnId(eq("docx".getBytes()), eq("Spec.docx"), eq("dcc/original"),
                eq("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))).thenReturn(5001L);
        when(fileService.createFileAndReturnId(eq("pdf".getBytes()), eq("Check.pdf"), eq("dcc/original"),
                eq("application/pdf"))).thenReturn(5002L);
        when(workflowService.submitControlledFileWithoutApproval(eq(99L), any(DccControlledFileSubmitReqVO.class)))
                .thenThrow(new ServiceException(new ErrorCode(1080000012, "file number conflict")))
                .thenReturn(6002L);
        when(failureReportService.write(any(DccControlledFileNasTransferReqVO.class),
                any(DccControlledFileNasTransferRespVO.class)))
                .thenReturn(new DccControlledFileNasTransferFailureReportService.FailureReport(
                        "D:/ProjectPackage/Int/IntRuoyi/output/runtime/doc/nas-transfer-failure-reports/test.md",
                        "2026-05-23 10:00:00"));
        doAnswer(invocation -> {
            DccFileDirectoryDO entity = invocation.getArgument(0);
            entity.setId(100L);
            return 1;
        }).when(directoryMapper).insert(any(DccFileDirectoryDO.class));
        doAnswer(invocation -> {
            DccFileCategoryDO entity = invocation.getArgument(0);
            entity.setId(200L);
            return 1;
        }).when(categoryMapper).insert(any(DccFileCategoryDO.class));

        DccControlledFileNasTransferRespVO result = transferService.transfer(99L, buildReq());

        assertEquals(1, result.getCreatedFileCount());
        assertEquals(1, result.getFailedFileCount());
        assertEquals(1, result.getFailures().size());
        assertEquals("D:/ProjectPackage/Int/IntRuoyi/output/runtime/doc/nas-transfer-failure-reports/test.md",
                result.getFailureReportPath());
        assertEquals("2026-05-23 10:00:00", result.getFailureReportGeneratedAt());
        verify(failureReportService).write(any(DccControlledFileNasTransferReqVO.class),
                any(DccControlledFileNasTransferRespVO.class));
        verify(workflowService, org.mockito.Mockito.times(2))
                .submitControlledFileWithoutApproval(eq(99L), any(DccControlledFileSubmitReqVO.class));
    }

    private static DccControlledFileNasTransferReqVO buildReq() {
        DccControlledFileNasTransferReqVO reqVO = new DccControlledFileNasTransferReqVO();
        reqVO.setSelectedNasPaths(List.of("3.DMR/01.图纸"));
        reqVO.setTemplateCategoryId(900250L);
        reqVO.setEffectiveDate(LocalDate.of(2026, 5, 22));
        return reqVO;
    }

    private void mockTemplateCategory() {
        when(categoryMapper.selectById(900250L)).thenReturn(templateCategory());
    }

    private static DccFileCategoryDO templateCategory() {
        return DccFileCategoryDO.builder()
                .id(900250L)
                .code("INTAUTH-1")
                .name("产品技术要求")
                .active(Boolean.TRUE)
                .distributionRequired(Boolean.TRUE)
                .trainingRequired(Boolean.TRUE)
                .sort(1)
                .build();
    }

    private static DccFileDirectoryDO directory(Long id, Long parentId, String name, int sort) {
        return DccFileDirectoryDO.builder()
                .id(id)
                .parentId(parentId)
                .code("DIR-" + id)
                .name(name)
                .active(Boolean.TRUE)
                .sort(sort)
                .remark("test")
                .build();
    }
}
