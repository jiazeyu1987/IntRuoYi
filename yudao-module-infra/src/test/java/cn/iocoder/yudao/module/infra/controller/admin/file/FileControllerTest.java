package cn.iocoder.yudao.module.infra.controller.admin.file;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasDirectoryTreeReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasDirectoryTreeRespVO;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.infra.service.file.NasDirectoryService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class FileControllerTest extends BaseMockitoUnitTest {

    @InjectMocks
    private FileController fileController;

    @Mock
    private FileService fileService;
    @Mock
    private NasDirectoryService nasDirectoryService;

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
}
