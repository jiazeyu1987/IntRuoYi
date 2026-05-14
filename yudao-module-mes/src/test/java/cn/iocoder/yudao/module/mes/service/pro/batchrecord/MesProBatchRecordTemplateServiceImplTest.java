package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportCommitReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportCommitRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportParseRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplatePageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateUpdateReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordImportDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordTemplateDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordImportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordTemplateMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Import({MesProBatchRecordTemplateServiceImpl.class, MesProBatchRecordWordParser.class})
class MesProBatchRecordTemplateServiceImplTest extends BaseDbUnitTest {

    @Resource
    private MesProBatchRecordTemplateServiceImpl service;
    @Resource
    private MesProBatchRecordImportMapper importMapper;
    @Resource
    private MesProBatchRecordTemplateMapper templateMapper;
    @Resource
    private MesProProcessMapper processMapper;

    @Test
    void parseImportPreview_docFixture_persistsSessionWithoutTemplates() throws IOException {
        MesProBatchRecordTemplateImportParseRespVO response =
                service.parseImportPreview("pressure-pump-record.doc", readFixture("fixtures/pressure-pump-record.doc"));

        assertNotNull(response.getImportId());
        assertEquals(".doc", response.getSourceExtension());
        assertEquals(10, response.getTableCount());
        assertEquals(10, response.getCandidates().size());
        assertEquals(1, response.getCandidates().get(0).getSourceTableIndex());
        assertEquals(response.getImportId(), response.getCandidates().get(0).getImportId());
        assertEquals(0L, templateMapper.selectCount());

        MesProBatchRecordImportDO importSession = importMapper.selectById(response.getImportId());
        assertNotNull(importSession);
        assertEquals(10, importSession.getTableCount());
        assertEquals(0, importSession.getSelectedCount());
        assertFalse(Boolean.TRUE.equals(importSession.getCommitted()));
    }

    @Test
    void commitImport_persistsOnlySelectedTemplatesAndMarksSessionCommitted() throws IOException {
        MesProBatchRecordTemplateImportParseRespVO parsed =
                service.parseImportPreview("pressure-pump-record.doc", readFixture("fixtures/pressure-pump-record.doc"));

        MesProBatchRecordTemplateImportCommitReqVO reqVO = new MesProBatchRecordTemplateImportCommitReqVO();
        reqVO.setImportId(parsed.getImportId());
        reqVO.setSelectedTableIndexes(List.of(1, 3));

        MesProBatchRecordTemplateImportCommitRespVO response = service.commitImport(reqVO);

        assertEquals(2, response.getCreatedCount());
        assertEquals(2, response.getCreatedIds().size());
        assertEquals(2L, templateMapper.selectCount());
        List<MesProBatchRecordTemplateDO> templates = templateMapper.selectList();
        assertEquals(parsed.getCandidates().get(0).getTemplateCode(), templates.get(0).getTemplateCode());
        assertEquals(parsed.getCandidates().get(0).getTemplateName(), templates.get(0).getTemplateName());
        assertEquals(1, templates.get(0).getSort());
        assertEquals(3, templates.get(1).getSort());

        MesProBatchRecordImportDO importSession = importMapper.selectById(parsed.getImportId());
        assertEquals(Boolean.TRUE, importSession.getCommitted());
        assertEquals(2, importSession.getSelectedCount());
    }

    @Test
    void pageGetUpdateDelete_followContractAndValidateTemplateCodeUniqueness() {
        MesProProcessDO process = MesProProcessDO.builder()
                .code("PROC-001")
                .name("Mixing")
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build();
        processMapper.insert(process);

        MesProBatchRecordTemplateDO existing = MesProBatchRecordTemplateDO.builder()
                .templateCode("BR-OLD-001")
                .templateName("Original")
                .importId(randomLongId())
                .sort(1)
                .status(CommonStatusEnum.ENABLE.getStatus())
                .productName("Pressure Pump")
                .sourceTableIndex(1)
                .tableTitle("Product Information")
                .sheetLayoutJson("{\"rows\":[]}")
                .metaJson("{\"source\":\"test\"}")
                .remark("")
                .build();
        templateMapper.insert(existing);

        MesProBatchRecordTemplateDO duplicate = MesProBatchRecordTemplateDO.builder()
                .templateCode("BR-DUP-001")
                .templateName("Duplicate Guard")
                .importId(randomLongId())
                .sort(2)
                .status(CommonStatusEnum.ENABLE.getStatus())
                .productName("Pressure Pump")
                .sourceTableIndex(2)
                .tableTitle("Operation Record")
                .sheetLayoutJson("{\"rows\":[]}")
                .metaJson("{\"source\":\"test\"}")
                .remark("")
                .build();
        templateMapper.insert(duplicate);

        MesProBatchRecordTemplatePageReqVO pageReqVO = new MesProBatchRecordTemplatePageReqVO();
        pageReqVO.setPageNo(1);
        pageReqVO.setPageSize(10);
        pageReqVO.setTemplateCode("BR-OLD");
        PageResult<MesProBatchRecordTemplateRespVO> page = service.getBatchRecordTemplatePage(pageReqVO);
        assertEquals(1, page.getTotal());

        MesProBatchRecordTemplateUpdateReqVO updateReqVO = new MesProBatchRecordTemplateUpdateReqVO();
        updateReqVO.setId(existing.getId());
        updateReqVO.setTemplateCode("BR-NEW-001");
        updateReqVO.setTemplateName("Updated");
        updateReqVO.setSort(9);
        updateReqVO.setStatus(CommonStatusEnum.ENABLE.getStatus());
        updateReqVO.setProcessId(process.getId());
        updateReqVO.setProductName("Updated Product");
        updateReqVO.setRemark("updated");
        service.updateBatchRecordTemplate(updateReqVO);

        MesProBatchRecordTemplateRespVO detail = service.getBatchRecordTemplate(existing.getId());
        assertEquals("BR-NEW-001", detail.getTemplateCode());
        assertEquals(process.getId(), detail.getProcessId());
        assertEquals("Mixing", detail.getProcessName());
        assertEquals("Updated Product", detail.getProductName());

        MesProBatchRecordTemplateUpdateReqVO duplicateReqVO = new MesProBatchRecordTemplateUpdateReqVO();
        duplicateReqVO.setId(existing.getId());
        duplicateReqVO.setTemplateCode("BR-DUP-001");
        duplicateReqVO.setTemplateName("Updated");
        duplicateReqVO.setSort(9);
        duplicateReqVO.setStatus(CommonStatusEnum.ENABLE.getStatus());
        duplicateReqVO.setProcessId(process.getId());
        duplicateReqVO.setProductName("Updated Product");
        duplicateReqVO.setRemark("updated");
        assertThrows(Exception.class, () -> service.updateBatchRecordTemplate(duplicateReqVO));

        service.deleteBatchRecordTemplate(existing.getId());
        assertEquals(1L, templateMapper.selectCount());
    }

    private static byte[] readFixture(String path) throws IOException {
        try (InputStream inputStream = MesProBatchRecordTemplateServiceImplTest.class.getClassLoader()
                .getResourceAsStream(path)) {
            assertNotNull(inputStream, "Missing fixture: " + path);
            return inputStream.readAllBytes();
        }
    }
}
