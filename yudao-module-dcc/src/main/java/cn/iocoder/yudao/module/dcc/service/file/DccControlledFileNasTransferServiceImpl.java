package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileNasTransferReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileNasTransferRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileSubmitReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccCategoryDirectoryBindingDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDistributionRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryPermissionRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryTrainingRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccDirectoryAccessRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteNodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccCategoryDirectoryBindingMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryDistributionRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryPermissionRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryTrainingRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccDirectoryAccessRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccFileDirectoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteNodeMapper;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFilePreviewKindEnum;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasListRespVO;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.infra.service.file.NasBrowserService;
import cn.iocoder.yudao.module.infra.service.file.NasFileReadResult;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Validated
public class DccControlledFileNasTransferServiceImpl implements DccControlledFileNasTransferService {

    private static final String ORIGINAL_DIRECTORY = "dcc/original";
    private static final String DIRECTORY_CODE_PREFIX = "NASDIR-";
    private static final String CATEGORY_CODE_PREFIX = "NASCAT-";
    private static final String CATEGORY_SOURCE = "NAS_TRANSFER";

    @Resource
    private NasBrowserService nasBrowserService;
    @Resource
    private FileService fileService;
    @Resource
    private DccControlledFileWorkflowService workflowService;
    @Resource
    private DccFileDirectoryMapper directoryMapper;
    @Resource
    private DccDirectoryAccessRuleMapper directoryAccessRuleMapper;
    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccCategoryDirectoryBindingMapper categoryDirectoryBindingMapper;
    @Resource
    private DccFileCategoryPermissionRuleMapper permissionRuleMapper;
    @Resource
    private DccFileCategoryDistributionRuleMapper distributionRuleMapper;
    @Resource
    private DccFileCategoryTrainingRuleMapper trainingRuleMapper;
    @Resource
    private DccCategoryApprovalRouteMapper routeMapper;
    @Resource
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;
    @Resource
    private DccControlledFileNasTransferFailureReportService failureReportService;

    @Override
    public DccControlledFileNasTransferRespVO transfer(Long userId, DccControlledFileNasTransferReqVO reqVO) {
        DccFileCategoryDO templateCategory = requireTemplateCategory(reqVO.getTemplateCategoryId());
        Snapshot snapshot = Snapshot.load(
                directoryMapper.selectList(),
                directoryAccessRuleMapper.selectList(),
                categoryMapper.selectList(),
                categoryDirectoryBindingMapper.selectList(),
                permissionRuleMapper.selectList(),
                distributionRuleMapper.selectList(),
                trainingRuleMapper.selectList(),
                routeMapper.selectList(),
                routeNodeMapper.selectList()
        );
        DccControlledFileNasTransferRespVO result = new DccControlledFileNasTransferRespVO();
        TransferRuntime runtime = new TransferRuntime();
        for (String rootPath : collapseSelectedRoots(reqVO.getSelectedNasPaths())) {
            transferDirectory(userId, normalizePath(rootPath), templateCategory, reqVO, snapshot, runtime, result);
        }
        attachFailureReport(reqVO, result);
        return result;
    }

    private void attachFailureReport(DccControlledFileNasTransferReqVO reqVO,
                                     DccControlledFileNasTransferRespVO result) {
        if (result.getFailures().isEmpty()) {
            result.setFailureReportPath(null);
            result.setFailureReportGeneratedAt(null);
            result.setFailureReportError(null);
            return;
        }
        try {
            DccControlledFileNasTransferFailureReportService.FailureReport report =
                    failureReportService.write(reqVO, result);
            result.setFailureReportPath(report.path());
            result.setFailureReportGeneratedAt(report.generatedAt());
            result.setFailureReportError(null);
        } catch (Exception ex) {
            result.setFailureReportPath(null);
            result.setFailureReportGeneratedAt(null);
            result.setFailureReportError(resolveMessage(ex));
        }
    }

    private void transferDirectory(Long userId,
                                   String nasPath,
                                   DccFileCategoryDO templateCategory,
                                   DccControlledFileNasTransferReqVO reqVO,
                                   Snapshot snapshot,
                                   TransferRuntime runtime,
                                   DccControlledFileNasTransferRespVO result) {
        DirectoryResolution directoryResolution;
        try {
            directoryResolution = ensureDirectoryPath(nasPath, snapshot, runtime, result);
        } catch (IllegalStateException ex) {
            addFailure(result, nasPath, "directory", ex.getMessage());
            return;
        }
        FileNasListRespVO listing;
        try {
            listing = nasBrowserService.listFiles(nasPath);
        } catch (Exception ex) {
            addFailure(result, nasPath, "list", resolveMessage(ex));
            return;
        }

        List<FileNasListRespVO.Item> files = listing.getItems().stream()
                .filter(item -> !Boolean.TRUE.equals(item.getDir()))
                .toList();
        if (!files.isEmpty()) {
            CategoryResolution categoryResolution;
            try {
                categoryResolution = ensureCategoryForDirectory(templateCategory, directoryResolution.directory(), snapshot, runtime, result);
            } catch (IllegalStateException ex) {
                for (FileNasListRespVO.Item file : files) {
                    addFailure(result, file.getPath(), "category", ex.getMessage());
                }
                categoryResolution = null;
            }
            if (categoryResolution != null) {
                for (FileNasListRespVO.Item file : files) {
                    transferFile(userId, file, categoryResolution, reqVO, result);
                }
            }
        }

        for (FileNasListRespVO.Item childDirectory : listing.getItems()) {
            if (!Boolean.TRUE.equals(childDirectory.getDir())) {
                continue;
            }
            transferDirectory(userId, childDirectory.getPath(), templateCategory, reqVO, snapshot, runtime, result);
        }
    }

    private void transferFile(Long userId,
                              FileNasListRespVO.Item file,
                              CategoryResolution categoryResolution,
                              DccControlledFileNasTransferReqVO reqVO,
                              DccControlledFileNasTransferRespVO result) {
        NasFileReadResult sourceFile;
        try {
            sourceFile = nasBrowserService.readFile(file.getPath());
        } catch (Exception ex) {
            addFailure(result, file.getPath(), "read", resolveMessage(ex));
            return;
        }
        try {
            Long originalFileId = fileService.createFileAndReturnId(
                    sourceFile.bytes(),
                    sourceFile.name(),
                    ORIGINAL_DIRECTORY,
                    sourceFile.contentType()
            );
            DccControlledFileSubmitReqVO submitReqVO = new DccControlledFileSubmitReqVO();
            submitReqVO.setCategoryId(categoryResolution.category().getId());
            submitReqVO.setDirectoryId(categoryResolution.directoryId());
            submitReqVO.setOriginalFileId(originalFileId);
            submitReqVO.setFileName(sourceFile.name());
            submitReqVO.setFileNumber(fileNumberOf(sourceFile.name()));
            submitReqVO.setVersionNo("V1.0");
            submitReqVO.setEffectiveDate(reqVO.getEffectiveDate());
            submitReqVO.setRemark("NAS transfer source: " + file.getPath());
            workflowService.submitControlledFileWithoutApproval(userId, submitReqVO);
            result.setCreatedFileCount(result.getCreatedFileCount() + 1);
            if (DccControlledFilePreviewKindEnum.resolve(sourceFile.name(), sourceFile.contentType())
                    == DccControlledFilePreviewKindEnum.DOWNLOAD_ONLY) {
                result.setSkippedPreviewOnlyCount(result.getSkippedPreviewOnlyCount() + 1);
            }
        } catch (ServiceException ex) {
            addFailure(result, file.getPath(), "submit", ex.getMessage());
        } catch (Exception ex) {
            addFailure(result, file.getPath(), "submit", resolveMessage(ex));
        }
    }

    private DccFileCategoryDO requireTemplateCategory(Long templateCategoryId) {
        DccFileCategoryDO category = categoryMapper.selectById(templateCategoryId);
        if (category == null || !Boolean.TRUE.equals(category.getActive())) {
            throw new IllegalStateException("template category missing or inactive: " + templateCategoryId);
        }
        return category;
    }

    private DirectoryResolution ensureDirectoryPath(String nasPath,
                                                    Snapshot snapshot,
                                                    TransferRuntime runtime,
                                                    DccControlledFileNasTransferRespVO result) {
        String normalizedPath = normalizePath(nasPath);
        Long parentId = null;
        DccFileDirectoryDO current = null;
        StringBuilder builtPath = new StringBuilder();
        for (String segment : normalizedPath.split("/")) {
            if (builtPath.length() > 0) {
                builtPath.append('/');
            }
            builtPath.append(segment);
            List<DccFileDirectoryDO> candidates = snapshot.directoriesByParentAndName()
                    .getOrDefault(directoryKey(parentId, segment), List.of());
            if (candidates.size() > 1) {
                throw new IllegalStateException("duplicate dcc directory: " + builtPath);
            }
            if (candidates.size() == 1) {
                current = candidates.get(0);
                if (runtime.markReusedDirectory(current.getId())) {
                    result.setReusedDirectoryCount(result.getReusedDirectoryCount() + 1);
                }
            } else {
                current = DccFileDirectoryDO.builder()
                        .parentId(parentId)
                        .code(DIRECTORY_CODE_PREFIX + sha1(normalizedPathOf(builtPath.toString())))
                        .name(segment)
                        .active(Boolean.TRUE)
                        .sort(snapshot.nextDirectorySort(parentId))
                        .remark("Created from NAS transfer")
                        .build();
                directoryMapper.insert(current);
                cloneDirectoryAccessRules(parentId, current.getId(), snapshot);
                snapshot.addDirectory(current);
                if (runtime.markCreatedDirectory(current.getId())) {
                    result.setCreatedDirectoryCount(result.getCreatedDirectoryCount() + 1);
                }
            }
            parentId = current.getId();
        }
        return new DirectoryResolution(current);
    }

    private CategoryResolution ensureCategoryForDirectory(DccFileCategoryDO templateCategory,
                                                          DccFileDirectoryDO directory,
                                                          Snapshot snapshot,
                                                          TransferRuntime runtime,
                                                          DccControlledFileNasTransferRespVO result) {
        List<DccFileCategoryDO> candidates = snapshot.categoriesByDirectoryAndName()
                .getOrDefault(categoryKey(directory.getId(), directory.getName()), List.of());
        if (candidates.size() > 1) {
            throw new IllegalStateException("duplicate dcc category: " + directory.getName());
        }
        if (candidates.size() == 1) {
            if (runtime.markReusedCategory(candidates.get(0).getId())) {
                result.setReusedCategoryCount(result.getReusedCategoryCount() + 1);
            }
            return new CategoryResolution(candidates.get(0), directory.getId());
        }

        DccFileCategoryDO created = DccFileCategoryDO.builder()
                .code(CATEGORY_CODE_PREFIX + sha1(buildDirectoryPath(directory.getId(), snapshot.directoriesById())))
                .name(directory.getName())
                .parentId(null)
                .active(Boolean.TRUE)
                .sort(snapshot.nextCategorySort())
                .source(CATEGORY_SOURCE)
                .remark("Created from NAS transfer")
                .description(templateCategory.getDescription())
                .distributionRequired(templateCategory.getDistributionRequired())
                .trainingRequired(templateCategory.getTrainingRequired())
                .build();
        categoryMapper.insert(created);
        DccCategoryDirectoryBindingDO binding = DccCategoryDirectoryBindingDO.builder()
                .categoryId(created.getId())
                .directoryId(directory.getId())
                .active(Boolean.TRUE)
                .build();
        categoryDirectoryBindingMapper.insert(binding);
        cloneTemplateGovernance(templateCategory.getId(), created.getId(), snapshot);
        snapshot.addCategory(created, binding);
        if (runtime.markCreatedCategory(created.getId())) {
            result.setCreatedCategoryCount(result.getCreatedCategoryCount() + 1);
        }
        return new CategoryResolution(created, directory.getId());
    }

    private void cloneDirectoryAccessRules(Long parentId, Long newDirectoryId, Snapshot snapshot) {
        if (parentId == null) {
            return;
        }
        List<DccDirectoryAccessRuleDO> parentRules = snapshot.directoryAccessRulesByDirectoryId()
                .getOrDefault(parentId, List.of());
        for (DccDirectoryAccessRuleDO parentRule : parentRules) {
            DccDirectoryAccessRuleDO cloned = DccDirectoryAccessRuleDO.builder()
                    .directoryId(newDirectoryId)
                    .subjectType(parentRule.getSubjectType())
                    .subjectId(parentRule.getSubjectId())
                    .canQuery(parentRule.getCanQuery())
                    .canPreview(parentRule.getCanPreview())
                    .canDownload(parentRule.getCanDownload())
                    .active(parentRule.getActive())
                    .changeReason(parentRule.getChangeReason())
                    .build();
            directoryAccessRuleMapper.insert(cloned);
            snapshot.addDirectoryAccessRule(cloned);
        }
    }

    private void cloneTemplateGovernance(Long templateCategoryId, Long newCategoryId, Snapshot snapshot) {
        for (DccFileCategoryPermissionRuleDO rule : snapshot.permissionRulesByCategoryId()
                .getOrDefault(templateCategoryId, List.of())) {
            permissionRuleMapper.insert(DccFileCategoryPermissionRuleDO.builder()
                    .categoryId(newCategoryId)
                    .actionType(rule.getActionType())
                    .subjectType(rule.getSubjectType())
                    .subjectId(rule.getSubjectId())
                    .active(rule.getActive())
                    .remark(rule.getRemark())
                    .build());
        }
        for (DccFileCategoryDistributionRuleDO rule : snapshot.distributionRulesByCategoryId()
                .getOrDefault(templateCategoryId, List.of())) {
            distributionRuleMapper.insert(DccFileCategoryDistributionRuleDO.builder()
                    .categoryId(newCategoryId)
                    .departmentId(rule.getDepartmentId())
                    .distributionMedium(rule.getDistributionMedium())
                    .active(rule.getActive())
                    .build());
        }
        for (DccFileCategoryTrainingRuleDO rule : snapshot.trainingRulesByCategoryId()
                .getOrDefault(templateCategoryId, List.of())) {
            trainingRuleMapper.insert(DccFileCategoryTrainingRuleDO.builder()
                    .categoryId(newCategoryId)
                    .departmentId(rule.getDepartmentId())
                    .active(rule.getActive())
                    .build());
        }
        for (DccCategoryApprovalRouteDO route : snapshot.routesByCategoryId().getOrDefault(templateCategoryId, List.of())) {
            DccCategoryApprovalRouteDO clonedRoute = DccCategoryApprovalRouteDO.builder()
                    .categoryId(newCategoryId)
                    .versionNo(route.getVersionNo())
                    .active(route.getActive())
                    .effectiveTime(route.getEffectiveTime())
                    .remark(route.getRemark())
                    .build();
            routeMapper.insert(clonedRoute);
            for (DccCategoryApprovalRouteNodeDO node : snapshot.routeNodesByRouteId().getOrDefault(route.getId(), List.of())) {
                routeNodeMapper.insert(DccCategoryApprovalRouteNodeDO.builder()
                        .routeId(clonedRoute.getId())
                        .stageNo(node.getStageNo())
                        .stageCode(node.getStageCode())
                        .stageName(node.getStageName())
                        .stageOrder(node.getStageOrder())
                        .candidateSourceType(node.getCandidateSourceType())
                        .candidateSourceId(node.getCandidateSourceId())
                        .candidateSourceIds(node.getCandidateSourceIds())
                        .approveMethod(node.getApproveMethod())
                        .approveRatio(node.getApproveRatio())
                        .requireAllApprovals(node.getRequireAllApprovals())
                        .required(node.getRequired())
                        .sort(node.getSort())
                        .build());
            }
        }
    }

    private List<String> collapseSelectedRoots(List<String> selectedNasPaths) {
        List<String> normalized = selectedNasPaths.stream()
                .map(this::normalizePath)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .sorted(Comparator.comparingInt(String::length))
                .toList();
        List<String> collapsed = new ArrayList<>();
        for (String candidate : normalized) {
            boolean covered = collapsed.stream()
                    .anyMatch(parent -> candidate.equals(parent) || candidate.startsWith(parent + "/"));
            if (!covered) {
                collapsed.add(candidate);
            }
        }
        return collapsed;
    }

    private String normalizePath(String rawPath) {
        String normalized = StrUtil.trimToEmpty(rawPath).replace("\\", "/");
        List<String> parts = new ArrayList<>();
        for (String token : normalized.split("/")) {
            String clean = StrUtil.trimToEmpty(token);
            if (StrUtil.isBlank(clean) || ".".equals(clean)) {
                continue;
            }
            if ("..".equals(clean)) {
                if (!parts.isEmpty()) {
                    parts.remove(parts.size() - 1);
                }
                continue;
            }
            parts.add(clean);
        }
        return String.join("/", parts);
    }

    private String fileNumberOf(String fileName) {
        String cleanName = StrUtil.nullToEmpty(fileName).trim();
        int index = cleanName.lastIndexOf('.');
        return index > 0 ? cleanName.substring(0, index) : cleanName;
    }

    private String buildDirectoryPath(Long directoryId, Map<Long, DccFileDirectoryDO> directoriesById) {
        LinkedHashSet<String> segments = new LinkedHashSet<>();
        DccFileDirectoryDO current = directoriesById.get(directoryId);
        List<String> reversed = new ArrayList<>();
        while (current != null) {
            reversed.add(current.getName());
            current = current.getParentId() == null ? null : directoriesById.get(current.getParentId());
        }
        for (int i = reversed.size() - 1; i >= 0; i--) {
            segments.add(reversed.get(i));
        }
        return String.join("/", segments);
    }

    private String directoryKey(Long parentId, String name) {
        return String.valueOf(parentId) + "::" + StrUtil.nullToEmpty(name).trim();
    }

    private String categoryKey(Long directoryId, String name) {
        return String.valueOf(directoryId) + "::" + StrUtil.nullToEmpty(name).trim();
    }

    private String normalizedPathOf(String value) {
        return value.replace("\\", "/");
    }

    private String resolveMessage(Exception ex) {
        return StrUtil.blankToDefault(ex.getMessage(), ex.getClass().getSimpleName());
    }

    private void addFailure(DccControlledFileNasTransferRespVO result, String nasPath, String stage, String reason) {
        DccControlledFileNasTransferRespVO.FailureItem item = new DccControlledFileNasTransferRespVO.FailureItem();
        item.setNasPath(nasPath);
        item.setStage(stage);
        item.setReason(reason);
        result.getFailures().add(item);
        result.setFailedFileCount(result.getFailedFileCount() + 1);
    }

    private String sha1(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8))).toUpperCase();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-1 unavailable", ex);
        }
    }

    private record DirectoryResolution(DccFileDirectoryDO directory) {
    }

    private record CategoryResolution(DccFileCategoryDO category, Long directoryId) {
    }

    static final class TransferRuntime {
        private final Set<Long> createdDirectoryIds = new HashSet<>();
        private final Set<Long> reusedDirectoryIds = new HashSet<>();
        private final Set<Long> createdCategoryIds = new HashSet<>();
        private final Set<Long> reusedCategoryIds = new HashSet<>();

        boolean markCreatedDirectory(Long directoryId) {
            return createdDirectoryIds.add(directoryId);
        }

        boolean markReusedDirectory(Long directoryId) {
            return !createdDirectoryIds.contains(directoryId) && reusedDirectoryIds.add(directoryId);
        }

        boolean markCreatedCategory(Long categoryId) {
            return createdCategoryIds.add(categoryId);
        }

        boolean markReusedCategory(Long categoryId) {
            return !createdCategoryIds.contains(categoryId) && reusedCategoryIds.add(categoryId);
        }
    }

    static final class Snapshot {
        private final Map<String, List<DccFileDirectoryDO>> directoriesByParentAndName = new LinkedHashMap<>();
        private final Map<Long, DccFileDirectoryDO> directoriesById = new LinkedHashMap<>();
        private final Map<Long, List<DccDirectoryAccessRuleDO>> directoryAccessRulesByDirectoryId = new LinkedHashMap<>();
        private final Map<String, List<DccFileCategoryDO>> categoriesByDirectoryAndName = new LinkedHashMap<>();
        private final Map<Long, Integer> nextDirectorySortByParent = new HashMap<>();
        private final Map<Long, Long> categoryBindingDirectoryId = new HashMap<>();
        private final Map<Long, List<DccFileCategoryPermissionRuleDO>> permissionRulesByCategoryId = new LinkedHashMap<>();
        private final Map<Long, List<DccFileCategoryDistributionRuleDO>> distributionRulesByCategoryId = new LinkedHashMap<>();
        private final Map<Long, List<DccFileCategoryTrainingRuleDO>> trainingRulesByCategoryId = new LinkedHashMap<>();
        private final Map<Long, List<DccCategoryApprovalRouteDO>> routesByCategoryId = new LinkedHashMap<>();
        private final Map<Long, List<DccCategoryApprovalRouteNodeDO>> routeNodesByRouteId = new LinkedHashMap<>();
        private int nextCategorySort;

        static Snapshot load(List<DccFileDirectoryDO> directories,
                             List<DccDirectoryAccessRuleDO> directoryAccessRules,
                             List<DccFileCategoryDO> categories,
                             List<DccCategoryDirectoryBindingDO> bindings,
                             List<DccFileCategoryPermissionRuleDO> permissionRules,
                             List<DccFileCategoryDistributionRuleDO> distributionRules,
                             List<DccFileCategoryTrainingRuleDO> trainingRules,
                             List<DccCategoryApprovalRouteDO> routes,
                             List<DccCategoryApprovalRouteNodeDO> routeNodes) {
            Snapshot snapshot = new Snapshot();
            for (DccFileDirectoryDO directory : directories) {
                snapshot.addDirectory(directory);
            }
            for (DccDirectoryAccessRuleDO rule : directoryAccessRules) {
                snapshot.addDirectoryAccessRule(rule);
            }
            snapshot.nextCategorySort = categories.stream()
                    .map(DccFileCategoryDO::getSort)
                    .filter(Objects::nonNull)
                    .max(Integer::compareTo)
                    .orElse(0);
            Map<Long, Long> bindingMap = bindings.stream()
                    .filter(item -> Boolean.TRUE.equals(item.getActive()))
                    .collect(Collectors.toMap(DccCategoryDirectoryBindingDO::getCategoryId, DccCategoryDirectoryBindingDO::getDirectoryId,
                            (left, right) -> left));
            snapshot.categoryBindingDirectoryId.putAll(bindingMap);
            for (DccFileCategoryDO category : categories) {
                Long directoryId = bindingMap.get(category.getId());
                if (directoryId == null) {
                    continue;
                }
                snapshot.categoriesByDirectoryAndName
                        .computeIfAbsent(snapshot.categoryKey(directoryId, category.getName()), key -> new ArrayList<>())
                        .add(category);
            }
            permissionRules.forEach(rule -> snapshot.permissionRulesByCategoryId
                    .computeIfAbsent(rule.getCategoryId(), key -> new ArrayList<>()).add(rule));
            distributionRules.forEach(rule -> snapshot.distributionRulesByCategoryId
                    .computeIfAbsent(rule.getCategoryId(), key -> new ArrayList<>()).add(rule));
            trainingRules.forEach(rule -> snapshot.trainingRulesByCategoryId
                    .computeIfAbsent(rule.getCategoryId(), key -> new ArrayList<>()).add(rule));
            routes.forEach(route -> snapshot.routesByCategoryId
                    .computeIfAbsent(route.getCategoryId(), key -> new ArrayList<>()).add(route));
            routeNodes.forEach(node -> snapshot.routeNodesByRouteId
                    .computeIfAbsent(node.getRouteId(), key -> new ArrayList<>()).add(node));
            return snapshot;
        }

        void addDirectory(DccFileDirectoryDO directory) {
            directoriesById.put(directory.getId(), directory);
            directoriesByParentAndName
                    .computeIfAbsent(directoryKey(directory.getParentId(), directory.getName()), key -> new ArrayList<>())
                    .add(directory);
            int next = Math.max(nextDirectorySortByParent.getOrDefault(directory.getParentId(), 0),
                    directory.getSort() == null ? 0 : directory.getSort());
            nextDirectorySortByParent.put(directory.getParentId(), next);
        }

        void addDirectoryAccessRule(DccDirectoryAccessRuleDO rule) {
            directoryAccessRulesByDirectoryId
                    .computeIfAbsent(rule.getDirectoryId(), key -> new ArrayList<>())
                    .add(rule);
        }

        void addCategory(DccFileCategoryDO category, DccCategoryDirectoryBindingDO binding) {
            categoryBindingDirectoryId.put(category.getId(), binding.getDirectoryId());
            categoriesByDirectoryAndName
                    .computeIfAbsent(categoryKey(binding.getDirectoryId(), category.getName()), key -> new ArrayList<>())
                    .add(category);
        }

        int nextDirectorySort(Long parentId) {
            int next = nextDirectorySortByParent.getOrDefault(parentId, 0) + 1;
            nextDirectorySortByParent.put(parentId, next);
            return next;
        }

        int nextCategorySort() {
            nextCategorySort += 1;
            return nextCategorySort;
        }

        Map<String, List<DccFileDirectoryDO>> directoriesByParentAndName() {
            return directoriesByParentAndName;
        }

        Map<Long, DccFileDirectoryDO> directoriesById() {
            return directoriesById;
        }

        Map<Long, List<DccDirectoryAccessRuleDO>> directoryAccessRulesByDirectoryId() {
            return directoryAccessRulesByDirectoryId;
        }

        Map<String, List<DccFileCategoryDO>> categoriesByDirectoryAndName() {
            return categoriesByDirectoryAndName;
        }

        Map<Long, List<DccFileCategoryPermissionRuleDO>> permissionRulesByCategoryId() {
            return permissionRulesByCategoryId;
        }

        Map<Long, List<DccFileCategoryDistributionRuleDO>> distributionRulesByCategoryId() {
            return distributionRulesByCategoryId;
        }

        Map<Long, List<DccFileCategoryTrainingRuleDO>> trainingRulesByCategoryId() {
            return trainingRulesByCategoryId;
        }

        Map<Long, List<DccCategoryApprovalRouteDO>> routesByCategoryId() {
            return routesByCategoryId;
        }

        Map<Long, List<DccCategoryApprovalRouteNodeDO>> routeNodesByRouteId() {
            return routeNodesByRouteId;
        }

        private String directoryKey(Long parentId, String name) {
            return String.valueOf(parentId) + "::" + StrUtil.nullToEmpty(name).trim();
        }

        private String categoryKey(Long directoryId, String name) {
            return String.valueOf(directoryId) + "::" + StrUtil.nullToEmpty(name).trim();
        }
    }
}
