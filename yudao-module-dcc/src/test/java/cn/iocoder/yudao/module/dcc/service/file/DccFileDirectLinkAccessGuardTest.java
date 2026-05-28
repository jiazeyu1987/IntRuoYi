package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.service.file.access.FileDirectLinkAccessGuard;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccFileDirectLinkAccessGuardTest extends BaseMockitoUnitTest {

    @Mock
    private DccControlledFileQueryService controlledFileQueryService;

    @InjectMocks
    private DccFileDirectLinkAccessGuard guard;

    @Test
    void assertAllowed_whenScopeControlled_blocksByBusinessReferenceNotPathPrefix() {
        FileDO file = FileDO.builder()
                .id(700L)
                .configId(10L)
                .path("ordinary-looking/path/spec.pdf")
                .build();
        when(controlledFileQueryService.identifyControlledFileScope(700L))
                .thenReturn(new DccControlledFileScope(700L, List.of(
                        new DccControlledFileArtifactReference(900L, DccControlledFileArtifactRole.PUBLISHED))));

        assertThrows(FileDirectLinkAccessGuard.ControlledFileDirectLinkBlockedException.class,
                () -> guard.assertAllowed(file));
        verify(controlledFileQueryService).identifyControlledFileScope(700L);
    }

    @Test
    void assertAllowed_whenScopeNotControlled_allowsOrdinaryFile() {
        FileDO file = FileDO.builder()
                .id(701L)
                .configId(10L)
                .path("INT/RE/not-controlled-by-business-reference.pdf")
                .build();
        when(controlledFileQueryService.identifyControlledFileScope(701L))
                .thenReturn(new DccControlledFileScope(701L, List.of()));

        guard.assertAllowed(file);

        verify(controlledFileQueryService).identifyControlledFileScope(701L);
    }
}
