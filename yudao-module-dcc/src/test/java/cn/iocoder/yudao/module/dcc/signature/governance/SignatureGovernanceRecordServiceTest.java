package cn.iocoder.yudao.module.dcc.signature.governance;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.governance.vo.SignatureGovernanceRecordPageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.governance.vo.SignatureGovernanceRecordRespVO;
import cn.iocoder.yudao.module.dcc.dal.mysql.signature.governance.SignatureGovernanceRecordMapper;
import cn.iocoder.yudao.module.dcc.signature.service.records.SignatureGovernanceRecordPdfArtifact;
import cn.iocoder.yudao.module.dcc.signature.service.records.SignatureGovernanceRecordServiceImpl;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SignatureGovernanceRecordServiceTest extends BaseMockitoUnitTest {

    @Mock
    private SignatureGovernanceRecordMapper recordMapper;

    @Test
    void pageDelegatesToUnionMapperAndKeepsGlobalPaginationMetadata() {
        SignatureGovernanceRecordPageReqVO reqVO = new SignatureGovernanceRecordPageReqVO();
        reqVO.setPageNo(2);
        reqVO.setPageSize(20);
        reqVO.setSourceCodes(List.of("FILE", "BATCH_RECORD", "SHOWROOM"));
        reqVO.setKeyword("BR-20260714");
        reqVO.setSignerUserId(101L);
        reqVO.setSignerKeyword("张三");
        reqVO.setActionCode("APPROVE");
        reqVO.setEvidenceHash("hash-abc");
        reqVO.setSignedAt(new LocalDateTime[] {
                LocalDateTime.of(2026, 7, 1, 0, 0),
                LocalDateTime.of(2026, 7, 14, 23, 59)
        });

        SignatureGovernanceRecordRespVO row = new SignatureGovernanceRecordRespVO();
        row.setGlobalId("FILE-1001");
        row.setSourceCode("FILE");
        row.setSourceLabel("文件");
        row.setSourceTable("dcc_controlled_file_signature");
        row.setSourceRecordId(1001L);
        row.setBusinessRecordCode("DCC-001");
        row.setBusinessRecordName("受控文件");
        row.setSignerName("张三");
        row.setActionLabel("批准");
        row.setSignedAt(LocalDateTime.of(2026, 7, 14, 10, 30));

        Page<SignatureGovernanceRecordRespVO> mapperPage = new Page<>(2, 20, 3);
        mapperPage.setRecords(List.of(row));
        when(recordMapper.selectSignatureRecordPage(any(), same(reqVO))).thenReturn(mapperPage);

        SignatureGovernanceRecordServiceImpl service = new SignatureGovernanceRecordServiceImpl(recordMapper);
        PageResult<SignatureGovernanceRecordRespVO> result = service.getPage(reqVO);

        assertEquals(3L, result.getTotal());
        assertEquals("FILE-1001", result.getList().get(0).getGlobalId());
        assertEquals("文件", result.getList().get(0).getSourceLabel());
        ArgumentCaptor<IPage<SignatureGovernanceRecordRespVO>> pageCaptor = ArgumentCaptor.forClass(IPage.class);
        verify(recordMapper).selectSignatureRecordPage(pageCaptor.capture(), same(reqVO));
        assertEquals(2L, pageCaptor.getValue().getCurrent());
        assertEquals(20L, pageCaptor.getValue().getSize());
    }

    @Test
    void mapperXmlUsesUnionAllForOnlyRealPersistedSignatureSources() throws Exception {
        String xml = Files.readString(Path.of(
                "src/main/resources/mapper/signature/governance/SignatureGovernanceRecordMapper.xml"),
                StandardCharsets.UTF_8);

        assertTrue(xml.contains("UNION ALL"));
        assertTrue(xml.contains("dcc_controlled_file_signature"));
        assertTrue(xml.contains("mes_pro_batch_record_execution_signature"));
        assertTrue(xml.contains("showroom_change_request_signature"));
        assertTrue(xml.contains("bpm_approval_signature_record"));
        assertTrue(xml.contains("CONVERT('FILE' USING utf8mb4) AS source_code"));
        assertTrue(xml.contains("CONVERT('BATCH_RECORD' USING utf8mb4) AS source_code"));
        assertTrue(xml.contains("CONVERT('SHOWROOM' USING utf8mb4) AS source_code"));
        assertTrue(xml.contains("CONVERT(sig.module_code USING utf8mb4) AS source_code"));
        assertTrue(xml.contains("CONVERT('文件' USING utf8mb4) AS source_label"));
        assertTrue(xml.contains("CONVERT('批记录' USING utf8mb4) AS source_label"));
        assertTrue(xml.contains("CONVERT('展厅' USING utf8mb4) AS source_label"));
        assertTrue(xml.contains("WHEN sig.module_code = 'BPM' THEN 'BPM审批'"));
        assertTrue(xml.contains("WHEN sig.module_code = 'MES_FEEDBACK' THEN '报工审批'"));
        assertFalse(xml.contains("COLLATE"), "JSQLParser-backed tenant interceptor cannot parse COLLATE in UNION mapper SQL");
        assertTrue(xml.contains("ORDER BY merged.signed_at DESC, merged.source_record_id DESC"));
        assertTrue(xml.contains("sourceCodes"));
        assertTrue(xml.contains("keyword"));
        assertTrue(xml.contains("signerUserId"));
        assertTrue(xml.contains("merged.signer_user_id = #{reqVO.signerUserId}"));
        assertTrue(xml.contains("signerKeyword"));
        assertTrue(xml.contains("evidenceHash"));
        assertTrue(xml.contains("signedAt"));
        assertTrue(xml.contains("selectSignatureRecordByGlobalId"));
        assertTrue(xml.contains("merged.global_id = #{globalId}"));
        assertFalse(xml.contains("'SCHEDULING' AS source_code"));
        assertFalse(xml.contains("'DOCUMENT_CONTROL' AS source_code"));
        assertFalse(xml.toLowerCase().contains("mock"));
        assertFalse(xml.toLowerCase().contains("fallback"));
    }

    @Test
    void exportRecordPdfLoadsExactGlobalRecordAndRendersPdfArtifact() {
        SignatureGovernanceRecordRespVO row = new SignatureGovernanceRecordRespVO();
        row.setGlobalId("BPM-1784126214000");
        row.setSourceCode("BPM");
        row.setSourceLabel("BPM审批");
        row.setSourceTable("bpm_approval_signature_record");
        row.setSourceRecordId(1784126214000L);
        row.setBusinessRecordCode("e102a571-804d-11f1-be22");
        row.setBusinessRecordName("BPM审批 e102a571-804d-11f1-be22");
        row.setSignerName("玻璃管理员");
        row.setActionCode("APPROVE");
        row.setActionLabel("审批通过");
        row.setMeaningLabel("电子签名密码已验证");
        row.setComment("APPROVE");
        row.setSignedAt(LocalDateTime.of(2026, 7, 15, 17, 30, 14));
        row.setEvidenceStatus("PASSWORD_VERIFIED");
        when(recordMapper.selectSignatureRecordByGlobalId("BPM-1784126214000")).thenReturn(row);

        SignatureGovernanceRecordServiceImpl service = new SignatureGovernanceRecordServiceImpl(recordMapper);
        SignatureGovernanceRecordPdfArtifact artifact = service.exportRecordPdf("BPM-1784126214000");

        assertEquals("electronic-signature-BPM-1784126214000.pdf", artifact.fileName());
        assertEquals("application/pdf", artifact.contentType());
        assertTrue(new String(artifact.content(), 0, 5, StandardCharsets.UTF_8).startsWith("%PDF"));
        assertTrue(artifact.content().length > 1000);
        verify(recordMapper).selectSignatureRecordByGlobalId("BPM-1784126214000");
    }
}
