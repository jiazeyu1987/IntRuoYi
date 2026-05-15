package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@Validated
@Slf4j
public class MesProBatchRecordReportServiceImpl implements MesProBatchRecordReportService {

    @Resource
    private MesProBatchRecordDocParser docParser;
    @Resource
    private MesProBatchRecordImageParser imageParser;
    @Resource
    private MesProBatchRecordReportMapper reportMapper;
    @Resource
    private MesProBatchRecordJimuReportGateway jimuReportGateway;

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
                MesProBatchRecordReportConstants.PILOT_SAMPLE_KEY, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordImportResult importImage(MultipartFile file) {
        long startNanos = System.nanoTime();
        if (file == null || file.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_EMPTY);
        }
        validateImageFile(file);
        byte[] bytes = getBytes(file);
        String sourceFileName = normalizeFileName(file.getOriginalFilename());
        String sha256 = sha256(bytes);
        log.info("Batch record image report import started, fileName={}, sizeBytes={}, sha256Prefix={}",
                sourceFileName, bytes.length, sha256.substring(0, Math.min(12, sha256.length())));
        List<MesProBatchRecordParsedTable> parsedTables = imageParser.parse(sourceFileName, bytes);
        if (parsedTables.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID);
        }
        MesProBatchRecordImportResult result = saveGeneratedReports(parsedTables, sourceFileName, sha256,
                buildImageSampleKey(sha256), true);
        log.info("Batch record image report import finished, fileName={}, importedCount={}, createdCount={}, updatedCount={}, elapsedMs={}",
                sourceFileName, result.importedCount(), result.createdCount(), result.updatedCount(),
                elapsedMs(startNanos));
        return result;
    }

    @Override
    public PageResult<MesProBatchRecordReportView> getGeneratedReportPage(BatchRecordReportPageReqVO pageReqVO) {
        List<MesProBatchRecordReportView> allReports = reportMapper.selectList()
                .stream()
                .map(this::toReportView)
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
        return jimuReportGateway.buildDesignerPath(reportId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteGeneratedReport(String reportId) {
        MesProBatchRecordReportDO report = requireMetadata(reportId);
        jimuReportGateway.deleteReport(report.getReportId());
        reportMapper.deleteById(report.getId());
    }

    private MesProBatchRecordImportResult saveGeneratedReports(List<MesProBatchRecordParsedTable> parsedTables,
                                                               String sourceFileName,
                                                               String sha256,
                                                               String sampleKey,
                                                               boolean imageImport) {
        String categoryId = jimuReportGateway.ensureElectronicBatchRecordCategoryId();
        LocalDateTime now = LocalDateTime.now();
        int createdCount = 0;
        int updatedCount = 0;
        List<MesProBatchRecordReportView> reports = new ArrayList<>();

        for (MesProBatchRecordParsedTable parsedTable : parsedTables) {
            String reportCode = imageImport
                    ? buildImageReportCode(sha256, parsedTable.getSourceTableIndex())
                    : buildPilotReportCode(parsedTable.getSourceTableIndex());
            String reportName = imageImport
                    ? buildImageReportName(sourceFileName, parsedTable)
                    : buildPilotReportName(parsedTable);
            MesProBatchRecordReportDO existing = reportMapper.selectBySampleKeyAndSourceTableIndex(
                    sampleKey, parsedTable.getSourceTableIndex());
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

    private MesProBatchRecordReportView toReportView(MesProBatchRecordReportDO metadata) {
        return MesProBatchRecordReportView.builder()
                .sourceTableIndex(metadata.getSourceTableIndex())
                .tableTitle(metadata.getTableTitle())
                .reportId(metadata.getReportId())
                .reportCode(metadata.getReportCode())
                .reportName(metadata.getReportName())
                .sourceFileName(metadata.getSourceFileName())
                .lastImportTime(metadata.getLastImportTime())
                .updateTime(metadata.getLastImportTime())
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

    private String buildPilotReportCode(Integer sourceTableIndex) {
        return String.format("EBR_RE_PP_ID_01_T%02d", sourceTableIndex);
    }

    private String buildImageReportCode(String sha256, Integer sourceTableIndex) {
        return String.format("EBR_IMG_%s_T%02d", sha256.substring(0, Math.min(12, sha256.length())),
                sourceTableIndex);
    }

    private String buildPilotReportName(MesProBatchRecordParsedTable parsedTable) {
        String title = StrUtil.blankToDefault(parsedTable.getTableTitle(), "表" + parsedTable.getSourceTableIndex());
        String normalizedTitle = title.replaceAll("\\s+", " ").trim();
        String reportName = "电子批记录-表" + parsedTable.getSourceTableIndex() + "-" + normalizedTitle;
        return reportName.length() > 100 ? reportName.substring(0, 100) : reportName;
    }

    private String buildImageReportName(String sourceFileName, MesProBatchRecordParsedTable parsedTable) {
        String title = StrUtil.blankToDefault(parsedTable.getTableTitle(), "图片表" + parsedTable.getSourceTableIndex());
        String safeFileName = normalizeFileName(sourceFileName).replaceAll("\\s+", " ").trim();
        String reportName = "图片电子批记录-" + title + "-" + safeFileName;
        return reportName.length() > 100 ? reportName.substring(0, 100) : reportName;
    }

    private MesProBatchRecordReportDO requireMetadata(String reportId) {
        MesProBatchRecordReportDO report = reportMapper.selectByReportId(reportId);
        if (report == null) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_NOT_EXISTS);
        }
        return report;
    }

    private long elapsedMs(long startNanos) {
        return java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
    }
}
