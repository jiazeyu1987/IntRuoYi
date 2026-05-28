package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties;
import cn.iocoder.yudao.module.infra.service.file.NasBrowserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class RuntimeControlSpringWiringTest {

    @TempDir
    private Path tempDir;

    @Test
    void runtimeBackupServicesShouldUseExplicitSpringConstructors() {
        RuntimeControlProperties properties = RuntimeControlProperties.createDefaultForTests(tempDir);
        properties.getBackupOps().setNasBackupPointsRoot("nas-backup-points");

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(RuntimeControlProperties.class, () -> properties);
            context.registerBean(NasBrowserService.class, () -> new RuntimeControlNasBrowserServiceStub(tempDir));
            context.register(RuntimeBackupNasRepository.class,
                    RuntimeBackupDrillServiceImpl.class,
                    RuntimeOpsCandidateServiceImpl.class);

            context.refresh();

            assertNotNull(context.getBean(RuntimeBackupDrillService.class));
            assertNotNull(context.getBean(RuntimeOpsCandidateService.class));
        }
    }
}
