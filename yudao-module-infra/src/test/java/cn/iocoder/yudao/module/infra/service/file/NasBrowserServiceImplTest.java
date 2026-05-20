package cn.iocoder.yudao.module.infra.service.file;

import cn.iocoder.yudao.framework.test.core.util.AssertUtils;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasListRespVO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.FILE_NAS_AUTH_FAILED;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.FILE_NAS_PATH_NOT_EXISTS;
import static org.junit.jupiter.api.Assertions.assertEquals;

class NasBrowserServiceImplTest {

    @Test
    void testListFiles_rootSuccess() {
        NasBrowserServiceImpl service = new NasBrowserServiceImpl(
                new NasBrowserServiceImpl.NasConfig("172.30.30.4", "it共享", "ceshi", "Kdlyx123"),
                config -> new FakeNasSession(List.of(
                        new FileNasListRespVO.Item().setName("b.txt").setPath("b.txt").setDir(false).setSize(8L).setModifiedAt(2L),
                        new FileNasListRespVO.Item().setName("A").setPath("A").setDir(true).setSize(0L).setModifiedAt(1L)
                ))
        );

        FileNasListRespVO result = service.listFiles("");

        assertEquals("", result.getCurrentPath());
        assertEquals(null, result.getParentPath());
        assertEquals("\\\\172.30.30.4\\it共享", result.getRootPath());
        assertEquals(List.of("A", "b.txt"), result.getItems().stream().map(FileNasListRespVO.Item::getName).toList());
        assertEquals(List.of(true, false), result.getItems().stream().map(FileNasListRespVO.Item::getDir).toList());
    }

    @Test
    void testListFiles_subDirectoryNormalizesPath() {
        final String[] captured = new String[1];
        NasBrowserServiceImpl service = new NasBrowserServiceImpl(
                new NasBrowserServiceImpl.NasConfig("172.30.30.4", "it共享", "ceshi", "Kdlyx123"),
                config -> new NasBrowserServiceImpl.NasSession() {
                    @Override
                    public List<FileNasListRespVO.Item> list(String normalizedRelativePath) {
                        captured[0] = normalizedRelativePath;
                        return List.of();
                    }

                    @Override
                    public void close() {
                    }
                }
        );

        FileNasListRespVO result = service.listFiles("\\QMS\\.\\1.QMS documents\\..\\2.DHF\\");

        assertEquals("QMS/2.DHF", captured[0]);
        assertEquals("QMS/2.DHF", result.getCurrentPath());
        assertEquals("QMS", result.getParentPath());
    }

    @Test
    void testListFiles_authFailed() {
        NasBrowserServiceImpl service = new NasBrowserServiceImpl(
                new NasBrowserServiceImpl.NasConfig("172.30.30.4", "it共享", "ceshi", "Kdlyx123"),
                config -> {
                    throw NasBrowserServiceImpl.NasBrowserException.authFailed(new RuntimeException("auth"));
                }
        );

        AssertUtils.assertServiceException(() -> service.listFiles(""), FILE_NAS_AUTH_FAILED);
    }

    @Test
    void testListFiles_pathNotExists() {
        NasBrowserServiceImpl service = new NasBrowserServiceImpl(
                new NasBrowserServiceImpl.NasConfig("172.30.30.4", "it共享", "ceshi", "Kdlyx123"),
                config -> {
                    throw NasBrowserServiceImpl.NasBrowserException.pathNotExists("missing", new RuntimeException("missing"));
                }
        );

        AssertUtils.assertServiceException(() -> service.listFiles("missing"), FILE_NAS_PATH_NOT_EXISTS, "missing");
    }

    private record FakeNasSession(List<FileNasListRespVO.Item> items) implements NasBrowserServiceImpl.NasSession {
        @Override
        public List<FileNasListRespVO.Item> list(String normalizedRelativePath) {
            return items;
        }

        @Override
        public void close() {
        }
    }
}
