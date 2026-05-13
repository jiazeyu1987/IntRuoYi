package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileUploadReqVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

class DccControlledFileUploadApiTest extends BaseMockitoUnitTest {

    @Mock
    private FileService fileService;
    @Mock
    private FileMapper fileMapper;

    @InjectMocks
    private DccControlledFileUploadServiceImpl uploadService;

    @Test
    void uploadOriginalFile_success() throws Exception {
        FileUploadReqVO reqVO = new FileUploadReqVO();
        reqVO.setFile(new MockMultipartFile("file", "sample.pdf", "application/pdf", "pdf".getBytes()));
        when(fileService.createFile(eq("pdf".getBytes()), eq("sample.pdf"), eq("dcc/original"), eq("application/pdf")))
                .thenReturn("http://test.yudao.iocoder.cn/dcc/original/sample.pdf");
        doReturn(FileDO.builder().id(100L).name("sample.pdf").url("http://test.yudao.iocoder.cn/dcc/original/sample.pdf").build())
                .when(fileMapper).selectFirstOne(org.mockito.ArgumentMatchers.<SFunction<FileDO, ?>>any(),
                        eq("http://test.yudao.iocoder.cn/dcc/original/sample.pdf"));

        DccControlledFileUploadRespVO respVO = uploadService.uploadOriginalFile(reqVO);

        assertEquals(100L, respVO.getFileId());
        assertEquals("sample.pdf", respVO.getFileName());
    }

    @Test
    void uploadOriginalFile_fileRecordMissing_throws() {
        FileUploadReqVO reqVO = new FileUploadReqVO();
        reqVO.setFile(new MockMultipartFile("file", "sample.pdf", "application/pdf", "pdf".getBytes()));
        when(fileService.createFile(eq("pdf".getBytes()), eq("sample.pdf"), eq("dcc/original"), eq("application/pdf")))
                .thenReturn("http://test.yudao.iocoder.cn/dcc/original/sample.pdf");
        doReturn(null).when(fileMapper).selectFirstOne(org.mockito.ArgumentMatchers.<SFunction<FileDO, ?>>any(),
                eq("http://test.yudao.iocoder.cn/dcc/original/sample.pdf"));

        assertThrows(Exception.class, () -> uploadService.uploadOriginalFile(reqVO));
    }
}
