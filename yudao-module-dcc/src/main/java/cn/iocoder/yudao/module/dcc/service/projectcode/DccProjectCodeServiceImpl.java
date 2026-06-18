package cn.iocoder.yudao.module.dcc.service.projectcode;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeExportExcelVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeImportExcelVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeImportPreviewRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeImportRowRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodePageReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.projectcode.DccProjectCodeDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.projectcode.DccProjectCodeImportBatchDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.projectcode.DccProjectCodeImportRowDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.projectcode.DccProjectCodeImportBatchMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.projectcode.DccProjectCodeImportRowMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.projectcode.DccProjectCodeMapper;
import cn.iocoder.yudao.module.dcc.enums.DccProjectCodeImportActionConstants;
import cn.iocoder.yudao.module.dcc.enums.DccProjectCodeImportStatusConstants;
import cn.iocoder.yudao.module.dcc.enums.DccProjectCodeStatusConstants;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileQueryService;
import jakarta.annotation.Resource;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Validated
public class DccProjectCodeServiceImpl implements DccProjectCodeService {

    private static final List<String> EXPECTED_HEADERS = List.of(
            "文控", "项目名称", "项目代码", "类别", "委托生产",
            "项目组负责人", "项目工程师", "存放位置", "优先级");

    @Resource
    private DccProjectCodeMapper projectCodeMapper;
    @Resource
    private DccProjectCodeImportBatchMapper importBatchMapper;
    @Resource
    private DccProjectCodeImportRowMapper importRowMapper;
    @Resource
    private DccControlledFileQueryService controlledFileQueryService;

    @Override
    public PageResult<DccProjectCodeDO> getProjectCodePage(DccProjectCodePageReqVO reqVO) {
        return projectCodeMapper.selectPage(reqVO);
    }

    @Override
    public DccProjectCodeDO getProjectCode(Long id) {
        DccProjectCodeDO projectCode = projectCodeMapper.selectById(id);
        if (projectCode == null) {
            throw new IllegalStateException("DCC_PROJECT_CODE_NOT_FOUND: id=" + id);
        }
        return projectCode;
    }

    @Override
    public PageResult<DccControlledFileRespVO> getControlledFilePage(Long userId, Long id,
                                                                     DccProjectCodeControlledFilePageReqVO reqVO) {
        getProjectCode(id);
        DccControlledFilePageReqVO controlledFilePageReqVO = new DccControlledFilePageReqVO();
        controlledFilePageReqVO.setPageNo(reqVO.getPageNo());
        controlledFilePageReqVO.setPageSize(reqVO.getPageSize());
        controlledFilePageReqVO.setKeyword(reqVO.getKeyword());
        controlledFilePageReqVO.setStatus(reqVO.getStatus());
        controlledFilePageReqVO.setDccProjectCodeId(id);
        return controlledFileQueryService.getControlledFilePage(userId, controlledFilePageReqVO);
    }

    @Override
    public List<DccProjectCodeExportExcelVO> getExportList(DccProjectCodePageReqVO reqVO) {
        reqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        return projectCodeMapper.selectPage(reqVO).getList().stream()
                .map(DccProjectCodeExportExcelVO::from)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DccProjectCodeImportPreviewRespVO previewImport(MultipartFile file) throws Exception {
        List<DccProjectCodeImportExcelVO> rows = parseWorkbook(file);
        if (CollUtil.isEmpty(rows)) {
            throw new IllegalStateException("DCC_PROJECT_CODE_IMPORT_EMPTY: 项目代码导入文件不能为空");
        }

        List<DccProjectCodeDO> existingProjectCodes = projectCodeMapper.selectList();
        Map<ProjectCodeKey, DccProjectCodeDO> existingByKey = existingProjectCodes.stream()
                .collect(Collectors.toMap(item -> key(item.getProjectName(), item.getProjectCode()),
                        Function.identity(), (left, right) -> left, LinkedHashMap::new));
        Set<ProjectCodeKey> seenKeys = new LinkedHashSet<>();
        Set<ProjectCodeKey> validImportedKeys = new LinkedHashSet<>();
        List<DccProjectCodeImportRowDO> importRows = new ArrayList<>();

        for (int index = 0; index < rows.size(); index++) {
            int rowNo = index + 2;
            DccProjectCodeImportExcelVO row = rows.get(index);
            ImportRowDraft draft = normalizeImportRow(row);
            String failure = validateImportRow(draft, seenKeys);
            DccProjectCodeDO existing = failure == null ? existingByKey.get(key(draft.projectName(), draft.projectCode())) : null;
            String action = resolveImportAction(draft, existing, failure);
            if (failure == null) {
                validImportedKeys.add(key(draft.projectName(), draft.projectCode()));
            }
            importRows.add(toImportRow(rowNo, draft, existing, action, failure));
        }

        for (DccProjectCodeDO existing : existingProjectCodes) {
            ProjectCodeKey existingKey = key(existing.getProjectName(), existing.getProjectCode());
            if (!validImportedKeys.contains(existingKey)
                    && DccProjectCodeStatusConstants.ENABLE.equals(existing.getStatus())) {
                importRows.add(DccProjectCodeImportRowDO.builder()
                        .rowNo(rows.size() + importRows.size() + 2)
                        .docControlNo(existing.getDocControlNo())
                        .projectName(existing.getProjectName())
                        .projectCode(existing.getProjectCode())
                        .category(existing.getCategory())
                        .commissionedProduction(existing.getCommissionedProduction())
                        .projectLeader(existing.getProjectLeader())
                        .projectEngineer(existing.getProjectEngineer())
                        .storageLocation(existing.getStorageLocation())
                        .priority(existing.getPriority())
                        .currentStatus(existing.getStatus())
                        .importAction(DccProjectCodeImportActionConstants.DISABLE)
                        .build());
            }
        }

        ImportSummary summary = summarize(importRows);
        DccProjectCodeImportBatchDO batch = DccProjectCodeImportBatchDO.builder()
                .status(summary.failureCount() > 0
                        ? DccProjectCodeImportStatusConstants.FAILED
                        : DccProjectCodeImportStatusConstants.PREVIEWED)
                .totalCount(summary.totalCount())
                .createCount(summary.createCount())
                .updateCount(summary.updateCount())
                .disableCount(summary.disableCount())
                .unchangedCount(summary.unchangedCount())
                .failureCount(summary.failureCount())
                .build();
        importBatchMapper.insert(batch);
        importRows.forEach(row -> row.setBatchId(batch.getId()));
        importRowMapper.insertBatch(importRows);
        return toPreviewResp(batch, importRows);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DccProjectCodeImportPreviewRespVO confirmImport(Long batchId) {
        DccProjectCodeImportBatchDO batch = importBatchMapper.selectById(batchId);
        if (batch == null) {
            throw new IllegalStateException("DCC_PROJECT_CODE_IMPORT_BATCH_NOT_FOUND: batchId=" + batchId);
        }
        if (!DccProjectCodeImportStatusConstants.PREVIEWED.equals(batch.getStatus())) {
            throw new IllegalStateException("DCC_PROJECT_CODE_IMPORT_BATCH_NOT_CONFIRMABLE: status=" + batch.getStatus());
        }
        List<DccProjectCodeImportRowDO> rows = importRowMapper.selectListByBatchId(batchId);
        if (rows.stream().anyMatch(row -> row.getFailureReason() != null)) {
            throw new IllegalStateException("DCC_PROJECT_CODE_IMPORT_HAS_FAILURES: 请重新预览并修正失败行");
        }
        for (DccProjectCodeImportRowDO row : rows) {
            applyImportRow(batchId, row);
        }
        batch.setStatus(DccProjectCodeImportStatusConstants.CONFIRMED);
        batch.setConfirmedAt(LocalDateTime.now());
        importBatchMapper.updateById(batch);
        return toPreviewResp(batch, rows);
    }

    private List<DccProjectCodeImportExcelVO> parseWorkbook(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalStateException("DCC_PROJECT_CODE_IMPORT_EMPTY: 项目代码导入文件不能为空");
        }
        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(inputStream)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new IllegalStateException("DCC_PROJECT_CODE_IMPORT_EMPTY: 项目代码导入文件不能为空");
            }
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            validateHeader(sheet.getRow(0), formatter);

            List<DccProjectCodeImportExcelVO> rows = new ArrayList<>();
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (isEmptyRow(row, formatter)) {
                    continue;
                }
                rows.add(DccProjectCodeImportExcelVO.builder()
                        .docControlNo(readCell(row, 0, formatter))
                        .projectName(readCell(row, 1, formatter))
                        .projectCode(readCell(row, 2, formatter))
                        .category(readCell(row, 3, formatter))
                        .commissionedProduction(readCell(row, 4, formatter))
                        .projectLeader(readCell(row, 5, formatter))
                        .projectEngineer(readCell(row, 6, formatter))
                        .storageLocation(readCell(row, 7, formatter))
                        .priority(readCell(row, 8, formatter))
                        .build());
            }
            return rows;
        }
    }

    private void validateHeader(Row headerRow, DataFormatter formatter) {
        if (headerRow == null) {
            throw new IllegalStateException("DCC_PROJECT_CODE_IMPORT_HEADER_INVALID: 缺少表头行");
        }
        List<String> actualHeaders = new ArrayList<>();
        for (int columnIndex = 0; columnIndex < EXPECTED_HEADERS.size(); columnIndex++) {
            actualHeaders.add(readCell(headerRow, columnIndex, formatter));
        }
        for (int columnIndex = EXPECTED_HEADERS.size(); columnIndex < headerRow.getLastCellNum(); columnIndex++) {
            String value = readCell(headerRow, columnIndex, formatter);
            if (StrUtil.isNotBlank(value)) {
                actualHeaders.add(value);
            }
        }
        if (!EXPECTED_HEADERS.equals(actualHeaders)) {
            throw new IllegalStateException("DCC_PROJECT_CODE_IMPORT_HEADER_INVALID: 期望表头="
                    + EXPECTED_HEADERS + "，实际表头=" + actualHeaders);
        }
    }

    private boolean isEmptyRow(Row row, DataFormatter formatter) {
        if (row == null) {
            return true;
        }
        for (int columnIndex = 0; columnIndex < EXPECTED_HEADERS.size(); columnIndex++) {
            if (StrUtil.isNotBlank(readCell(row, columnIndex, formatter))) {
                return false;
            }
        }
        return true;
    }

    private String readCell(Row row, int columnIndex, DataFormatter formatter) {
        if (row == null) {
            return "";
        }
        Cell cell = row.getCell(columnIndex, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        return cell == null ? "" : formatter.formatCellValue(cell);
    }

    private ImportRowDraft normalizeImportRow(DccProjectCodeImportExcelVO row) {
        return new ImportRowDraft(
                blankToNull(row.getDocControlNo()),
                row.getProjectName(),
                StrUtil.isBlank(row.getProjectCode()) ? "" : row.getProjectCode(),
                blankToNull(row.getCategory()),
                blankToNull(row.getCommissionedProduction()),
                blankToNull(row.getProjectLeader()),
                blankToNull(row.getProjectEngineer()),
                blankToNull(row.getStorageLocation()),
                blankToNull(row.getPriority()));
    }

    private String validateImportRow(ImportRowDraft draft, Set<ProjectCodeKey> seenKeys) {
        if (StrUtil.isBlank(draft.projectName())) {
            return "项目名称不能为空";
        }
        ProjectCodeKey key = key(draft.projectName(), draft.projectCode());
        if (!seenKeys.add(key)) {
            return "项目名称+项目代码在 Excel 中重复";
        }
        return null;
    }

    private String resolveImportAction(ImportRowDraft draft, DccProjectCodeDO existing, String failure) {
        if (failure != null) {
            return DccProjectCodeImportActionConstants.INVALID;
        }
        if (existing == null) {
            return DccProjectCodeImportActionConstants.CREATE;
        }
        if (Objects.equals(existing.getDocControlNo(), draft.docControlNo())
                && Objects.equals(existing.getCategory(), draft.category())
                && Objects.equals(existing.getCommissionedProduction(), draft.commissionedProduction())
                && Objects.equals(existing.getProjectLeader(), draft.projectLeader())
                && Objects.equals(existing.getProjectEngineer(), draft.projectEngineer())
                && Objects.equals(existing.getStorageLocation(), draft.storageLocation())
                && Objects.equals(existing.getPriority(), draft.priority())
                && DccProjectCodeStatusConstants.ENABLE.equals(existing.getStatus())) {
            return DccProjectCodeImportActionConstants.UNCHANGED;
        }
        return DccProjectCodeImportActionConstants.UPDATE;
    }

    private DccProjectCodeImportRowDO toImportRow(int rowNo, ImportRowDraft draft, DccProjectCodeDO existing,
                                                 String action, String failure) {
        return DccProjectCodeImportRowDO.builder()
                .rowNo(rowNo)
                .docControlNo(draft.docControlNo())
                .projectName(draft.projectName())
                .projectCode(draft.projectCode())
                .category(draft.category())
                .commissionedProduction(draft.commissionedProduction())
                .projectLeader(draft.projectLeader())
                .projectEngineer(draft.projectEngineer())
                .storageLocation(draft.storageLocation())
                .priority(draft.priority())
                .currentStatus(existing == null ? null : existing.getStatus())
                .importAction(action)
                .failureReason(failure)
                .build();
    }

    private void applyImportRow(Long batchId, DccProjectCodeImportRowDO row) {
        switch (row.getImportAction()) {
            case DccProjectCodeImportActionConstants.CREATE -> projectCodeMapper.insert(DccProjectCodeDO.builder()
                    .docControlNo(row.getDocControlNo())
                    .projectName(row.getProjectName())
                    .projectCode(row.getProjectCode())
                    .category(row.getCategory())
                    .commissionedProduction(row.getCommissionedProduction())
                    .projectLeader(row.getProjectLeader())
                    .projectEngineer(row.getProjectEngineer())
                    .storageLocation(row.getStorageLocation())
                    .priority(row.getPriority())
                    .status(DccProjectCodeStatusConstants.ENABLE)
                    .lastImportBatchId(batchId)
                    .build());
            case DccProjectCodeImportActionConstants.UPDATE -> {
                DccProjectCodeDO existing = requireProjectCode(row.getProjectName(), row.getProjectCode());
                projectCodeMapper.updateById(DccProjectCodeDO.builder()
                        .id(existing.getId())
                        .docControlNo(row.getDocControlNo())
                        .projectName(row.getProjectName())
                        .projectCode(row.getProjectCode())
                        .category(row.getCategory())
                        .commissionedProduction(row.getCommissionedProduction())
                        .projectLeader(row.getProjectLeader())
                        .projectEngineer(row.getProjectEngineer())
                        .storageLocation(row.getStorageLocation())
                        .priority(row.getPriority())
                        .status(DccProjectCodeStatusConstants.ENABLE)
                        .lastImportBatchId(batchId)
                        .build());
            }
            case DccProjectCodeImportActionConstants.DISABLE -> {
                DccProjectCodeDO existing = requireProjectCode(row.getProjectName(), row.getProjectCode());
                projectCodeMapper.updateById(DccProjectCodeDO.builder()
                        .id(existing.getId())
                        .status(DccProjectCodeStatusConstants.DISABLE)
                        .lastImportBatchId(batchId)
                        .build());
            }
            case DccProjectCodeImportActionConstants.UNCHANGED -> {
            }
            default -> throw new IllegalStateException("DCC_PROJECT_CODE_IMPORT_ACTION_INVALID: " + row.getImportAction());
        }
    }

    private DccProjectCodeDO requireProjectCode(String projectName, String projectCode) {
        DccProjectCodeDO existing = projectCodeMapper.selectByProjectNameAndProjectCode(projectName, projectCode);
        if (existing == null) {
            throw new IllegalStateException("DCC_PROJECT_CODE_NOT_FOUND: projectName=" + projectName
                    + ", projectCode=" + projectCode);
        }
        return existing;
    }

    private ImportSummary summarize(List<DccProjectCodeImportRowDO> rows) {
        int createCount = countAction(rows, DccProjectCodeImportActionConstants.CREATE);
        int updateCount = countAction(rows, DccProjectCodeImportActionConstants.UPDATE);
        int disableCount = countAction(rows, DccProjectCodeImportActionConstants.DISABLE);
        int unchangedCount = countAction(rows, DccProjectCodeImportActionConstants.UNCHANGED);
        int failureCount = countAction(rows, DccProjectCodeImportActionConstants.INVALID);
        return new ImportSummary(rows.size(), createCount, updateCount, disableCount, unchangedCount, failureCount);
    }

    private int countAction(List<DccProjectCodeImportRowDO> rows, String action) {
        return (int) rows.stream().filter(row -> action.equals(row.getImportAction())).count();
    }

    private DccProjectCodeImportPreviewRespVO toPreviewResp(DccProjectCodeImportBatchDO batch,
                                                           List<DccProjectCodeImportRowDO> rows) {
        return DccProjectCodeImportPreviewRespVO.builder()
                .batchId(batch.getId())
                .status(batch.getStatus())
                .totalCount(batch.getTotalCount())
                .createCount(batch.getCreateCount())
                .updateCount(batch.getUpdateCount())
                .disableCount(batch.getDisableCount())
                .unchangedCount(batch.getUnchangedCount())
                .failureCount(batch.getFailureCount())
                .rows(rows.stream().map(this::toImportRowResp).toList())
                .build();
    }

    private DccProjectCodeImportRowRespVO toImportRowResp(DccProjectCodeImportRowDO row) {
        return DccProjectCodeImportRowRespVO.builder()
                .rowNo(row.getRowNo())
                .docControlNo(row.getDocControlNo())
                .projectName(row.getProjectName())
                .projectCode(row.getProjectCode())
                .category(row.getCategory())
                .commissionedProduction(row.getCommissionedProduction())
                .projectLeader(row.getProjectLeader())
                .projectEngineer(row.getProjectEngineer())
                .storageLocation(row.getStorageLocation())
                .priority(row.getPriority())
                .currentStatus(row.getCurrentStatus())
                .importAction(row.getImportAction())
                .failureReason(row.getFailureReason())
                .build();
    }

    private String blankToNull(String value) {
        return StrUtil.isBlank(value) ? null : value;
    }

    private ProjectCodeKey key(String projectName, String projectCode) {
        return new ProjectCodeKey(projectName, StrUtil.nullToEmpty(projectCode));
    }

    private record ProjectCodeKey(String projectName, String projectCode) {
    }

    private record ImportRowDraft(String docControlNo, String projectName, String projectCode, String category,
                                  String commissionedProduction, String projectLeader, String projectEngineer,
                                  String storageLocation, String priority) {
    }

    private record ImportSummary(int totalCount, int createCount, int updateCount, int disableCount,
                                 int unchangedCount, int failureCount) {
    }
}
