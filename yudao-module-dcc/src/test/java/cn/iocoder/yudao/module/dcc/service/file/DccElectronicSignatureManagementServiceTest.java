package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.vo.DccElectronicSignaturePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.vo.DccElectronicSignatureRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileSignatureDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileSignatureMapper;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class DccElectronicSignatureManagementServiceTest extends BaseMockitoUnitTest {

    @Mock
    private DccControlledFileSignatureMapper signatureMapper;
    @Mock
    private DccControlledFileMapper controlledFileMapper;
    @Mock
    private AdminUserService adminUserService;

    @InjectMocks
    private DccElectronicSignatureManagementServiceImpl service;

    @Test
    void getSignaturePage_enrichesControlledFileAndActorMetadata() {
        DccElectronicSignaturePageReqVO reqVO = new DccElectronicSignaturePageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);
        DccControlledFileSignatureDO signature = DccControlledFileSignatureDO.builder()
                .id(1L)
                .controlledFileId(900L)
                .taskId("task-1")
                .actorId(99L)
                .actionType("APPROVE")
                .signatureMode("PASSWORD")
                .comment("looks good")
                .signedAt(LocalDateTime.of(2026, 5, 16, 19, 50, 0))
                .build();
        when(signatureMapper.selectPage(any(DccElectronicSignaturePageReqVO.class)))
                .thenReturn(new PageResult<>(List.of(signature), 1L));
        when(controlledFileMapper.selectBatchIds(Set.of(900L))).thenReturn(List.of(
                DccControlledFileDO.builder()
                        .id(900L)
                        .title("受控文件A")
                        .fileNumber("DCC-001")
                        .status("PENDING_MATRIX_REVIEW")
                        .build()));
        when(adminUserService.getUserList(Set.of(99L))).thenReturn(List.of(
                AdminUserDO.builder()
                        .id(99L)
                        .username("auditor")
                        .nickname("审核员")
                        .build()));

        PageResult<DccElectronicSignatureRespVO> result = service.getSignaturePage(reqVO);

        assertEquals(1L, result.getTotal());
        assertEquals("受控文件A", result.getList().get(0).getControlledFileTitle());
        assertEquals("DCC-001", result.getList().get(0).getControlledFileNumber());
        assertEquals("auditor", result.getList().get(0).getActorUsername());
        assertEquals("审核员", result.getList().get(0).getActorNickname());
    }
}
