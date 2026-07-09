package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportDeleteAllRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportCellRuleVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportCellRulesReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportCellRulesRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportSignatureCellMarkerVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportSignatureCellMarkersReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportSignatureCellMarkersRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordDefinitionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordVersionApprovalEventDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordVersionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordVersionMigrationItemDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordDefinitionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordVersionApprovalEventMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordVersionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordVersionMigrationItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessConfigMapper;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@Validated
public class MesProBatchRecordReportServiceImpl implements MesProBatchRecordReportService {

    static final String FIXED_SAMPLE_KEY = "FIXED_DOC";
    static final int JIMU_REPORT_NAME_MAX_LENGTH = 50;
    static final String DEFAULT_BATCH_RECORD_NAME = "棘突球囊";
    static final int BATCH_RECORD_NAME_MAX_LENGTH = 100;
    static final String DELETE_ALL_CONFIRM_CODE = "PROD";
    private static final Set<String> SIGNATURE_ACTION_TYPES = Set.of("FORM_REVIEW", "SUBMIT", "APPROVE");
    private static final Set<String> REVIEW_SOURCE_TYPES = Set.of("POST", "ROLE", "USER", "ROLES", "USERS");
    private static final Set<String> MULTI_REVIEW_SOURCE_TYPES = Set.of("ROLES", "USERS");
    private static final String DEFAULT_SIGNATURE_DISPLAY_FORMAT = "ACTOR_SIGNED_AT";
    private enum GeneratedReportSource {
        IMPORTED_DOC,
        IMAGE,
        UPLOADED_DOC
    }

    @Resource
    private MesProBatchRecordDocParser docParser;
    @Resource
    private MesProBatchRecordImageParser imageParser;
    @Resource
    private MesProBatchRecordReportMapper reportMapper;
    @Resource
    private MesProBatchRecordDefinitionMapper definitionMapper;
    @Resource
    private MesProBatchRecordVersionMapper versionMapper;
    @Resource
    private MesProBatchRecordVersionMigrationItemMapper migrationItemMapper;
    @Resource
    private MesProBatchRecordVersionApprovalEventMapper approvalEventMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesProRouteFlowProcessBatchRecordMapper routeFlowProcessBatchRecordMapper;
    @Resource
    private MesProRouteFlowProcessConfigMapper routeFlowProcessConfigMapper;
    @Resource
    private MesProBatchRecordRouteGenerationService routeGenerationService;
    @Resource
    private MesProBatchRecordJimuReportGateway jimuReportGateway;
    @Resource
    private MesProBatchRecordLossReportNormalizer lossReportNormalizer;
    @Autowired(required = false)
    private List<MesProBatchRecordRouteRecognizer> routeRecognizers = List.of();

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordImportResult importPilotDoc(MultipartFile file) {
        validateImportedDoc(file);
        byte[] bytes = getBytes(file);
        String sourceHash = sha256(bytes);
        List<MesProBatchRecordParsedTable> parsedTables = docParser.parse(bytes);
        attachDocumentFrame(parsedTables, docParser.extractDocumentFrame(bytes));
        if (parsedTables.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_TABLE_COUNT_INVALID,
                    parsedTables.size());
        }
        return saveGeneratedReports(parsedTables, normalizeFileName(file.getOriginalFilename()), sourceHash,
                scopeSampleKeyByTenant(MesProBatchRecordReportConstants.SAMPLE_KEY_PREFIX + sourceHash.substring(0, 16)),
                MesProBatchRecordRecognitionRouteKeys.LEGACY, DEFAULT_BATCH_RECORD_NAME,
                GeneratedReportSource.IMPORTED_DOC, false);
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
                MesProBatchRecordRecognitionRouteKeys.LEGACY, DEFAULT_BATCH_RECORD_NAME,
                GeneratedReportSource.IMAGE, false);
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
        List<MesProBatchRecordParsedTable> sourceTables = docParser.parse(bytes);
        MesProBatchRecordDocumentFrame documentFrame = docParser.extractDocumentFrame(bytes);
        attachDocumentFrame(parsedTables, documentFrame);
        int expectedReportCount = sourceTables.size();
        if (expectedReportCount == 0) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_TABLE_COUNT_INVALID,
                    expectedReportCount);
        }
        if (parsedTables.size() != expectedReportCount) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_ROUTE_RESULT_COUNT_INVALID,
                    normalizedRouteKey, expectedReportCount, parsedTables.size());
        }
        return saveGeneratedReports(parsedTables, samplePath.getFileName().toString(), sha256(bytes),
                scopeSampleKeyByTenant(FIXED_SAMPLE_KEY), normalizedRouteKey, DEFAULT_BATCH_RECORD_NAME,
                GeneratedReportSource.IMPORTED_DOC, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordImportResult recognizeUploadedRoute(MultipartFile file, String routeKey,
                                                                String batchRecordName, Boolean upgrade,
                                                                List<String> productNames) {
        String normalizedRouteKey = MesProBatchRecordRecognitionRouteKeys.normalize(routeKey);
        if (!MesProBatchRecordRecognitionRouteKeys.isFixedRoute(normalizedRouteKey)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_ROUTE_INVALID, routeKey);
        }
        String normalizedBatchRecordName = normalizeBatchRecordName(batchRecordName);
        List<String> normalizedProductNames = normalizeRouteProductNames(productNames);
        if (existsBatchRecordName(normalizedRouteKey, normalizedBatchRecordName) && !Boolean.TRUE.equals(upgrade)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_BATCH_NAME_EXISTS,
                    normalizedBatchRecordName, normalizedRouteKey);
        }
        validateUploadedRouteDoc(file);
        byte[] bytes = getBytes(file);
        String sourceFileName = normalizeFileName(file.getOriginalFilename());
        MesProBatchRecordRouteRecognizer recognizer = routeRecognizerMap().get(normalizedRouteKey);
        if (recognizer == null) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_ROUTE_RECOGNIZER_MISSING,
                    normalizedRouteKey);
        }
        List<MesProBatchRecordParsedTable> parsedTables = recognizer.recognize(null, bytes, sourceFileName);
        attachDocumentFrame(parsedTables, docParser.extractDocumentFrame(bytes));
        routeGenerationService.validateUploadedWordRoute(parsedTables);
        String sha256 = sha256(bytes);
        MesProBatchRecordDefinitionDO definition = getOrCreateDefinition(normalizedBatchRecordName, normalizedRouteKey);
        MesProBatchRecordVersionDO reusableVersion = versionMapper.selectReusablePendingByHash(definition.getId(), sha256);
        if (reusableVersion != null) {
            return buildReusableImportResult(definition, reusableVersion);
        }
        MesProBatchRecordVersionDO sourceVersion = definition.getCurrentVersionId() == null
                ? null : versionMapper.selectById(definition.getCurrentVersionId());
        MesProBatchRecordVersionDO pendingVersion = createPrecheckVersion(
                definition, sourceVersion, sourceFileName, sha256);
        if (pendingVersion.getRouteId() != null) {
            return buildReusableImportResult(definition, pendingVersion);
        }
        MesProBatchRecordImportResult importResult = saveGeneratedReports(parsedTables, sourceFileName, sha256,
                scopeSampleKeyByTenant(buildBatchRecordVersionSampleKey(normalizedBatchRecordName, pendingVersion.getId())), normalizedRouteKey,
                normalizedBatchRecordName, GeneratedReportSource.UPLOADED_DOC, false,
                MesProBatchRecordFormSlotType.MAIN.getType(), definition.getId(), pendingVersion.getId(), true);
        MesProBatchRecordRouteGenerationResult routeResult = routeGenerationService.generateForUploadedWord(
                normalizedBatchRecordName, parsedTables, importResult.reports(), normalizedProductNames,
                definition.getId(), pendingVersion.getId());
        pendingVersion.setRouteId(routeResult.routeId());
        pendingVersion.setSourceRouteId(sourceVersion == null ? null : sourceVersion.getRouteId());
        versionMapper.updateById(pendingVersion);
        writePhaseOneMigrationEvidence(definition.getId(), pendingVersion.getId(),
                sourceVersion == null ? null : sourceVersion.getId(), importResult.importedCount());
        if (migrationItemMapper.countBlockingItems(pendingVersion.getId()) > 0) {
            pendingVersion.setStatus("PRECHECK_FAILED");
            versionMapper.updateById(pendingVersion);
        } else if (sourceVersion == null) {
            activateInitialVersionWithoutApproval(pendingVersion);
        }
        return MesProBatchRecordImportResult.builder()
                .importedCount(importResult.importedCount())
                .createdCount(importResult.createdCount())
                .updatedCount(importResult.updatedCount())
                .batchRecordDefinitionId(definition.getId())
                .batchRecordVersionId(pendingVersion.getId())
                .sourceBatchRecordVersionId(sourceVersion == null ? null : sourceVersion.getId())
                .versionNo(pendingVersion.getVersionNo())
                .versionStatus(pendingVersion.getStatus())
                .routeId(routeResult.routeId())
                .routeCode(routeResult.routeCode())
                .routeName(routeResult.routeName())
                .routeProcessCount(routeResult.routeProcessCount())
                .batchRecordRouteBindingCount(routeResult.batchRecordRouteBindingCount())
                .boundProductNameCount(routeResult.boundProductNameCount())
                .boundProductCodeCount(routeResult.boundProductCodeCount())
                .skippedProductNames(routeResult.skippedProductNames())
                .reports(importResult.reports())
                .build();
    }

    private void activateInitialVersionWithoutApproval(MesProBatchRecordVersionDO version) {
        int updated = definitionMapper.updateCurrentVersionIfMatch(version.getDefinitionId(), null, version.getId());
        if (updated != 1) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_VERSION_CURRENT_CHANGED,
                    version.getDefinitionId());
        }
        version.setStatus("APPROVED");
        version.setApprovedAt(LocalDateTime.now());
        versionMapper.updateById(version);
    }

    private List<String> normalizeRouteProductNames(List<String> productNames) {
        List<String> normalized = productNames == null ? List.of() : productNames.stream()
                .map(StrUtil::trim)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .toList();
        if (normalized.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_ROUTE_PRODUCT_NAME_REQUIRED);
        }
        return normalized;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordVersionApprovalResult submitBatchRecordVersionApproval(Long versionId, Long actorUserId) {
        MesProBatchRecordVersionDO version = versionMapper.selectByIdForUpdate(versionId);
        if (version == null) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_VERSION_NOT_EXISTS,
                    versionId);
        }
        if (!Objects.equals("PRECHECK_PASSED", version.getStatus())) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_VERSION_STATUS_INVALID,
                    versionId, version.getStatus());
        }
        if (migrationItemMapper.countBlockingItems(versionId) > 0) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_VERSION_MIGRATION_BLOCKED,
                    versionId);
        }
        String approvalInstanceId = "BRV-" + versionId + "-" + System.currentTimeMillis();
        version.setStatus("PENDING_APPROVAL");
        version.setSubmittedBy(actorUserId);
        version.setSubmittedAt(LocalDateTime.now());
        version.setApprovalInstanceId(approvalInstanceId);
        versionMapper.updateById(version);
        return approvalResult(version, null, null, "SUBMITTED");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordVersionApprovalResult handleBatchRecordVersionApprovalCallback(String approvalInstanceId,
                                                                                          String approvalEventId,
                                                                                          String approvalResult,
                                                                                          Long actorUserId) {
        MesProBatchRecordVersionApprovalEventDO existingEvent =
                approvalEventMapper.selectByApprovalEvent(approvalInstanceId, approvalEventId);
        if (existingEvent != null) {
            MesProBatchRecordVersionDO existingVersion = versionMapper.selectById(existingEvent.getVersionId());
            return approvalResult(existingVersion, existingEvent.getApprovalEventId(),
                    existingEvent.getApprovalResult(), "DUPLICATE");
        }
        if (!Objects.equals("APPROVED", approvalResult) && !Objects.equals("REJECTED", approvalResult)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants
                    .PRO_BATCH_RECORD_REPORT_VERSION_APPROVAL_RESULT_INVALID, approvalResult);
        }
        MesProBatchRecordVersionDO version = versionMapper.selectByApprovalInstanceId(approvalInstanceId);
        if (version == null) {
            throw exception(MesProBatchRecordReportErrorCodeConstants
                    .PRO_BATCH_RECORD_REPORT_VERSION_APPROVAL_NOT_EXISTS, approvalInstanceId);
        }
        if (!Objects.equals("PENDING_APPROVAL", version.getStatus())) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_VERSION_STATUS_INVALID,
                    version.getId(), version.getStatus());
        }
        if (Objects.equals(version.getSubmittedBy(), actorUserId)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_VERSION_APPROVER_SELF);
        }
        if (Objects.equals("APPROVED", approvalResult)) {
            approveVersion(version, actorUserId);
        } else {
            version.setStatus("REJECTED");
            version.setApprovedBy(actorUserId);
            version.setApprovedAt(LocalDateTime.now());
            versionMapper.updateById(version);
        }
        approvalEventMapper.insert(MesProBatchRecordVersionApprovalEventDO.builder()
                .definitionId(version.getDefinitionId())
                .versionId(version.getId())
                .approvalInstanceId(approvalInstanceId)
                .approvalEventId(approvalEventId)
                .approvalResult(approvalResult)
                .processedResult("PROCESSED")
                .actorUserId(actorUserId)
                .processedAt(LocalDateTime.now())
                .build());
        return approvalResult(version, approvalEventId, approvalResult, "PROCESSED");
    }

    private void approveVersion(MesProBatchRecordVersionDO version, Long actorUserId) {
        int updated = definitionMapper.updateCurrentVersionIfMatch(
                version.getDefinitionId(), version.getSourceVersionId(), version.getId());
        if (updated != 1) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_VERSION_CURRENT_CHANGED,
                    version.getDefinitionId());
        }
        version.setStatus("APPROVED");
        version.setApprovedBy(actorUserId);
        version.setApprovedAt(LocalDateTime.now());
        versionMapper.updateById(version);
    }

    private MesProBatchRecordVersionApprovalResult approvalResult(MesProBatchRecordVersionDO version,
                                                                  String approvalEventId,
                                                                  String approvalResult,
                                                                  String processedResult) {
        return MesProBatchRecordVersionApprovalResult.builder()
                .definitionId(version == null ? null : version.getDefinitionId())
                .versionId(version == null ? null : version.getId())
                .versionStatus(version == null ? null : version.getStatus())
                .approvalInstanceId(version == null ? null : version.getApprovalInstanceId())
                .approvalEventId(approvalEventId)
                .approvalResult(approvalResult)
                .processedResult(processedResult)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordImportResult uploadExtraFormSlot(MultipartFile file, String batchRecordName,
                                                             String formSlotType) {
        String normalizedBatchRecordName = normalizeBatchRecordName(batchRecordName);
        String normalizedFormSlotType = normalizeExtraFormSlotType(formSlotType);
        if (reportMapper.selectOneByBatchRecordNameAndFormSlotType(normalizedBatchRecordName,
                normalizedFormSlotType) != null) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FORM_SLOT_EXISTS,
                    normalizedBatchRecordName, normalizedFormSlotType);
        }
        validateExtraSlotWordFile(file);
        byte[] bytes = getBytes(file);
        String sourceFileName = normalizeFileName(file.getOriginalFilename());
        List<MesProBatchRecordParsedTable> parsedTables = lossReportNormalizer.normalizeLossReportTables(
                parseWordByFileName(bytes, sourceFileName));
        if (parsedTables.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_TABLE_COUNT_INVALID,
                    parsedTables.size());
        }
        String sha256 = sha256(bytes);
        return saveGeneratedReports(parsedTables, sourceFileName, sha256,
                scopeSampleKeyByTenant(buildExtraFormSlotSampleKey(normalizedBatchRecordName, normalizedFormSlotType)),
                normalizedFormSlotType, normalizedBatchRecordName, GeneratedReportSource.UPLOADED_DOC, false,
                normalizedFormSlotType, null, null, true);
    }

    @Override
    public Boolean existsBatchRecordName(String routeKey, String batchRecordName) {
        String normalizedRouteKey = MesProBatchRecordRecognitionRouteKeys.normalize(routeKey);
        if (!MesProBatchRecordRecognitionRouteKeys.isFixedRoute(normalizedRouteKey)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_ROUTE_INVALID, routeKey);
        }
        String normalizedBatchRecordName = normalizeBatchRecordName(batchRecordName);
        return !reportMapper.selectListByBatchRecordNameAndRouteKey(normalizedBatchRecordName, normalizedRouteKey)
                .isEmpty();
    }

    @Override
    public List<String> getBatchRecordNameOptions() {
        return reportMapper.selectList()
                .stream()
                .map(MesProBatchRecordReportDO::getBatchRecordName)
                .map(name -> StrUtil.blankToDefault(name, DEFAULT_BATCH_RECORD_NAME))
                .distinct()
                .sorted()
                .toList();
    }

    @Override
    public PageResult<MesProBatchRecordReportView> getGeneratedReportPage(BatchRecordReportPageReqVO pageReqVO) {
        List<MesProBatchRecordReportView> allReports = reportMapper.selectList()
                .stream()
                .map(this::toVisibleReportView)
                .filter(Objects::nonNull)
                .filter(report -> filterByReportId(report, pageReqVO.getReportId()))
                .filter(report -> filterByRouteKey(report, pageReqVO.getRouteKey()))
                .filter(report -> filterByBatchRecordName(report, pageReqVO.getBatchRecordName()))
                .filter(report -> filterByFormSlotType(report, pageReqVO.getFormSlotType()))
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
    public BatchRecordReportSignatureCellMarkersRespVO getSignatureCellMarkers(String reportId) {
        requireMetadata(reportId);
        JSONObject root = parseReportJson(reportId);
        return toSignatureCellMarkersRespVO(reportId, root);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchRecordReportSignatureCellMarkersRespVO saveSignatureCellMarkers(
            BatchRecordReportSignatureCellMarkersReqVO reqVO) {
        requireMetadata(reqVO.getReportId());
        JSONObject root = parseReportJson(reqVO.getReportId());
        clearSignatureMarkers(root);
        Set<String> signatureCellKeys = new LinkedHashSet<>();
        for (BatchRecordReportSignatureCellMarkerVO marker : reqVO.getMarkers()) {
            if (!Boolean.TRUE.equals(marker.getEnabled())) {
                continue;
            }
            validateSignatureMarker(marker);
            JSONObject cell = requireCell(root, marker.getRowIndex(), marker.getColumnIndex());
            String signatureCellKey = buildSignatureCellKey(marker);
            if (!signatureCellKeys.add(signatureCellKey)) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_SIGNATURE_CELL_DUPLICATE,
                        signatureCellKey);
            }
            JSONObject signature = new JSONObject(true);
            signature.put("enabled", true);
            signature.put("signatureCellKey", signatureCellKey);
            signature.put("actionType", marker.getActionType());
            signature.put("label", StrUtil.blankToDefault(marker.getLabel(), marker.getActionType()));
            signature.put("displayFormat", StrUtil.blankToDefault(marker.getDisplayFormat(),
                    DEFAULT_SIGNATURE_DISPLAY_FORMAT));
            if (Objects.equals("APPROVE", marker.getActionType())) {
                signature.put("reviewSourceType", marker.getReviewSourceType());
                if (isMultipleReviewSourceType(marker.getReviewSourceType())) {
                    signature.put("reviewSourceIds", normalizeReviewSourceIds(marker));
                } else {
                    signature.put("reviewSourceId", marker.getReviewSourceId());
                }
                signature.put("reviewSourceName", StrUtil.blankToDefault(StrUtil.trim(marker.getReviewSourceName()),
                        defaultReviewSourceName(marker)));
            }
            cell.put("edhrSignature", signature);
        }
        jimuReportGateway.updateReportJson(reqVO.getReportId(), root.toJSONString());
        return toSignatureCellMarkersRespVO(reqVO.getReportId(), root);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchRecordReportCellRulesRespVO getCellRules(String reportId) {
        MesProBatchRecordReportDO metadata = requireMetadata(reportId);
        JSONObject root = parseReportJson(reportId);
        root = upgradeLegacyLossReportLayoutIfNeeded(metadata, root);
        return toCellRulesRespVO(reportId, root);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchRecordReportCellRulesRespVO saveCellRules(BatchRecordReportCellRulesReqVO reqVO) {
        MesProBatchRecordReportDO metadata = requireMetadata(reqVO.getReportId());
        JSONObject root = parseReportJson(reqVO.getReportId());
        clearCellRules(root);
        for (BatchRecordReportCellRuleVO rule : reqVO.getRules()) {
            JSONObject cell = MesProBatchRecordCellRuleSupport.requireCell(root, rule.getRowIndex(), rule.getColumnIndex());
            if (cell == null) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_CELL_RULE_CELL_MISSING,
                        rule.getRowIndex(), rule.getColumnIndex());
            }
            try {
                MesProBatchRecordCellRuleSupport.ensureManualFillForm(rule, cell, metadata.getReportCode());
                MesProBatchRecordCellRuleSupport.validateRule(rule, cell);
            } catch (IllegalArgumentException ex) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_CELL_RULE_INVALID,
                        ex.getMessage());
            }
            cell.put(MesProBatchRecordCellRuleSupport.CELL_RULE_KEY,
                    MesProBatchRecordCellRuleSupport.toRuleJson(rule));
        }
        jimuReportGateway.updateReportJson(reqVO.getReportId(), root.toJSONString());
        return toCellRulesRespVO(reqVO.getReportId(), root);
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
    public void deleteGeneratedReportByBatchRecordNameAndFormSlotType(String batchRecordName, String formSlotType) {
        String normalizedBatchRecordName = normalizeBatchRecordName(batchRecordName);
        String normalizedFormSlotType = normalizeExtraFormSlotType(formSlotType);
        List<MesProBatchRecordReportDO> reports = reportMapper.selectListByBatchRecordNameAndFormSlotType(
                normalizedBatchRecordName, normalizedFormSlotType);
        for (MesProBatchRecordReportDO report : reports) {
            validateReportNotBound(report.getReportId());
        }
        for (MesProBatchRecordReportDO report : reports) {
            jimuReportGateway.deleteReport(report.getReportId());
            reportMapper.deleteHardByReportId(report.getReportId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchRecordReportDeleteAllRespVO deleteGeneratedReportsByBatchRecordName(String batchRecordName) {
        return deleteGeneratedReportsByBatchRecordName(batchRecordName, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchRecordReportDeleteAllRespVO deleteGeneratedReportsByBatchRecordName(String batchRecordName,
                                                                                   Boolean forceUnbind) {
        String normalizedBatchRecordName = normalizeBatchRecordName(batchRecordName);
        int deletedReportCount = 0;
        int deletedMetadataCount = 0;
        int skippedBoundReportCount = 0;
        List<MesProBatchRecordReportDO> reports = reportMapper.selectList(MesProBatchRecordReportDO::getBatchRecordName,
                normalizedBatchRecordName);
        boolean forceUnbindEnabled = Boolean.TRUE.equals(forceUnbind);
        int unboundRouteProcessCount = 0;
        int deletedRouteFlowBindingCount = 0;
        int unboundRouteFlowProcessConfigCount = 0;
        if (forceUnbindEnabled && !reports.isEmpty()) {
            List<String> reportIds = reports.stream()
                    .map(MesProBatchRecordReportDO::getReportId)
                    .filter(StrUtil::isNotBlank)
                    .toList();
            if (!reportIds.isEmpty()) {
                unboundRouteProcessCount = routeProcessMapper.unbindBatchRecordReportIds(reportIds);
                deletedRouteFlowBindingCount = routeFlowProcessBatchRecordMapper.deleteByBatchRecordReportIds(reportIds);
                unboundRouteFlowProcessConfigCount = routeFlowProcessConfigMapper.unbindBatchRecordReportIds(reportIds);
            }
        }
        for (MesProBatchRecordReportDO report : reports) {
            String reportId = report.getReportId();
            if (!forceUnbindEnabled && isReportBound(reportId)) {
                skippedBoundReportCount++;
                continue;
            }
            jimuReportGateway.deleteReport(reportId);
            deletedReportCount++;
            deletedMetadataCount += reportMapper.deleteHardByReportId(reportId);
        }
        return new BatchRecordReportDeleteAllRespVO()
                .setDeletedMetadataCount(deletedMetadataCount)
                .setDeletedReportCount(deletedReportCount)
                .setSkippedBoundReportCount(skippedBoundReportCount)
                .setUnboundRouteProcessCount(unboundRouteProcessCount)
                .setDeletedRouteFlowBindingCount(deletedRouteFlowBindingCount)
                .setUnboundRouteFlowProcessConfigCount(unboundRouteFlowProcessConfigCount);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchRecordReportDeleteAllRespVO deleteAllGeneratedReports(String confirm) {
        validateDeleteAllConfirm(confirm);
        String categoryId = jimuReportGateway.findElectronicBatchRecordCategoryId();
        if (StrUtil.isBlank(categoryId)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_CATEGORY_NOT_EXISTS);
        }
        int deletedReportCount = 0;
        int deletedMetadataCount = 0;
        int skippedBoundReportCount = 0;
        List<MesProBatchRecordReportDO> reports = reportMapper.selectListByReportCategoryId(categoryId);
        for (MesProBatchRecordReportDO report : reports) {
            String reportId = report.getReportId();
            if (isReportBound(reportId)) {
                skippedBoundReportCount++;
                continue;
            }
            jimuReportGateway.deleteReport(reportId);
            deletedReportCount++;
            deletedMetadataCount += reportMapper.deleteHardByReportId(reportId);
        }
        return new BatchRecordReportDeleteAllRespVO()
                .setDeletedMetadataCount(deletedMetadataCount)
                .setDeletedReportCount(deletedReportCount)
                .setSkippedBoundReportCount(skippedBoundReportCount);
    }

    private MesProBatchRecordImportResult saveGeneratedReports(List<MesProBatchRecordParsedTable> parsedTables,
                                                               String sourceFileName,
                                                               String sha256,
                                                               String sampleKey,
                                                               String routeKey,
                                                               String batchRecordName,
                                                               GeneratedReportSource source,
                                                               boolean matchByBatchRecordName) {
        return saveGeneratedReports(parsedTables, sourceFileName, sha256, sampleKey, routeKey, batchRecordName,
                source, matchByBatchRecordName, MesProBatchRecordFormSlotType.MAIN.getType());
    }

    private MesProBatchRecordImportResult saveGeneratedReports(List<MesProBatchRecordParsedTable> parsedTables,
                                                               String sourceFileName,
                                                               String sha256,
                                                               String sampleKey,
                                                               String routeKey,
                                                               String batchRecordName,
                                                               GeneratedReportSource source,
                                                               boolean matchByBatchRecordName,
                                                               String formSlotType) {
        return saveGeneratedReports(parsedTables, sourceFileName, sha256, sampleKey, routeKey, batchRecordName,
                source, matchByBatchRecordName, formSlotType, null, null, false);
    }

    private MesProBatchRecordImportResult saveGeneratedReports(List<MesProBatchRecordParsedTable> parsedTables,
                                                               String sourceFileName,
                                                               String sha256,
                                                               String sampleKey,
                                                               String routeKey,
                                                               String batchRecordName,
                                                               GeneratedReportSource source,
                                                               boolean matchByBatchRecordName,
                                                               String formSlotType,
                                                               Long batchRecordDefinitionId,
                                                               Long batchRecordVersionId,
                                                               boolean forceCreateSnapshot) {
        String normalizedRouteKey = MesProBatchRecordRecognitionRouteKeys.normalize(routeKey);
        String normalizedFormSlotType = normalizeFormSlotType(formSlotType);
        String categoryId = jimuReportGateway.ensureElectronicBatchRecordCategoryId();
        LocalDateTime now = LocalDateTime.now();
        int createdCount = 0;
        int updatedCount = 0;
        List<MesProBatchRecordReportView> reports = new ArrayList<>();

        String reportCodeHash = forceCreateSnapshot ? sha256((sha256 + "|" + sampleKey).getBytes(StandardCharsets.UTF_8)) : sha256;
        for (MesProBatchRecordParsedTable parsedTable : parsedTables) {
            String reportCode = buildReportCode(source, reportCodeHash, normalizedRouteKey, parsedTable.getSourceTableIndex(),
                    batchRecordVersionId);
            String reportName = buildReportName(source, normalizedRouteKey, sourceFileName, parsedTable,
                    batchRecordName);
            logT06SourceSnapshot(reportCode, parsedTable);
            MesProBatchRecordReportDO existing = forceCreateSnapshot ? null : findExistingGeneratedReport(
                    matchByBatchRecordName, sampleKey, normalizedRouteKey, batchRecordName,
                    parsedTable.getSourceTableIndex(), sha256, reportCode);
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
                created.setBatchRecordName(batchRecordName);
                created.setFormSlotType(normalizedFormSlotType);
                created.setRouteKey(normalizedRouteKey);
                created.setBatchRecordDefinitionId(batchRecordDefinitionId);
                created.setBatchRecordVersionId(batchRecordVersionId);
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
                existing.setSampleKey(sampleKey);
                existing.setBatchRecordName(batchRecordName);
                existing.setFormSlotType(normalizedFormSlotType);
                existing.setRouteKey(normalizedRouteKey);
                existing.setBatchRecordDefinitionId(batchRecordDefinitionId);
                existing.setBatchRecordVersionId(batchRecordVersionId);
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
                    .batchRecordName(batchRecordName)
                    .batchRecordDefinitionId(batchRecordDefinitionId)
                    .batchRecordVersionId(batchRecordVersionId)
                    .formSlotType(normalizedFormSlotType)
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

    private MesProBatchRecordDefinitionDO getOrCreateDefinition(String batchRecordName, String routeKey) {
        MesProBatchRecordDefinitionDO existing = definitionMapper.selectByNameAndRouteKey(batchRecordName, routeKey);
        if (existing != null) {
            return existing;
        }
        MesProBatchRecordDefinitionDO created = MesProBatchRecordDefinitionDO.builder()
                .batchRecordName(batchRecordName)
                .routeKey(routeKey)
                .build();
        try {
            definitionMapper.insert(created);
        } catch (DuplicateKeyException duplicateKeyException) {
            MesProBatchRecordDefinitionDO concurrent = definitionMapper.selectByNameAndRouteKey(batchRecordName, routeKey);
            if (concurrent == null) {
                throw duplicateKeyException;
            }
            return concurrent;
        }
        return created;
    }

    private MesProBatchRecordVersionDO createPrecheckVersion(MesProBatchRecordDefinitionDO definition,
                                                             MesProBatchRecordVersionDO sourceVersion,
                                                             String sourceFileName,
                                                             String sha256) {
        String versionNo = nextVersionNo(definition.getId());
        MesProBatchRecordVersionDO version = MesProBatchRecordVersionDO.builder()
                .definitionId(definition.getId())
                .versionNo(versionNo)
                .status("PRECHECK_PASSED")
                .sourceVersionId(sourceVersion == null ? null : sourceVersion.getId())
                .sourceFileName(sourceFileName)
                .sourceFileSha256(sha256)
                .sourceRouteId(sourceVersion == null ? null : sourceVersion.getRouteId())
                .build();
        try {
            versionMapper.insert(version);
        } catch (DuplicateKeyException duplicateKeyException) {
            MesProBatchRecordVersionDO concurrent =
                    versionMapper.selectReusablePendingByHash(definition.getId(), sha256);
            if (concurrent == null) {
                throw duplicateKeyException;
            }
            return concurrent;
        }
        return version;
    }

    private MesProBatchRecordImportResult buildReusableImportResult(MesProBatchRecordDefinitionDO definition,
                                                                    MesProBatchRecordVersionDO reusableVersion) {
        List<MesProBatchRecordReportDO> reusableReports = reportMapper.selectListByDefinitionIdAndVersionId(
                definition.getId(), reusableVersion.getId());
        return MesProBatchRecordImportResult.builder()
                .importedCount(reusableReports.size())
                .createdCount(0)
                .updatedCount(0)
                .batchRecordDefinitionId(definition.getId())
                .batchRecordVersionId(reusableVersion.getId())
                .sourceBatchRecordVersionId(reusableVersion.getSourceVersionId())
                .versionNo(reusableVersion.getVersionNo())
                .versionStatus(reusableVersion.getStatus())
                .routeId(reusableVersion.getRouteId())
                .reports(reusableReports.stream().map(this::toReportViewFromMetadata).toList())
                .build();
    }

    private String nextVersionNo(Long definitionId) {
        long nextMajor = versionMapper.countByDefinitionId(definitionId) + 1;
        return "V" + nextMajor + ".0";
    }

    private void writePhaseOneMigrationEvidence(Long definitionId, Long versionId, Long sourceVersionId, int reportCount) {
        if (sourceVersionId == null) {
            migrationItemMapper.insert(MesProBatchRecordVersionMigrationItemDO.builder()
                    .definitionId(definitionId)
                    .versionId(versionId)
                    .sourceVersionId(null)
                    .itemType("PHASE_ONE_PRECHECK")
                    .diffGroup("TABLE")
                    .diffType("FIRST_IMPORT")
                    .sourceLogicalKey("FIRST_IMPORT")
                    .targetLogicalKey("VERSION:" + versionId)
                    .matchConfidence(BigDecimal.ONE)
                    .matchEvidenceJson(migrationEvidenceJson("FIRST_IMPORT", reportCount, "首次导入无源版本"))
                    .riskLevel("INFO")
                    .ruleType("VERSION_BASELINE")
                    .businessOwnerType("SYSTEM")
                    .confirmed(false)
                    .message("一期安全升版最小闭环预检通过")
                    .build());
            return;
        }

        insertStructuredMigrationItem(definitionId, versionId, sourceVersionId, reportCount,
                "TABLE", "TABLE_STRUCTURE_RECONCILED", "VERSION:" + sourceVersionId + ":TABLES",
                "VERSION:" + versionId + ":TABLES", "INFO", "TABLE_COUNT", "SYSTEM",
                "批记录表单结构已生成版本化快照");
        insertStructuredMigrationItem(definitionId, versionId, sourceVersionId, reportCount,
                "PROCESS", "PROCESS_ROUTE_REBOUND", "VERSION:" + sourceVersionId + ":ROUTE",
                "VERSION:" + versionId + ":ROUTE", "INFO", "ROUTE_BINDING", "PROCESS_OWNER",
                "工艺路线和批记录绑定已按新版本重建");
        insertStructuredMigrationItem(definitionId, versionId, sourceVersionId, reportCount,
                "FIELD", "FIELD_MAPPING_REVIEWED", "VERSION:" + sourceVersionId + ":FIELDS",
                "VERSION:" + versionId + ":FIELDS", "INFO", "FIELD_MAPPING", "QUALITY_OWNER",
                "字段映射和填写单元格已生成可审计证据");
        insertStructuredMigrationItem(definitionId, versionId, sourceVersionId, reportCount,
                "SIGNATURE_CELL", "SIGNATURE_CELL_REVIEW_REQUIRED",
                "VERSION:" + sourceVersionId + ":SIGNATURE_CELLS",
                "VERSION:" + versionId + ":SIGNATURE_CELLS", "CONFIRM_REQUIRED",
                "SIGNATURE_REVIEW", "DCC_OWNER", "签名位迁移需 DCC 负责人授权确认");
        insertStructuredMigrationItem(definitionId, versionId, sourceVersionId, reportCount,
                "ATTACHMENT_RULE", "ATTACHMENT_RULE_RECONCILED",
                "VERSION:" + sourceVersionId + ":ATTACHMENT_RULES",
                "VERSION:" + versionId + ":ATTACHMENT_RULES", "INFO",
                "ATTACHMENT_RULE", "QUALITY_OWNER", "附件规则已纳入版本迁移证据");
        insertStructuredMigrationItem(definitionId, versionId, sourceVersionId, reportCount,
                "CELL_RULE", "CELL_RULE_RECONCILED", "VERSION:" + sourceVersionId + ":CELL_RULES",
                "VERSION:" + versionId + ":CELL_RULES", "INFO", "CELL_RULE", "PROCESS_OWNER",
                "单元格约束已纳入版本迁移证据");
    }

    private void insertStructuredMigrationItem(Long definitionId, Long versionId, Long sourceVersionId, int reportCount,
                                               String diffGroup, String diffType, String sourceLogicalKey,
                                               String targetLogicalKey, String riskLevel, String ruleType,
                                               String businessOwnerType, String message) {
        migrationItemMapper.insert(MesProBatchRecordVersionMigrationItemDO.builder()
                .definitionId(definitionId)
                .versionId(versionId)
                .sourceVersionId(sourceVersionId)
                .itemType(diffGroup)
                .diffGroup(diffGroup)
                .diffType(diffType)
                .sourceLogicalKey(sourceLogicalKey)
                .targetLogicalKey(targetLogicalKey)
                .matchConfidence(BigDecimal.ONE)
                .matchEvidenceJson(migrationEvidenceJson(diffGroup, reportCount, message))
                .riskLevel(riskLevel)
                .ruleType(ruleType)
                .businessOwnerType(businessOwnerType)
                .confirmed(false)
                .message(message)
                .build());
    }

    private String migrationEvidenceJson(String diffGroup, int reportCount, String message) {
        JSONObject evidence = new JSONObject(true);
        evidence.put("diffGroup", diffGroup);
        evidence.put("reportCount", reportCount);
        evidence.put("source", "real_word_import");
        evidence.put("message", message);
        return evidence.toJSONString();
    }

    private MesProBatchRecordReportView toReportViewFromMetadata(MesProBatchRecordReportDO metadata) {
        return MesProBatchRecordReportView.builder()
                .batchRecordName(metadata.getBatchRecordName())
                .batchRecordDefinitionId(metadata.getBatchRecordDefinitionId())
                .batchRecordVersionId(metadata.getBatchRecordVersionId())
                .formSlotType(metadata.getFormSlotType())
                .routeKey(metadata.getRouteKey())
                .sourceTableIndex(metadata.getSourceTableIndex())
                .tableTitle(metadata.getTableTitle())
                .reportId(metadata.getReportId())
                .reportCode(metadata.getReportCode())
                .reportName(metadata.getReportName())
                .sourceFileName(metadata.getSourceFileName())
                .lastImportTime(metadata.getLastImportTime())
                .updateTime(metadata.getUpdateTime())
                .build();
    }

    private MesProBatchRecordReportDO findExistingGeneratedReport(boolean matchByBatchRecordName, String sampleKey,
                                                                  String routeKey, String batchRecordName,
                                                                  Integer sourceTableIndex, String sourceFileSha256,
                                                                  String reportCode) {
        MesProBatchRecordReportDO existing = findExistingGeneratedReportByStableIdentity(
                sourceFileSha256, routeKey, sourceTableIndex, reportCode);
        if (existing != null) {
            return existing;
        }
        if (!matchByBatchRecordName) {
            return reportMapper.selectBySampleKeyAndRouteKeyAndSourceTableIndex(sampleKey, routeKey, sourceTableIndex);
        }
        List<MesProBatchRecordReportDO> candidates = reportMapper
                .selectListByBatchRecordNameAndRouteKeyAndSourceTableIndex(batchRecordName, routeKey, sourceTableIndex);
        if (candidates.size() > 1) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_BATCH_NAME_DUPLICATE,
                    batchRecordName, routeKey, sourceTableIndex);
        }
        return candidates.isEmpty() ? null : candidates.get(0);
    }

    private MesProBatchRecordReportDO findExistingGeneratedReportByStableIdentity(String sourceFileSha256,
                                                                                  String routeKey,
                                                                                  Integer sourceTableIndex,
                                                                                  String reportCode) {
        MesProBatchRecordReportDO existing = reportMapper
                .selectBySourceFileSha256AndRouteKeyAndSourceTableIndex(sourceFileSha256, routeKey, sourceTableIndex);
        if (existing != null) {
            return existing;
        }
        existing = reportMapper.selectByReportCode(reportCode);
        if (existing != null) {
            return existing;
        }
        MesProBatchRecordReportInfo linkedReport = jimuReportGateway.getReportInfoByCode(reportCode);
        if (linkedReport == null) {
            return null;
        }
        MesProBatchRecordReportDO linkedMetadata = reportMapper.selectByReportId(linkedReport.reportId());
        if (linkedMetadata != null) {
            return linkedMetadata;
        }
        MesProBatchRecordReportDO recreated = new MesProBatchRecordReportDO();
        recreated.setReportId(linkedReport.reportId());
        recreated.setReportCode(linkedReport.reportCode());
        recreated.setReportName(linkedReport.reportName());
        return recreated;
    }

    private MesProBatchRecordReportView toVisibleReportView(MesProBatchRecordReportDO metadata) {
        MesProBatchRecordReportInfo reportInfo = jimuReportGateway.getReportInfo(metadata.getReportId());
        if (reportInfo == null) {
            return null;
        }
        return MesProBatchRecordReportView.builder()
                .batchRecordName(StrUtil.blankToDefault(metadata.getBatchRecordName(), DEFAULT_BATCH_RECORD_NAME))
                .batchRecordDefinitionId(metadata.getBatchRecordDefinitionId())
                .batchRecordVersionId(metadata.getBatchRecordVersionId())
                .formSlotType(normalizeFormSlotType(metadata.getFormSlotType()))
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
        return report.batchRecordName().toLowerCase(Locale.ROOT).contains(normalized)
                || report.reportName().toLowerCase(Locale.ROOT).contains(normalized)
                || report.reportCode().toLowerCase(Locale.ROOT).contains(normalized);
    }

    private boolean filterByReportId(MesProBatchRecordReportView report, String reportId) {
        if (StrUtil.isBlank(reportId)) {
            return true;
        }
        return Objects.equals(report.reportId(), reportId.trim());
    }

    private boolean filterByBatchRecordName(MesProBatchRecordReportView report, String batchRecordName) {
        if (StrUtil.isBlank(batchRecordName)) {
            return true;
        }
        return Objects.equals(report.batchRecordName(), StrUtil.trim(batchRecordName));
    }

    private boolean filterByFormSlotType(MesProBatchRecordReportView report, String formSlotType) {
        if (StrUtil.isBlank(formSlotType)) {
            return true;
        }
        String normalized = MesProBatchRecordFormSlotType.normalize(formSlotType);
        return normalized != null && Objects.equals(report.formSlotType(), normalized);
    }

    private boolean filterByRouteKey(MesProBatchRecordReportView report, String routeKey) {
        if (StrUtil.isBlank(routeKey)) {
            return true;
        }
        return Objects.equals(report.routeKey(), MesProBatchRecordRecognitionRouteKeys.normalize(routeKey));
    }

    private String normalizeFormSlotType(String formSlotType) {
        String normalized = MesProBatchRecordFormSlotType.normalize(formSlotType);
        return normalized == null ? MesProBatchRecordFormSlotType.MAIN.getType() : normalized;
    }

    private String normalizeExtraFormSlotType(String formSlotType) {
        String normalized = MesProBatchRecordFormSlotType.normalize(formSlotType);
        if (!MesProBatchRecordFormSlotType.isExtraSlot(normalized)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FORM_SLOT_INVALID);
        }
        return normalized;
    }

    private void validateExtraSlotWordFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_EMPTY);
        }
        String fileName = normalizeFileName(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
        if (!(fileName.endsWith(".doc") || fileName.endsWith(".docx"))) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_EXTENSION_INVALID);
        }
    }

    private List<MesProBatchRecordParsedTable> parseWordByFileName(byte[] bytes, String sourceFileName) {
        String lowerFileName = normalizeFileName(sourceFileName).toLowerCase(Locale.ROOT);
        if (lowerFileName.endsWith(".docx")) {
            return docParser.parseDocx(bytes);
        }
        return docParser.parse(bytes);
    }

    private void attachDocumentFrame(List<MesProBatchRecordParsedTable> parsedTables,
                                     MesProBatchRecordDocumentFrame documentFrame) {
        if (parsedTables == null || parsedTables.isEmpty() || documentFrame == null) {
            return;
        }
        for (MesProBatchRecordParsedTable parsedTable : parsedTables) {
            parsedTable.setDocumentFrame(documentFrame);
        }
    }

    private void validateImportedDoc(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_EMPTY);
        }
        String fileName = normalizeFileName(file.getOriginalFilename());
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".doc")) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_EXTENSION_INVALID);
        }
    }

    private void validateUploadedRouteDoc(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_EMPTY);
        }
        String fileName = normalizeFileName(file.getOriginalFilename());
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".doc")) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_EXTENSION_INVALID);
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

    private String buildUploadedRouteSampleKey(String sha256) {
        return "UPLOAD_" + sha256.substring(0, Math.min(32, sha256.length()));
    }

    private String buildBatchRecordNameSampleKey(String batchRecordName) {
        String hash = sha256(batchRecordName.getBytes(StandardCharsets.UTF_8));
        return "BATCH_" + hash.substring(0, Math.min(32, hash.length()));
    }

    private String buildBatchRecordVersionSampleKey(String batchRecordName, Long batchRecordVersionId) {
        if (batchRecordVersionId == null) {
            return buildBatchRecordNameSampleKey(batchRecordName);
        }
        String hash = sha256((batchRecordName + "|VERSION|" + batchRecordVersionId).getBytes(StandardCharsets.UTF_8));
        return "BATCH_VERSION_" + hash.substring(0, Math.min(32, hash.length()));
    }

    private String buildExtraFormSlotSampleKey(String batchRecordName, String formSlotType) {
        String hash = sha256((batchRecordName + "|" + formSlotType).getBytes(StandardCharsets.UTF_8));
        return "BATCH_SLOT_" + hash.substring(0, Math.min(32, hash.length()));
    }

    private String scopeSampleKeyByTenant(String baseSampleKey) {
        Long tenantId = TenantContextHolder.getTenantId();
        return tenantId == null ? baseSampleKey : baseSampleKey + "_TN" + tenantId;
    }

    private String buildImportedDocReportCode(String sha256, String routeKey, Integer sourceTableIndex) {
        String tenantCodeSegment = buildTenantCodeSegment();
        if (Objects.equals(routeKey, MesProBatchRecordRecognitionRouteKeys.LEGACY)) {
            return String.format("EBR_%sDOC_%s_T%02d", tenantCodeSegment,
                    sha256.substring(0, Math.min(8, sha256.length())), sourceTableIndex);
        }
        return String.format("EBR_%s%s_DOC_%s_T%02d", tenantCodeSegment, routeKey,
                sha256.substring(0, Math.min(8, sha256.length())), sourceTableIndex);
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

    private String buildUploadedDocReportCode(String sha256, String routeKey, Integer sourceTableIndex,
                                              Long batchRecordVersionId) {
        String tenantCodeSegment = buildTenantCodeSegment();
        if (batchRecordVersionId != null) {
            return String.format("EBR_%s%s_DOC_%s_V%d_T%02d", tenantCodeSegment, routeKey,
                    sha256.substring(0, Math.min(8, sha256.length())), batchRecordVersionId, sourceTableIndex);
        }
        return String.format("EBR_%s%s_DOC_%s_T%02d", tenantCodeSegment, routeKey,
                sha256.substring(0, Math.min(8, sha256.length())), sourceTableIndex);
    }

    private String buildReportCode(GeneratedReportSource source, String sha256, String routeKey,
                                   Integer sourceTableIndex, Long batchRecordVersionId) {
        if (source == GeneratedReportSource.IMAGE) {
            return buildImageReportCode(sha256, routeKey, sourceTableIndex);
        }
        if (source == GeneratedReportSource.UPLOADED_DOC) {
            return buildUploadedDocReportCode(sha256, routeKey, sourceTableIndex, batchRecordVersionId);
        }
        return buildImportedDocReportCode(sha256, routeKey, sourceTableIndex);
    }

    private String buildTenantCodeSegment() {
        Long tenantId = TenantContextHolder.getTenantId();
        return tenantId == null ? "" : "TN" + tenantId + "_";
    }

    private String buildImportedDocReportName(String routeKey, MesProBatchRecordParsedTable parsedTable) {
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

    private String buildUploadedDocReportName(MesProBatchRecordParsedTable parsedTable) {
        String title = StrUtil.blankToDefault(parsedTable.getTableTitle(), "表" + parsedTable.getSourceTableIndex());
        return trimReportName(title.replaceAll("\\s+", " ").trim());
    }

    private String buildReportName(GeneratedReportSource source, String routeKey, String sourceFileName,
                                   MesProBatchRecordParsedTable parsedTable, String batchRecordName) {
        if (source == GeneratedReportSource.IMAGE) {
            return buildImageReportName(routeKey, sourceFileName, parsedTable);
        }
        if (source == GeneratedReportSource.UPLOADED_DOC) {
            return buildUploadedDocReportName(parsedTable);
        }
        return buildImportedDocReportName(routeKey, parsedTable);
    }

    private String normalizeBatchRecordName(String batchRecordName) {
        String normalized = StrUtil.trim(batchRecordName);
        if (StrUtil.isBlank(normalized)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_BATCH_NAME_EMPTY);
        }
        if (normalized.length() > BATCH_RECORD_NAME_MAX_LENGTH) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_BATCH_NAME_TOO_LONG);
        }
        return normalized;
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

    private void logT06SourceSnapshot(String reportCode, MesProBatchRecordParsedTable parsedTable) {
        if (!StrUtil.contains(reportCode, "_T06") || parsedTable == null || parsedTable.getRows() == null) {
            return;
        }
        System.out.println("[EDHR-T06-SOURCE] reportCode=" + reportCode
                + " title=" + parsedTable.getTableTitle()
                + " rows=" + summarizeRows(parsedTable, 5, 18));
    }

    private String summarizeRows(MesProBatchRecordParsedTable parsedTable, int startRowIndex, int endRowIndex) {
        StringBuilder summary = new StringBuilder();
        int lastRowIndex = Math.min(endRowIndex, parsedTable.getRows().size() - 1);
        for (int rowIndex = Math.max(0, startRowIndex); rowIndex <= lastRowIndex; rowIndex++) {
            if (summary.length() > 0) {
                summary.append(" || ");
            }
            summary.append("row").append(rowIndex).append('=');
            List<MesProBatchRecordParsedCell> row = parsedTable.getRows().get(rowIndex);
            for (int cellIndex = 0; cellIndex < row.size(); cellIndex++) {
                if (cellIndex > 0) {
                    summary.append(" | ");
                }
                MesProBatchRecordParsedCell cell = row.get(cellIndex);
                summary.append('[')
                        .append(Math.max(1, cell.getRowSpan()))
                        .append('x')
                        .append(Math.max(1, cell.getColSpan()))
                        .append(' ')
                        .append(textOf(cell))
                        .append(']');
            }
        }
        return summary.toString();
    }

    private String textOf(MesProBatchRecordParsedCell cell) {
        String text = cell == null ? "" : cell.getText();
        return text == null ? "" : text.replace("\r", "").replace("\n", "/").replaceAll("\\s+", "");
    }

    private JSONObject parseReportJson(String reportId) {
        String reportJson = jimuReportGateway.getReportJson(reportId);
        if (StrUtil.isBlank(reportJson)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_LINKED_REPORT_MISSING,
                    reportId);
        }
        try {
            JSONObject root = JSON.parseObject(reportJson);
            JSONObject rows = root == null ? null : root.getJSONObject("rows");
            if (rows == null || !hasRenderableRows(rows)) {
                throw new IllegalArgumentException("missing renderable rows");
            }
            return root;
        } catch (Exception ex) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_JSON_INVALID,
                    ex.getMessage());
        }
    }

    private BatchRecordReportSignatureCellMarkersRespVO toSignatureCellMarkersRespVO(String reportId,
                                                                                    JSONObject root) {
        JSONObject layout = new JSONObject(true);
        layout.put("rows", root.getJSONObject("rows"));
        layout.put("cols", root.getJSONObject("cols"));
        layout.put("merges", root.getJSONArray("merges"));
        return new BatchRecordReportSignatureCellMarkersRespVO()
                .setReportId(reportId)
                .setSheetLayoutJson(layout.toJSONString())
                .setMarkers(extractSignatureMarkers(root));
    }

    private BatchRecordReportCellRulesRespVO toCellRulesRespVO(String reportId, JSONObject root) {
        JSONObject layout = new JSONObject(true);
        layout.put("rows", root.getJSONObject("rows"));
        layout.put("cols", root.getJSONObject("cols"));
        layout.put("merges", root.getJSONArray("merges"));
        return new BatchRecordReportCellRulesRespVO()
                .setReportId(reportId)
                .setSheetLayoutJson(layout.toJSONString())
                .setRules(MesProBatchRecordCellRuleSupport.extractReviewedRules(root))
                .setSuggestions(MesProBatchRecordCellRuleSupport.buildSuggestions(root))
                .setUnreviewedFillableCellCount(MesProBatchRecordCellRuleSupport.countUnreviewedFillableCells(root));
    }

    private JSONObject upgradeLegacyLossReportLayoutIfNeeded(MesProBatchRecordReportDO metadata, JSONObject root) {
        if (!MesProBatchRecordFormSlotType.LOSS_REPORT.getType().equals(metadata.getFormSlotType())) {
            return root;
        }
        boolean legacyMergedLayout = isLegacyMergedLossReportLayout(root);
        boolean legacyVerticalLayout = isLegacyVerticalLossReportLayout(root);
        boolean legacyWholeDisposalLayout = isLegacyWholeDisposalLossReportLayout(root);
        if (!legacyMergedLayout && !legacyVerticalLayout && !legacyWholeDisposalLayout) {
            return root;
        }
        MesProBatchRecordParsedTable sourceTable = legacyVerticalLayout || legacyWholeDisposalLayout
                ? toLegacyVerticalLossReportParsedTable(metadata, root)
                : toLegacyLossReportParsedTable(metadata, root);
        MesProBatchRecordParsedTable normalizedTable = lossReportNormalizer.normalizeLossReportSourceTable(
                metadata.getSourceTableIndex() == null ? 1 : metadata.getSourceTableIndex(), sourceTable);
        MesProBatchRecordGeneratedReport generatedReport = jimuReportGateway.saveOrUpdateReport(
                MesProBatchRecordJimuReportSaveReq.builder()
                        .existingReportId(metadata.getReportId())
                        .categoryId(metadata.getReportCategoryId())
                        .reportCode(metadata.getReportCode())
                        .reportName(metadata.getReportName())
                        .parsedTable(normalizedTable)
                        .build());
        metadata.setReportId(generatedReport.reportId());
        metadata.setReportCode(generatedReport.reportCode());
        metadata.setReportName(generatedReport.reportName());
        reportMapper.updateById(metadata);
        return parseReportJson(generatedReport.reportId());
    }

    private boolean isLegacyMergedLossReportLayout(JSONObject root) {
        JSONObject rows = root == null ? null : root.getJSONObject("rows");
        if (rows == null || isHorizontalLossReportLayout(root)) {
            return false;
        }
        for (String rowKey : rows.keySet()) {
            if (!StrUtil.isNumeric(rowKey)) {
                continue;
            }
            JSONObject row = rows.getJSONObject(rowKey);
            JSONObject cells = row == null ? null : row.getJSONObject("cells");
            if (cells == null) {
                continue;
            }
            for (String columnKey : cells.keySet()) {
                JSONObject cell = cells.getJSONObject(columnKey);
                if (isLegacyMergedLossReportBodyCell(cell)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isLegacyVerticalLossReportLayout(JSONObject root) {
        JSONObject rows = root == null ? null : root.getJSONObject("rows");
        if (rows == null || isHorizontalLossReportLayout(root)) {
            return false;
        }
        return hasLegacyVerticalLabelValueRow(rows, "不合格日期")
                && hasLegacyVerticalLabelValueRow(rows, "工序名称")
                && hasLegacyVerticalLabelValueRow(rows, "不合格数量")
                && hasLegacyVerticalLabelValueRow(rows, "不合格原因")
                && hasLegacyVerticalLabelValueRow(rows, "处置方式")
                && hasLegacyVerticalLabelValueRow(rows, "生产人员/日期")
                && hasLegacyVerticalLabelValueRow(rows, "检验人员")
                && hasLegacyVerticalLabelValueRow(rows, "确认/日期")
                && countLegacyVerticalDisposalRows(rows) >= 1
                && rowTextContains(rows, "批准人/日期");
    }

    private boolean isHorizontalLossReportLayout(JSONObject root) {
        JSONObject rows = root == null ? null : root.getJSONObject("rows");
        if (rows == null) {
            return false;
        }
        JSONObject descriptionCell = cellAt(rows, 1, 0);
        JSONObject headerRow = rows.getJSONObject("2");
        JSONObject headerCells = headerRow == null ? null : headerRow.getJSONObject("cells");
        return cellText(descriptionCell).contains("损耗描述")
                && headerCells != null
                && "不合格日期".equals(cellText(headerCells.getJSONObject("0")))
                && "工序名称".equals(cellText(headerCells.getJSONObject("1")))
                && "不合格数量".equals(cellText(headerCells.getJSONObject("2")))
                && "不合格原因".equals(cellText(headerCells.getJSONObject("3")))
                && "处置方式".equals(cellText(headerCells.getJSONObject("4")))
                && "生产人员/日期".equals(cellText(headerCells.getJSONObject("6")))
                && cellText(headerCells.getJSONObject("7")).contains("检验人员");
    }

    private boolean isLegacyWholeDisposalLossReportLayout(JSONObject root) {
        JSONObject rows = root == null ? null : root.getJSONObject("rows");
        if (rows == null || !isHorizontalLossReportLayout(root)) {
            return false;
        }
        JSONObject firstDetailCells = rows.getJSONObject("3") == null
                ? null : rows.getJSONObject("3").getJSONObject("cells");
        if (firstDetailCells == null) {
            return false;
        }
        JSONObject disposalCell = firstDetailCells.getJSONObject("4");
        return disposalCell != null
                && cellText(disposalCell).contains("□报废")
                && cellText(disposalCell).contains("□其他")
                && cellText(disposalCell).contains("_")
                && disposalCell.containsKey("fillForm");
    }

    private boolean hasLegacyVerticalLabelValueRow(JSONObject rows, String label) {
        for (String rowKey : rows.keySet()) {
            if (!StrUtil.isNumeric(rowKey)) {
                continue;
            }
            JSONObject row = rows.getJSONObject(rowKey);
            JSONObject cells = row == null ? null : row.getJSONObject("cells");
            if (cells == null || cells.size() > 3) {
                continue;
            }
            if (!label.equals(cellText(cells.getJSONObject("0")))) {
                continue;
            }
            if (cells.keySet().stream()
                    .filter(StrUtil::isNumeric)
                    .map(cells::getJSONObject)
                    .anyMatch(cell -> cell != null && cell.containsKey("fillForm"))) {
                return true;
            }
        }
        return false;
    }

    private int countLegacyVerticalDisposalRows(JSONObject rows) {
        int count = 0;
        for (String rowKey : rows.keySet()) {
            if (!StrUtil.isNumeric(rowKey)) {
                continue;
            }
            JSONObject row = rows.getJSONObject(rowKey);
            JSONObject cells = row == null ? null : row.getJSONObject("cells");
            String rowText = rowText(cells);
            if (cells != null && rowText.contains("□报废") && rowText.contains("□其他")) {
                count++;
            }
        }
        return count;
    }

    private boolean rowTextContains(JSONObject rows, String expectedText) {
        for (String rowKey : rows.keySet()) {
            if (!StrUtil.isNumeric(rowKey)) {
                continue;
            }
            JSONObject row = rows.getJSONObject(rowKey);
            JSONObject cells = row == null ? null : row.getJSONObject("cells");
            if (cells != null && rowText(cells).contains(expectedText)) {
                return true;
            }
        }
        return false;
    }

    private boolean isLegacyMergedLossReportBodyCell(JSONObject cell) {
        if (cell == null) {
            return false;
        }
        String text = StrUtil.blankToDefault(cell.getString("text"), "");
        int colSpan = resolveJsonCellColSpan(cell);
        return colSpan >= 4
                && text.contains("损耗描述")
                && text.contains("不合格日期")
                && text.contains("工序名称")
                && text.contains("不合格数量")
                && text.contains("不合格原因")
                && text.contains("处置方式")
                && text.contains("生产人员/日期")
                && text.contains("检验人员")
                && text.contains("确认/日期")
                && text.contains("□报废")
                && text.contains("□其他");
    }

    private MesProBatchRecordParsedTable toLegacyLossReportParsedTable(MesProBatchRecordReportDO metadata,
                                                                       JSONObject root) {
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        JSONObject rowsObject = root.getJSONObject("rows");
        rowsObject.keySet().stream()
                .filter(StrUtil::isNumeric)
                .map(Integer::valueOf)
                .sorted()
                .forEach(rowIndex -> {
                    JSONObject rowObject = rowsObject.getJSONObject(String.valueOf(rowIndex));
                    List<MesProBatchRecordParsedCell> row = toLegacyLossReportParsedRow(rowObject);
                    if (isLossReportSemanticSourceRow(row)) {
                        rows.add(row);
                    }
                });
        return MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(metadata.getSourceTableIndex())
                .tableTitle(metadata.getReportName())
                .rowCount(rows.size())
                .columnCount(resolveLegacyParsedColumnCount(rows))
                .columnWidths(readLegacyColumnWidths(root))
                .preserveSourceGrid(Boolean.TRUE)
                .rows(rows)
                .build();
    }

    private MesProBatchRecordParsedTable toLegacyVerticalLossReportParsedTable(MesProBatchRecordReportDO metadata,
                                                                               JSONObject root) {
        JSONObject rowsObject = root.getJSONObject("rows");
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        List<MesProBatchRecordParsedCell> metadataRow = firstLegacyRowContaining(rowsObject, "产品名称");
        if (metadataRow != null) {
            rows.add(metadataRow);
        }
        int fullWidth = resolveLegacyFullWidth(root);
        int disposalLineCount = Math.max(1, countLegacyVerticalDisposalRows(rowsObject));
        rows.add(List.of(MesProBatchRecordParsedCell.builder()
                .text(buildLegacyVerticalLossReportBodyText(disposalLineCount))
                .rowSpan(1)
                .colSpan(8)
                .widthPx(fullWidth)
                .heightPx(220)
                .build()));
        rows.add(List.of(MesProBatchRecordParsedCell.builder()
                .text("批准人/日期：")
                .rowSpan(1)
                .colSpan(8)
                .widthPx(fullWidth)
                .heightPx(48)
                .build()));
        List<MesProBatchRecordParsedCell> footerRow = firstLegacyRowStartingWith(rowsObject, "生效日期");
        if (footerRow != null) {
            rows.add(footerRow);
        }
        return MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(metadata.getSourceTableIndex())
                .tableTitle(metadata.getReportName())
                .rowCount(rows.size())
                .columnCount(8)
                .columnWidths(readLegacyColumnWidths(root))
                .preserveSourceGrid(Boolean.TRUE)
                .rows(rows)
                .build();
    }

    private List<MesProBatchRecordParsedCell> firstLegacyRowContaining(JSONObject rowsObject, String expectedText) {
        return firstLegacyRowMatching(rowsObject, expectedText, false);
    }

    private List<MesProBatchRecordParsedCell> firstLegacyRowStartingWith(JSONObject rowsObject, String expectedText) {
        return firstLegacyRowMatching(rowsObject, expectedText, true);
    }

    private List<MesProBatchRecordParsedCell> firstLegacyRowMatching(JSONObject rowsObject, String expectedText,
                                                                    boolean startsWith) {
        if (rowsObject == null) {
            return null;
        }
        return rowsObject.keySet().stream()
                .filter(StrUtil::isNumeric)
                .map(Integer::valueOf)
                .sorted()
                .map(rowIndex -> toLegacyLossReportParsedRow(rowsObject.getJSONObject(String.valueOf(rowIndex))))
                .filter(row -> startsWith
                        ? rowText(row).startsWith(expectedText)
                        : rowText(row).contains(expectedText))
                .findFirst()
                .orElse(null);
    }

    private String buildLegacyVerticalLossReportBodyText(int disposalLineCount) {
        StringBuilder text = new StringBuilder("""
                损耗描述：
                不合格日期
                工序名称
                不合格数量
                不合格原因
                处置方式
                生产人员/日期
                检验人员
                确认/日期
                """);
        for (int index = 0; index < disposalLineCount; index++) {
            text.append("\n□报废   □其他：______________");
        }
        return text.toString();
    }

    private List<MesProBatchRecordParsedCell> toLegacyLossReportParsedRow(JSONObject rowObject) {
        JSONObject cells = rowObject == null ? null : rowObject.getJSONObject("cells");
        if (cells == null) {
            return List.of();
        }
        List<MesProBatchRecordParsedCell> row = new ArrayList<>();
        cells.keySet().stream()
                .filter(StrUtil::isNumeric)
                .map(Integer::valueOf)
                .sorted()
                .forEach(columnIndex -> row.add(toLegacyLossReportParsedCell(
                        cells.getJSONObject(String.valueOf(columnIndex)), columnIndex)));
        return row;
    }

    private MesProBatchRecordParsedCell toLegacyLossReportParsedCell(JSONObject cell, int columnIndex) {
        return MesProBatchRecordParsedCell.builder()
                .text(cell == null ? "" : StrUtil.blankToDefault(cell.getString("text"), ""))
                .rowSpan(resolveJsonCellRowSpan(cell))
                .colSpan(resolveJsonCellColSpan(cell))
                .columnIndex(columnIndex)
                .logicalColumnIndex(columnIndex)
                .logicalColSpan(resolveJsonCellColSpan(cell))
                .bold(cell != null && Boolean.TRUE.equals(cell.getBoolean("bold")))
                .fontSize(resolveJsonCellFontSize(cell))
                .horizontalAlign(cell == null ? "center" : StrUtil.blankToDefault(cell.getString("align"), "center"))
                .verticalAlign(cell == null ? "middle" : StrUtil.blankToDefault(cell.getString("valign"), "middle"))
                .widthPx(resolveJsonCellWidthPx(cell))
                .heightPx(resolveJsonCellHeightPx(cell))
                .fillable(cell != null && cell.containsKey("fillForm"))
                .inputType(MesProBatchRecordReportShapeRules.INPUT_TYPE_INPUT)
                .build();
    }

    private boolean isLossReportSemanticSourceRow(List<MesProBatchRecordParsedCell> row) {
        String rowText = rowText(row);
        return rowText.contains("产品名称")
                || rowText.contains("损耗描述")
                || rowText.contains("批准人")
                || rowText.startsWith("生效日期")
                || rowText.startsWith("打印日期");
    }

    private String rowText(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (MesProBatchRecordParsedCell cell : row) {
            text.append(lossReportNormalizer.textOf(cell));
        }
        return text.toString();
    }

    private int resolveJsonCellRowSpan(JSONObject cell) {
        JSONArray merge = cell == null ? null : cell.getJSONArray("merge");
        return merge == null || merge.isEmpty() ? 1 : merge.getIntValue(0) + 1;
    }

    private int resolveJsonCellColSpan(JSONObject cell) {
        JSONArray merge = cell == null ? null : cell.getJSONArray("merge");
        return merge == null || merge.size() < 2 ? 1 : merge.getIntValue(1) + 1;
    }

    private int resolveJsonCellFontSize(JSONObject cell) {
        Integer fontSize = cell == null ? null : cell.getInteger("fontSize");
        return fontSize == null || fontSize <= 0 ? 10 : fontSize;
    }

    private int resolveJsonCellWidthPx(JSONObject cell) {
        Integer width = cell == null ? null : cell.getInteger("width");
        return width == null || width <= 0 ? 960 : width;
    }

    private int resolveJsonCellHeightPx(JSONObject cell) {
        Integer height = cell == null ? null : cell.getInteger("height");
        return height == null || height <= 0 ? 36 : height;
    }

    private int resolveLegacyParsedColumnCount(List<List<MesProBatchRecordParsedCell>> rows) {
        return rows.stream()
                .mapToInt(row -> row.stream().mapToInt(cell -> Math.max(1, cell.getColSpan())).sum())
                .max()
                .orElse(1);
    }

    private int resolveLegacyFullWidth(JSONObject root) {
        return readLegacyColumnWidths(root).stream()
                .filter(width -> width != null && width > 0)
                .mapToInt(Integer::intValue)
                .sum();
    }

    private List<Integer> readLegacyColumnWidths(JSONObject root) {
        JSONObject cols = root.getJSONObject("cols");
        if (cols == null) {
            return List.of();
        }
        int len = cols.getIntValue("len");
        List<Integer> widths = new ArrayList<>();
        for (int columnIndex = 0; columnIndex < len; columnIndex++) {
            JSONObject col = cols.getJSONObject(String.valueOf(columnIndex));
            int width = col == null ? 120 : col.getIntValue("width");
            widths.add(width <= 0 ? 120 : width);
        }
        return widths;
    }

    private JSONObject cellAt(JSONObject rows, int rowIndex, int columnIndex) {
        JSONObject row = rows == null ? null : rows.getJSONObject(String.valueOf(rowIndex));
        JSONObject cells = row == null ? null : row.getJSONObject("cells");
        return cells == null ? null : cells.getJSONObject(String.valueOf(columnIndex));
    }

    private String cellText(JSONObject cell) {
        return cell == null ? "" : StrUtil.blankToDefault(cell.getString("text"), "").trim();
    }

    private String rowText(JSONObject cells) {
        if (cells == null) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        cells.keySet().stream()
                .filter(StrUtil::isNumeric)
                .map(Integer::valueOf)
                .sorted()
                .forEach(columnIndex -> text.append(cellText(cells.getJSONObject(String.valueOf(columnIndex)))));
        return text.toString();
    }

    private boolean hasRenderableRows(JSONObject rows) {
        return rows.keySet().stream()
                .filter(StrUtil::isNumeric)
                .map(rows::getJSONObject)
                .anyMatch(row -> row != null && row.getJSONObject("cells") != null
                        && !row.getJSONObject("cells").isEmpty());
    }

    private List<BatchRecordReportSignatureCellMarkerVO> extractSignatureMarkers(JSONObject root) {
        List<BatchRecordReportSignatureCellMarkerVO> markers = new ArrayList<>();
        JSONObject rows = root.getJSONObject("rows");
        for (String rowKey : rows.keySet()) {
            JSONObject row = rows.getJSONObject(rowKey);
            JSONObject cells = row == null ? null : row.getJSONObject("cells");
            if (cells == null) {
                continue;
            }
            for (String columnKey : cells.keySet()) {
                JSONObject cell = cells.getJSONObject(columnKey);
                JSONObject signature = cell == null ? null : cell.getJSONObject("edhrSignature");
                if (signature == null || !Boolean.TRUE.equals(signature.getBoolean("enabled"))) {
                    continue;
                }
                markers.add(new BatchRecordReportSignatureCellMarkerVO()
                        .setRowIndex(Integer.valueOf(rowKey))
                        .setColumnIndex(Integer.valueOf(columnKey))
                        .setEnabled(true)
                        .setSignatureCellKey(StrUtil.blankToDefault(signature.getString("signatureCellKey"),
                                buildSignatureCellKey(Integer.valueOf(rowKey), Integer.valueOf(columnKey))))
                        .setActionType(signature.getString("actionType"))
                        .setLabel(signature.getString("label"))
                        .setDisplayFormat(StrUtil.blankToDefault(signature.getString("displayFormat"),
                                DEFAULT_SIGNATURE_DISPLAY_FORMAT))
                        .setReviewSourceType(signature.getString("reviewSourceType"))
                        .setReviewSourceId(signature.getLong("reviewSourceId"))
                        .setReviewSourceIds(readReviewSourceIds(signature))
                        .setReviewSourceName(signature.getString("reviewSourceName")));
            }
        }
        markers.sort(Comparator.comparing(BatchRecordReportSignatureCellMarkerVO::getRowIndex)
                .thenComparing(BatchRecordReportSignatureCellMarkerVO::getColumnIndex));
        return markers;
    }

    private void clearSignatureMarkers(JSONObject root) {
        JSONObject rows = root.getJSONObject("rows");
        for (String rowKey : rows.keySet()) {
            JSONObject row = rows.getJSONObject(rowKey);
            JSONObject cells = row == null ? null : row.getJSONObject("cells");
            if (cells == null) {
                continue;
            }
            for (String columnKey : cells.keySet()) {
                JSONObject cell = cells.getJSONObject(columnKey);
                if (cell != null) {
                    cell.remove("edhrSignature");
                }
            }
        }
    }

    private void clearCellRules(JSONObject root) {
        JSONObject rows = root.getJSONObject("rows");
        for (String rowKey : rows.keySet()) {
            JSONObject row = rows.getJSONObject(rowKey);
            JSONObject cells = row == null ? null : row.getJSONObject("cells");
            if (cells == null) {
                continue;
            }
            for (String columnKey : cells.keySet()) {
                JSONObject cell = cells.getJSONObject(columnKey);
                if (cell != null) {
                    cell.remove(MesProBatchRecordCellRuleSupport.CELL_RULE_KEY);
                    MesProBatchRecordCellRuleSupport.removeManualFillForm(cell);
                }
            }
        }
    }

    private void validateSignatureMarker(BatchRecordReportSignatureCellMarkerVO marker) {
        if (!SIGNATURE_ACTION_TYPES.contains(marker.getActionType())) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_SIGNATURE_ACTION_INVALID,
                    marker.getActionType());
        }
        if (marker.getRowIndex() == null || marker.getColumnIndex() == null
                || marker.getRowIndex() < 0 || marker.getColumnIndex() < 0) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_SIGNATURE_CELL_MISSING,
                    marker.getRowIndex(), marker.getColumnIndex());
        }
        if (Objects.equals("APPROVE", marker.getActionType())) {
            if (StrUtil.isBlank(marker.getReviewSourceType())) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_SIGNATURE_REVIEW_SOURCE_REQUIRED,
                        buildSignatureCellKey(marker));
            }
            if (!REVIEW_SOURCE_TYPES.contains(marker.getReviewSourceType())) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_SIGNATURE_REVIEW_SOURCE_INVALID,
                        marker.getReviewSourceType());
            }
            if (isMultipleReviewSourceType(marker.getReviewSourceType())) {
                normalizeReviewSourceIds(marker);
            } else if (marker.getReviewSourceId() == null) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_SIGNATURE_REVIEW_SOURCE_REQUIRED,
                        buildSignatureCellKey(marker));
            }
        }
    }

    private boolean isMultipleReviewSourceType(String reviewSourceType) {
        return MULTI_REVIEW_SOURCE_TYPES.contains(reviewSourceType);
    }

    private List<Long> normalizeReviewSourceIds(BatchRecordReportSignatureCellMarkerVO marker) {
        if (marker.getReviewSourceIds() == null || marker.getReviewSourceIds().isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_SIGNATURE_REVIEW_SOURCE_REQUIRED,
                    buildSignatureCellKey(marker));
        }
        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>();
        for (Long id : marker.getReviewSourceIds()) {
            if (id == null || !uniqueIds.add(id)) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_SIGNATURE_REVIEW_SOURCE_INVALID,
                        marker.getReviewSourceType());
            }
        }
        return new ArrayList<>(uniqueIds);
    }

    private List<Long> readReviewSourceIds(JSONObject signature) {
        JSONArray ids = signature.getJSONArray("reviewSourceIds");
        if (ids == null) {
            return null;
        }
        List<Long> result = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            Long id = ids.getLong(i);
            if (id == null) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_SIGNATURE_REVIEW_SOURCE_INVALID,
                        ids.toJSONString());
            }
            result.add(id);
        }
        return result;
    }

    private String defaultReviewSourceName(BatchRecordReportSignatureCellMarkerVO marker) {
        if (isMultipleReviewSourceType(marker.getReviewSourceType())) {
            return marker.getReviewSourceType() + ":" + normalizeReviewSourceIds(marker);
        }
        return marker.getReviewSourceType() + ":" + marker.getReviewSourceId();
    }

    private String buildSignatureCellKey(BatchRecordReportSignatureCellMarkerVO marker) {
        String requestKey = StrUtil.trim(marker.getSignatureCellKey());
        if (StrUtil.isNotBlank(requestKey)) {
            return requestKey;
        }
        return buildSignatureCellKey(marker.getRowIndex(), marker.getColumnIndex());
    }

    private String buildSignatureCellKey(Integer rowIndex, Integer columnIndex) {
        return "R" + rowIndex + "C" + columnIndex;
    }

    private JSONObject requireCell(JSONObject root, Integer rowIndex, Integer columnIndex) {
        JSONObject row = root.getJSONObject("rows").getJSONObject(String.valueOf(rowIndex));
        JSONObject cells = row == null ? null : row.getJSONObject("cells");
        JSONObject cell = cells == null ? null : cells.getJSONObject(String.valueOf(columnIndex));
        if (cell == null) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_SIGNATURE_CELL_MISSING,
                    rowIndex, columnIndex);
        }
        return cell;
    }

    private MesProBatchRecordReportDO requireMetadata(String reportId) {
        MesProBatchRecordReportDO report = reportMapper.selectByReportId(reportId);
        if (report == null) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_NOT_EXISTS);
        }
        return report;
    }

    private void validateReportNotBound(String reportId) {
        if (isReportBound(reportId)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_BOUND_BY_ROUTE_PROCESS,
                    reportId);
        }
    }

    private boolean isReportBound(String reportId) {
        return routeProcessMapper.countByBatchRecordReportId(reportId) > 0
                || routeFlowProcessBatchRecordMapper.countByBatchRecordReportId(reportId) > 0
                || routeFlowProcessConfigMapper.countByBatchRecordReportId(reportId) > 0;
    }

    private void validateDeleteAllConfirm(String confirm) {
        if (!StrUtil.equals(confirm, DELETE_ALL_CONFIRM_CODE)) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_DELETE_CONFIRM_INVALID);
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
