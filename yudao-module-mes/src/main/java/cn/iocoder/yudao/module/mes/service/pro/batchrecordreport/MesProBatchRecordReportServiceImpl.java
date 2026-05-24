package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportDeleteAllRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@Validated
public class MesProBatchRecordReportServiceImpl implements MesProBatchRecordReportService {

    static final String FIXED_SAMPLE_KEY = "FIXED_DOC";
    static final int EXPECTED_ROUTE_REPORT_COUNT = 15;
    static final int JIMU_REPORT_NAME_MAX_LENGTH = 50;

    @Resource
    private MesProBatchRecordDocParser docParser;
    @Resource
    private MesProBatchRecordImageParser imageParser;
    @Resource
    private MesProBatchRecordReportMapper reportMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesProBatchRecordJimuReportGateway jimuReportGateway;
    @Autowired(required = false)
    private List<MesProBatchRecordRouteRecognizer> routeRecognizers = List.of();

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordImportResult importPilotDoc(MultipartFile file) {
        validatePilotDoc(file);
        byte[] bytes = getBytes(file);
        List<MesProBatchRecordParsedTable> parsedTables = docParser.parse(bytes);
        if (parsedTables.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_TABLE_COUNT_INVALID,
                    parsedTables.size());
        }
        return saveGeneratedReports(parsedTables, normalizeFileName(file.getOriginalFilename()), sha256(bytes),
                scopeSampleKeyByTenant(MesProBatchRecordReportConstants.PILOT_SAMPLE_KEY),
                MesProBatchRecordRecognitionRouteKeys.LEGACY, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordImportResult importImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_EMPTY);
        }
        validateImageFile(file);
        byte[] bytes = getBytes(file);
        String sourceFileName = normalizeFileName(file.getOriginalFilename());
        String sha256 = sha256(bytes);
        List<MesProBatchRecordParsedTable> parsedTables = imageParser.parse(sourceFileName, bytes);
        if (parsedTables.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID);
        }
        return saveGeneratedReports(parsedTables, sourceFileName, sha256, scopeSampleKeyByTenant(buildImageSampleKey(sha256)),
                MesProBatchRecordRecognitionRouteKeys.LEGACY, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordImportResult recognizeFixedRoute(String routeKey) {
        String normalizedRouteKey = MesProBatchRecordRecognitionRouteKeys.normalize(routeKey);
        if (!MesProBatchRecordRecognitionRouteKeys.isFixedRoute(normalizedRouteKey)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_ROUTE_INVALID, routeKey);
        }
        Path samplePath = Path.of(MesProBatchRecordReportConstants.FIXED_SAMPLE_PATH);
        if (!Files.exists(samplePath) || !Files.isRegularFile(samplePath)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FIXED_SAMPLE_MISSING,
                    MesProBatchRecordReportConstants.FIXED_SAMPLE_PATH);
        }
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(samplePath);
        } catch (Exception ex) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FIXED_SAMPLE_READ_FAILED,
                    ex.getMessage());
        }
        MesProBatchRecordRouteRecognizer recognizer = routeRecognizerMap().get(normalizedRouteKey);
        if (recognizer == null) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_ROUTE_RECOGNIZER_MISSING,
                    normalizedRouteKey);
        }
        List<MesProBatchRecordParsedTable> parsedTables = recognizer.recognize(
                samplePath, bytes, samplePath.getFileName().toString());
        if (parsedTables.size() != EXPECTED_ROUTE_REPORT_COUNT) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_ROUTE_RESULT_COUNT_INVALID,
                    normalizedRouteKey, parsedTables.size());
        }
        return saveGeneratedReports(parsedTables, samplePath.getFileName().toString(), sha256(bytes),
                scopeSampleKeyByTenant(FIXED_SAMPLE_KEY), normalizedRouteKey, false);
    }

    @Override
    public PageResult<MesProBatchRecordReportView> getGeneratedReportPage(BatchRecordReportPageReqVO pageReqVO) {
        List<MesProBatchRecordReportView> allReports = reportMapper.selectList()
                .stream()
                .map(this::toVisibleReportView)
                .filter(Objects::nonNull)
                .filter(report -> filterByRouteKey(report, pageReqVO.getRouteKey()))
                .filter(report -> filterByName(report, pageReqVO.getName()))
                .sorted(Comparator.comparing(MesProBatchRecordReportView::lastImportTime,
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(MesProBatchRecordReportView::sourceTableIndex))
                .toList();
        int fromIndex = Math.max((pageReqVO.getPageNo() - 1) * pageReqVO.getPageSize(), 0);
        int toIndex = Math.min(fromIndex + pageReqVO.getPageSize(), allReports.size());
        List<MesProBatchRecordReportView> pageList = fromIndex >= allReports.size()
                ? List.of()
                : allReports.subList(fromIndex, toIndex);
        return new PageResult<>(pageList, (long) allReports.size());
    }

    @Override
    public String getDesignerPath(String reportId) {
        requireMetadata(reportId);
        return jimuReportGateway.buildPreviewPath(reportId);
    }

    @Override
    public String getEditPath(String reportId) {
        requireMetadata(reportId);
        return jimuReportGateway.buildDesignerPath(reportId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void renameGeneratedReport(String reportId, String reportName) {
        MesProBatchRecordReportDO report = requireMetadata(reportId);
        String normalizedName = normalizeReportName(reportName);
        jimuReportGateway.renameReportName(report.getReportId(), normalizedName);
        report.setReportName(normalizedName);
        reportMapper.updateById(report);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteGeneratedReport(String reportId) {
        MesProBatchRecordReportDO report = requireMetadata(reportId);
        validateReportNotBound(report.getReportId());
        jimuReportGateway.deleteReport(report.getReportId());
        reportMapper.deleteHardByReportId(report.getReportId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchRecordReportDeleteAllRespVO deleteAllGeneratedReports() {
        String categoryId = jimuReportGateway.findElectronicBatchRecordCategoryId();
        if (StrUtil.isBlank(categoryId)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_CATEGORY_NOT_EXISTS);
        }
        int deletedReportCount = jimuReportGateway.deleteReportsByCategoryId(categoryId);
        return new BatchRecordReportDeleteAllRespVO()
                .setDeletedMetadataCount(0)
                .setDeletedReportCount(deletedReportCount);
    }

    private MesProBatchRecordImportResult saveGeneratedReports(List<MesProBatchRecordParsedTable> parsedTables,
                                                               String sourceFileName,
                                                               String sha256,
                                                               String sampleKey,
                                                               String routeKey,
                                                               boolean imageImport) {
        String normalizedRouteKey = MesProBatchRecordRecognitionRouteKeys.normalize(routeKey);
        String categoryId = jimuReportGateway.ensureElectronicBatchRecordCategoryId();
        LocalDateTime now = LocalDateTime.now();
        int createdCount = 0;
        int updatedCount = 0;
        List<MesProBatchRecordReportView> reports = new ArrayList<>();

        for (MesProBatchRecordParsedTable parsedTable : parsedTables) {
            String reportCode = imageImport
                    ? buildImageReportCode(sha256, normalizedRouteKey, parsedTable.getSourceTableIndex())
                    : buildPilotReportCode(normalizedRouteKey, parsedTable.getSourceTableIndex());
            String reportName = imageImport
                    ? buildImageReportName(normalizedRouteKey, sourceFileName, parsedTable)
                    : buildPilotReportName(normalizedRouteKey, parsedTable);
            MesProBatchRecordReportDO existing = reportMapper.selectBySampleKeyAndRouteKeyAndSourceTableIndex(
                    sampleKey, normalizedRouteKey, parsedTable.getSourceTableIndex());
            MesProBatchRecordGeneratedReport generatedReport = jimuReportGateway.saveOrUpdateReport(
                    MesProBatchRecordJimuReportSaveReq.builder()
                            .existingReportId(existing == null ? null : existing.getReportId())
                            .categoryId(categoryId)
                            .reportCode(reportCode)
                            .reportName(reportName)
                            .parsedTable(parsedTable)
                            .build());
            if (existing == null) {
                MesProBatchRecordReportDO created = new MesProBatchRecordReportDO();
                created.setSampleKey(sampleKey);
                created.setRouteKey(normalizedRouteKey);
                created.setSourceFileName(sourceFileName);
                created.setSourceFileSha256(sha256);
                created.setSourceTableIndex(parsedTable.getSourceTableIndex());
                created.setTableTitle(parsedTable.getTableTitle());
                created.setReportId(generatedReport.reportId());
                created.setReportCode(generatedReport.reportCode());
                created.setReportName(generatedReport.reportName());
                created.setReportCategoryId(categoryId);
                created.setLastImportTime(now);
                reportMapper.insert(created);
                createdCount++;
            } else {
                existing.setRouteKey(normalizedRouteKey);
                existing.setSourceFileName(sourceFileName);
                existing.setSourceFileSha256(sha256);
                existing.setTableTitle(parsedTable.getTableTitle());
                existing.setReportId(generatedReport.reportId());
                existing.setReportCode(generatedReport.reportCode());
                existing.setReportName(generatedReport.reportName());
                existing.setReportCategoryId(categoryId);
                existing.setLastImportTime(now);
                reportMapper.updateById(existing);
                updatedCount++;
            }
            reports.add(MesProBatchRecordReportView.builder()
                    .routeKey(normalizedRouteKey)
                    .sourceTableIndex(parsedTable.getSourceTableIndex())
                    .tableTitle(parsedTable.getTableTitle())
                    .reportId(generatedReport.reportId())
                    .reportCode(generatedReport.reportCode())
                    .reportName(generatedReport.reportName())
                    .sourceFileName(sourceFileName)
                    .lastImportTime(now)
                    .updateTime(now)
                    .build());
        }

        reports.sort(Comparator.comparing(MesProBatchRecordReportView::sourceTableIndex));
        return MesProBatchRecordImportResult.builder()
                .importedCount(reports.size())
                .createdCount(createdCount)
                .updatedCount(updatedCount)
                .reports(reports)
                .build();
    }

    private MesProBatchRecordReportView toVisibleReportView(MesProBatchRecordReportDO metadata) {
        MesProBatchRecordReportInfo reportInfo = jimuReportGateway.getReportInfo(metadata.getReportId());
        if (reportInfo == null) {
            return null;
        }
        return MesProBatchRecordReportView.builder()
                .routeKey(metadata.getRouteKey())
                .sourceTableIndex(metadata.getSourceTableIndex())
                .tableTitle(metadata.getTableTitle())
                .reportId(reportInfo.reportId())
                .reportCode(reportInfo.reportCode())
                .reportName(reportInfo.reportName())
                .sourceFileName(metadata.getSourceFileName())
                .lastImportTime(metadata.getLastImportTime())
                .updateTime(reportInfo.updateTime())
                .build();
    }

    private boolean filterByName(MesProBatchRecordReportView report, String name) {
        if (StrUtil.isBlank(name)) {
            return true;
        }
        String normalized = name.trim().toLowerCase(Locale.ROOT);
        return report.reportName().toLowerCase(Locale.ROOT).contains(normalized)
                || report.reportCode().toLowerCase(Locale.ROOT).contains(normalized);
    }

    private boolean filterByRouteKey(MesProBatchRecordReportView report, String routeKey) {
        if (StrUtil.isBlank(routeKey)) {
            return true;
        }
        return Objects.equals(report.routeKey(), MesProBatchRecordRecognitionRouteKeys.normalize(routeKey));
    }

    private void validatePilotDoc(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_EMPTY);
        }
        String fileName = normalizeFileName(file.getOriginalFilename());
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".doc")) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_EXTENSION_INVALID);
        }
        if (!MesProBatchRecordReportConstants.PILOT_FILE_NAME.equals(fileName)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_NAME_INVALID, fileName);
        }
    }

    private void validateImageFile(MultipartFile file) {
        String fileName = normalizeFileName(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
        if (!(fileName.endsWith(".png")
                || fileName.endsWith(".jpg")
                || fileName.endsWith(".jpeg")
                || fileName.endsWith(".bmp"))) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_FILE_EXTENSION_INVALID);
        }
    }

    private byte[] getBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (Exception ex) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                    ex.getMessage());
        }
    }

    private String normalizeFileName(String originalFilename) {
        if (StrUtil.isBlank(originalFilename)) {
            return "";
        }
        try {
            return Path.of(originalFilename).getFileName().toString();
        } catch (InvalidPathException ignored) {
            return originalFilename;
        }
    }

    private String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(bytes);
            StringBuilder builder = new StringBuilder();
            for (byte item : hash) {
                builder.append(String.format("%02x", item));
            }
            return builder.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("sha256_unavailable", ex);
        }
    }

    private String buildImageSampleKey(String sha256) {
        return "IMG_" + sha256.substring(0, Math.min(32, sha256.length()));
    }

    private String scopeSampleKeyByTenant(String baseSampleKey) {
        Long tenantId = TenantContextHolder.getTenantId();
        return tenantId == null ? baseSampleKey : baseSampleKey + "_TN" + tenantId;
    }

    private String buildPilotReportCode(String routeKey, Integer sourceTableIndex) {
        String tenantCodeSegment = buildTenantCodeSegment();
        if (Objects.equals(routeKey, MesProBatchRecordRecognitionRouteKeys.LEGACY)) {
            return String.format("EBR_%sRE_PP_ID_01_T%02d", tenantCodeSegment, sourceTableIndex);
        }
        return String.format("EBR_%s%s_T%02d", tenantCodeSegment, routeKey, sourceTableIndex);
    }

    private String buildImageReportCode(String sha256, String routeKey, Integer sourceTableIndex) {
        String tenantCodeSegment = buildTenantCodeSegment();
        if (Objects.equals(routeKey, MesProBatchRecordRecognitionRouteKeys.LEGACY)) {
            return String.format("EBR_%sIMG_%s_T%02d", tenantCodeSegment,
                    sha256.substring(0, Math.min(8, sha256.length())),
                    sourceTableIndex);
        }
        return String.format("EBR_%s%s_IMG_%s_T%02d", tenantCodeSegment, routeKey,
                sha256.substring(0, Math.min(8, sha256.length())), sourceTableIndex);
    }

    private String buildTenantCodeSegment() {
        Long tenantId = TenantContextHolder.getTenantId();
        return tenantId == null ? "" : "TN" + tenantId + "_";
    }

    private String buildPilotReportName(String routeKey, MesProBatchRecordParsedTable parsedTable) {
        String title = StrUtil.blankToDefault(parsedTable.getTableTitle(), "表" + parsedTable.getSourceTableIndex());
        String normalizedTitle = title.replaceAll("\\s+", " ").trim();
        String prefix = Objects.equals(routeKey, MesProBatchRecordRecognitionRouteKeys.LEGACY)
                ? "电子批记录"
                : "电子批记录[" + routeKey + "]";
        String reportName = prefix + "-表" + parsedTable.getSourceTableIndex() + "-" + normalizedTitle;
        return trimReportName(reportName);
    }

    private String buildImageReportName(String routeKey, String sourceFileName, MesProBatchRecordParsedTable parsedTable) {
        String title = StrUtil.blankToDefault(parsedTable.getTableTitle(), "图片表" + parsedTable.getSourceTableIndex());
        String safeFileName = normalizeFileName(sourceFileName).replaceAll("\\s+", " ").trim();
        String prefix = Objects.equals(routeKey, MesProBatchRecordRecognitionRouteKeys.LEGACY)
                ? "图片电子批记录-"
                : "图片电子批记录[" + routeKey + "]-";
        String reportName = prefix + title + "-" + safeFileName;
        return trimReportName(reportName);
    }

    private String trimReportName(String reportName) {
        if (reportName.length() <= JIMU_REPORT_NAME_MAX_LENGTH) {
            return reportName;
        }
        return reportName.substring(0, JIMU_REPORT_NAME_MAX_LENGTH);
    }

    private String normalizeReportName(String reportName) {
        String normalized = StrUtil.trim(reportName);
        if (StrUtil.isBlank(normalized)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_NAME_EMPTY);
        }
        if (normalized.length() > JIMU_REPORT_NAME_MAX_LENGTH) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_NAME_TOO_LONG);
        }
        return normalized;
    }

    private MesProBatchRecordReportDO requireMetadata(String reportId) {
        MesProBatchRecordReportDO report = reportMapper.selectByReportId(reportId);
        if (report == null) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_NOT_EXISTS);
        }
        return report;
    }

    private void validateReportNotBound(String reportId) {
        if (routeProcessMapper.countByBatchRecordReportId(reportId) > 0) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_BOUND_BY_ROUTE_PROCESS,
                    reportId);
        }
    }

    private void validateCategoryReportsNotBound(String categoryId) {
        List<String> reportIds = reportMapper.selectListByReportCategoryId(categoryId).stream()
                .map(MesProBatchRecordReportDO::getReportId)
                .filter(StrUtil::isNotBlank)
                .toList();
        if (!reportIds.isEmpty() && routeProcessMapper.countByBatchRecordReportIds(reportIds) > 0) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_CATEGORY_BOUND_EXISTS);
        }
    }

    private Map<String, MesProBatchRecordRouteRecognizer> routeRecognizerMap() {
        Map<String, MesProBatchRecordRouteRecognizer> map = new LinkedHashMap<>();
        for (MesProBatchRecordRouteRecognizer recognizer : routeRecognizers) {
            map.put(MesProBatchRecordRecognitionRouteKeys.normalize(recognizer.routeKey()), recognizer);
        }
        return map;
    }
}
