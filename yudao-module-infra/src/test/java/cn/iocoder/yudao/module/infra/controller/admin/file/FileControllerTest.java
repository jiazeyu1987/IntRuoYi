package cn.iocoder.yudao.module.infra.controller.admin.file;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileUploadReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasConfigRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasConfigSaveReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasConfigTestRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasListRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasDirectoryTreeReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasDirectoryTreeRespVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.infra.service.file.NasConnectionConfig;
import cn.iocoder.yudao.module.infra.service.file.NasBrowserService;
import cn.iocoder.yudao.module.infra.service.file.NasDirectoryService;
import cn.iocoder.yudao.module.infra.service.file.NasSettingsService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FileControllerTest extends BaseMockitoUnitTest {

    @InjectMocks
    private FileController fileController;

    @Mock
    private FileService fileService;
    @Mock
    private NasBrowserService nasBrowserService;
    @Mock
    private NasDirectoryService nasDirectoryService;
    @Mock
    private NasSettingsService nasSettingsService;

    @Test
    void testGetNasDirectoryTree() {
        FileNasDirectoryTreeReqVO reqVO = new FileNasDirectoryTreeReqVO();
        reqVO.setPath("\\\\nas\\share\\quality");
        FileNasDirectoryTreeRespVO respVO = new FileNasDirectoryTreeRespVO()
                .setRootPath("\\\\nas\\share\\quality")
                .setRootName("quality")
                .setDirectoryCount(2)
                .setChildren(List.of(
                        new FileNasDirectoryTreeRespVO.Node()
                                .setName("SOP")
                                .setPath("\\\\nas\\share\\quality\\SOP")
                                .setChildren(List.of())
                ));
        when(nasDirectoryService.getNasDirectoryTree(eq(reqVO.getPath()))).thenReturn(respVO);

        CommonResult<FileNasDirectoryTreeRespVO> result = fileController.getNasDirectoryTree(reqVO);

        assertEquals(0, result.getCode());
        assertEquals(respVO, result.getData());
    }

    @Test
    void testListNasFiles() {
        FileNasListRespVO respVO = new FileNasListRespVO()
                .setCurrentPath("QMS")
                .setParentPath("")
                .setRootPath("\\\\172.30.30.4\\it共享")
                .setItems(List.of(
                        new FileNasListRespVO.Item()
                                .setName("1.QMS documents")
                                .setPath("QMS/1.QMS documents")
                                .setDir(true)
                                .setSize(0L)
                                .setModifiedAt(1L)
                ));
        when(nasBrowserService.listFiles(eq("QMS"))).thenReturn(respVO);

        CommonResult<FileNasListRespVO> result = fileController.listNasFiles("QMS");

        assertEquals(0, result.getCode());
        assertEquals(respVO, result.getData());
    }

    @Test
    void testGetNasTree() {
        FileNasDirectoryTreeRespVO respVO = new FileNasDirectoryTreeRespVO()
                .setRootName("it共享")
                .setRootPath("\\\\172.30.30.4\\it共享")
                .setDirectoryCount(3)
                .setChildren(List.of(
                        new FileNasDirectoryTreeRespVO.Node()
                                .setName("1.QMS documents")
                                .setPath("1.QMS documents")
                                .setChildren(List.of(
                                        new FileNasDirectoryTreeRespVO.Node()
                                                .setName("child")
                                                .setPath("1.QMS documents/child")
                                                .setChildren(List.of())
                                ))
                ))
                .setSkipped(List.of(
                        new FileNasDirectoryTreeRespVO.SkippedNode()
                                .setPath("#recycle")
                                .setReason("access_denied")
                ));
        when(nasBrowserService.getDirectoryTree()).thenReturn(respVO);

        CommonResult<FileNasDirectoryTreeRespVO> result = fileController.getNasTree();

        assertEquals(0, result.getCode());
        assertEquals(respVO, result.getData());
    }

    @Test
    void testGetNasConfig() {
        FileNasConfigRespVO respVO = new FileNasConfigRespVO()
                .setServer("172.30.30.4")
                .setShare("it共享")
                .setUsername("ceshi")
                .setPassword("Kdlyx123");
        when(nasSettingsService.getNasConfig()).thenReturn(respVO);

        CommonResult<FileNasConfigRespVO> result = fileController.getNasConfig();

        assertEquals(0, result.getCode());
        assertEquals(respVO, result.getData());
    }

    @Test
    void testSaveNasConfig() {
        FileNasConfigSaveReqVO reqVO = new FileNasConfigSaveReqVO();
        reqVO.setServer("172.30.30.4");
        reqVO.setShare("it共享");
        reqVO.setUsername("ceshi");
        reqVO.setPassword("Kdlyx123");

        CommonResult<Boolean> result = fileController.saveNasConfig(reqVO);

        verify(nasSettingsService).saveNasConfig(eq(reqVO));
        assertEquals(Boolean.TRUE, result.getData());
    }

    @Test
    void testTestNasConfig() {
        FileNasConfigSaveReqVO reqVO = new FileNasConfigSaveReqVO();
        reqVO.setServer("172.30.30.4");
        reqVO.setShare("it共享");
        reqVO.setUsername("ceshi");
        reqVO.setPassword("Kdlyx123");
        NasConnectionConfig config = new NasConnectionConfig("172.30.30.4", "it共享", "ceshi", "Kdlyx123");
        FileNasConfigTestRespVO respVO = new FileNasConfigTestRespVO()
                .setRootPath("\\\\172.30.30.4\\it共享")
                .setItemCount(3)
                .setMessage("NAS 连接成功");
        when(nasSettingsService.toConnectionConfig(eq(reqVO))).thenReturn(config);
        when(nasBrowserService.testConnection(eq(config))).thenReturn(respVO);

        CommonResult<FileNasConfigTestRespVO> result = fileController.testNasConfig(reqVO);

        assertEquals(0, result.getCode());
        assertEquals(respVO, result.getData());
    }

    @Test
    void uploadFileShouldReturnAdminProxyUrlInsteadOfStorageDirectUrl() throws Exception {
        FileUploadReqVO reqVO = new FileUploadReqVO();
        reqVO.setFile(new MockMultipartFile("file", "company cover.png", "image/png", "png".getBytes()));
        reqVO.setDirectory("showroom/company");
        when(fileService.createFileAndReturnId(eq("png".getBytes()), eq("company cover.png"),
                eq("showroom/company"), eq("image/png"))).thenReturn(88L);
        when(fileService.getFile(eq(88L))).thenReturn(FileDO.builder()
                .id(88L)
                .configId(28L)
                .path("showroom/company/20260521/company cover.png")
                .url("http://127.0.0.1:9000/yudao/showroom/company/20260521/company cover.png")
                .type("image/png")
                .build());

        CommonResult<String> result = fileController.uploadFile(reqVO);

        assertEquals(0, result.getCode());
        assertEquals("/admin-api/infra/file/28/get/showroom/company/20260521/company%20cover.png",
                result.getData());
        assertTrue(result.getData().startsWith("/admin-api/infra/file/28/get/"));
    }
}
