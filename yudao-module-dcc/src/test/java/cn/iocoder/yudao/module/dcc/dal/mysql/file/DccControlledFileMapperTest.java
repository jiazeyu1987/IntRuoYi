package cn.iocoder.yudao.module.dcc.dal.mysql.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileRouteSnapshotDO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class DccControlledFileMapperTest extends BaseDbUnitTest {

    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private DccControlledFileRouteSnapshotMapper routeSnapshotMapper;

    @Test
    void insert_assignsIdForControlledFileAndSnapshot() {
        DccControlledFileDO file = DccControlledFileDO.builder()
                .categoryId(10L)
                .directoryId(20L)
                .originalFileId(30L)
                .title("SOP-001")
                .versionNo("V1.0")
                .effectiveDate(LocalDate.of(2026, 5, 13))
                .remark("mapper-id-check")
                .status("APPROVING")
                .requesterId(99L)
                .processDefinitionKey("dcc-controlled-file-approval")
                .build();

        controlledFileMapper.insert(file);
        assertNotNull(file.getId());

        DccControlledFileRouteSnapshotDO snapshot = DccControlledFileRouteSnapshotDO.builder()
                .controlledFileId(file.getId())
                .routeVersionNo(1)
                .stageNo(1)
                .candidateSourceType("POSITION")
                .candidateSourceId(50L)
                .resolvedUserIds("200")
                .approveMethod("ALL")
                .approveRatio(100)
                .build();

        routeSnapshotMapper.insert(snapshot);
        assertNotNull(snapshot.getId());
    }
}
