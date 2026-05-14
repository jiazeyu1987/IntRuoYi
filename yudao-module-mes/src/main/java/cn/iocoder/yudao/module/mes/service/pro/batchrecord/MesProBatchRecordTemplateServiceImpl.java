package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportCommitReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportCommitRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportParseRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplatePageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateUpdateReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordImportDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordTemplateDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordImportMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordTemplateMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_IMPORT_CANDIDATE_EMPTY;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_IMPORT_COMMIT_EMPTY;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_IMPORT_FILE_EXTENSION_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_IMPORT_FILE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_IMPORT_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_IMPORT_STATUS_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_IMPORT_TABLE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_TEMPLATE_CODE_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_TEMPLATE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_PROCESS_NOT_EXISTS;

@Service
public class MesProBatchRecordTemplateServiceImpl
        implements MesProBatchRecordTemplateService, MesProBatchRecordTemplateImportService {

    private static final int PARSE_STATUS_PREPARE = 0;
    private static final int PARSE_STATUS_SUCCESS = 1;
    private static final int PARSE_STATUS_FAILED = 2;
    private static final int PARSE_STATUS_COMMITTED = 3;

    private static final DateTimeFormatter IMPORT_NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    @Resource
    private MesProBatchRecordImportMapper importMapper;
    @Resource
    private MesProBatchRecordTemplateMapper templateMapper;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesProBatchRecordWordParser wordParser;

    @Override
    public MesProBatchRecordTemplateImportParseRespVO parseImportPreview(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw exception(PRO_BATCH_RECORD_IMPORT_FILE_REQUIRED);
        }
        return parseImportPreview(file.getOriginalFilename(), file.getBytes());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordTemplateImportParseRespVO parseImportPreview(String originalFileName, byte[] content) {
        String fileName = Objects.toString(originalFileName, "").trim();
        if (fileName.isEmpty() || content == null || content.length == 0) {
            throw exception(PRO_BATCH_RECORD_IMPORT_FILE_REQUIRED);
        }

        String extension = resolveExtension(fileName);
        MesProBatchRecordImportDO importDO = MesProBatchRecordImportDO.builder()
                .importNo(buildImportNo())
                .sourceFileName(fileName)
                .sourceExtension(extension)
                .parseStatus(PARSE_STATUS_PREPARE)
                .tableCount(0)
                .selectedCount(0)
                .committed(Boolean.FALSE)
                .build();
        importMapper.insert(importDO);
        try {
            List<MesProBatchRecordWordParser.ParsedTable> parsedTables = wordParser.parse(fileName, content);
            if (CollUtil.isEmpty(parsedTables)) {
                throw exception(PRO_BATCH_RECORD_IMPORT_CANDIDATE_EMPTY);
            }

            List<MesProBatchRecordTemplateImportParseRespVO.Candidate> candidates = new ArrayList<>(parsedTables.size());
            for (MesProBatchRecordWordParser.ParsedTable table : parsedTables) {
                candidates.add(new MesProBatchRecordTemplateImportParseRespVO.Candidate()
                        .setId(null)
                        .setTemplateCode(buildTemplateCode(importDO.getImportNo(), table.getSourceTableIndex()))
                        .setTemplateName(table.getTemplateName())
                        .setImportId(importDO.getId())
                        .setSort(table.getSourceTableIndex())
                        .setStatus(CommonStatusEnum.DISABLE.getStatus())
                        .setProcessId(null)
                        .setProcessName(null)
                        .setProductName(table.getProductName())
                        .setSourceTableIndex(table.getSourceTableIndex())
                        .setTableTitle(table.getTitle())
                        .setRowCount(table.getRowCount())
                        .setColumnCount(table.getColumnCount())
                        .setSheetLayoutJson(table.getSheetLayoutJson())
                        .setMetaJson(table.getMetaJson())
                        .setRemark(""));
            }

            MesProBatchRecordTemplateImportParseRespVO response = new MesProBatchRecordTemplateImportParseRespVO()
                    .setImportId(importDO.getId())
                    .setImportNo(importDO.getImportNo())
                    .setSourceFileName(fileName)
                    .setSourceExtension(extension)
                    .setTableCount(candidates.size())
                    .setCandidates(candidates);

            importDO.setParseStatus(PARSE_STATUS_SUCCESS);
            importDO.setTableCount(candidates.size());
            importDO.setSelectedCount(0);
            importDO.setRawParseJson(JsonUtils.toJsonString(response));
            importMapper.updateById(importDO);
            return response;
        } catch (java.io.IOException ex) {
            importDO.setParseStatus(PARSE_STATUS_FAILED);
            importDO.setErrorMessage(ex.getMessage());
            importMapper.updateById(importDO);
            throw new IllegalStateException("Failed to parse batch record document", ex);
        } catch (RuntimeException ex) {
            importDO.setParseStatus(PARSE_STATUS_FAILED);
            importDO.setErrorMessage(ex.getMessage());
            importMapper.updateById(importDO);
            throw ex;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordTemplateImportCommitRespVO commitImport(MesProBatchRecordTemplateImportCommitReqVO reqVO) {
        MesProBatchRecordImportDO importDO = importMapper.selectById(reqVO.getImportId());
        if (importDO == null) {
            throw exception(PRO_BATCH_RECORD_IMPORT_NOT_EXISTS);
        }
        if (CollUtil.isEmpty(reqVO.getSelectedTableIndexes())) {
            throw exception(PRO_BATCH_RECORD_IMPORT_COMMIT_EMPTY);
        }
        if (!Objects.equals(importDO.getParseStatus(), PARSE_STATUS_SUCCESS) || Boolean.TRUE.equals(importDO.getCommitted())) {
            throw exception(PRO_BATCH_RECORD_IMPORT_STATUS_INVALID);
        }

        MesProBatchRecordTemplateImportParseRespVO parseResp =
                JsonUtils.parseObject(importDO.getRawParseJson(), MesProBatchRecordTemplateImportParseRespVO.class);
        Map<Integer, MesProBatchRecordTemplateImportParseRespVO.Candidate> candidateMap = new LinkedHashMap<>();
        for (MesProBatchRecordTemplateImportParseRespVO.Candidate candidate : parseResp.getCandidates()) {
            candidateMap.put(candidate.getSourceTableIndex(), candidate);
        }

        List<Long> createdIds = new ArrayList<>();
        for (Integer selectedTableIndex : reqVO.getSelectedTableIndexes()) {
            MesProBatchRecordTemplateImportParseRespVO.Candidate candidate = candidateMap.get(selectedTableIndex);
            if (candidate == null) {
                throw exception(PRO_BATCH_RECORD_IMPORT_TABLE_NOT_EXISTS);
            }
            validateTemplateCodeUnique(null, candidate.getTemplateCode());
            MesProBatchRecordTemplateDO template = MesProBatchRecordTemplateDO.builder()
                    .templateCode(candidate.getTemplateCode())
                    .templateName(candidate.getTemplateName())
                    .importId(importDO.getId())
                    .sort(candidate.getSort())
                    .status(candidate.getStatus())
                    .processId(candidate.getProcessId())
                    .productName(candidate.getProductName())
                    .sourceTableIndex(candidate.getSourceTableIndex())
                    .tableTitle(candidate.getTableTitle())
                    .sheetLayoutJson(candidate.getSheetLayoutJson())
                    .metaJson(candidate.getMetaJson())
                    .remark(candidate.getRemark())
                    .build();
            templateMapper.insert(template);
            createdIds.add(template.getId());
        }

        importDO.setCommitted(Boolean.TRUE);
        importDO.setParseStatus(PARSE_STATUS_COMMITTED);
        importDO.setSelectedCount(createdIds.size());
        importMapper.updateById(importDO);
        return new MesProBatchRecordTemplateImportCommitRespVO()
                .setCreatedIds(createdIds)
                .setCreatedCount(createdIds.size());
    }

    @Override
    public PageResult<MesProBatchRecordTemplateRespVO> getBatchRecordTemplatePage(MesProBatchRecordTemplatePageReqVO pageReqVO) {
        PageResult<MesProBatchRecordTemplateDO> pageResult = templateMapper.selectPage(pageReqVO);
        return new PageResult<>(buildRespList(pageResult.getList()), pageResult.getTotal());
    }

    @Override
    public MesProBatchRecordTemplateRespVO getBatchRecordTemplate(Long id) {
        MesProBatchRecordTemplateDO template = templateMapper.selectById(id);
        if (template == null) {
            throw exception(PRO_BATCH_RECORD_TEMPLATE_NOT_EXISTS);
        }
        return buildRespList(List.of(template)).get(0);
    }

    @Override
    public void updateBatchRecordTemplate(MesProBatchRecordTemplateUpdateReqVO reqVO) {
        MesProBatchRecordTemplateDO existing = templateMapper.selectById(reqVO.getId());
        if (existing == null) {
            throw exception(PRO_BATCH_RECORD_TEMPLATE_NOT_EXISTS);
        }
        validateTemplateCodeUnique(reqVO.getId(), reqVO.getTemplateCode());
        validateProcessExists(reqVO.getProcessId());

        MesProBatchRecordTemplateDO update = new MesProBatchRecordTemplateDO();
        update.setId(reqVO.getId());
        update.setTemplateCode(reqVO.getTemplateCode());
        update.setTemplateName(reqVO.getTemplateName());
        update.setSort(reqVO.getSort());
        update.setStatus(reqVO.getStatus());
        update.setProcessId(reqVO.getProcessId());
        update.setProductName(reqVO.getProductName());
        update.setRemark(reqVO.getRemark());
        templateMapper.updateById(update);
    }

    @Override
    public void deleteBatchRecordTemplate(Long id) {
        if (templateMapper.selectById(id) == null) {
            throw exception(PRO_BATCH_RECORD_TEMPLATE_NOT_EXISTS);
        }
        templateMapper.deleteById(id);
    }

    private List<MesProBatchRecordTemplateRespVO> buildRespList(List<MesProBatchRecordTemplateDO> list) {
        Map<Long, MesProProcessDO> processMap = new LinkedHashMap<>();
        for (MesProBatchRecordTemplateDO item : list) {
            if (item.getProcessId() != null && !processMap.containsKey(item.getProcessId())) {
                processMap.put(item.getProcessId(), processMapper.selectById(item.getProcessId()));
            }
        }
        List<MesProBatchRecordTemplateRespVO> result = new ArrayList<>(list.size());
        for (MesProBatchRecordTemplateDO item : list) {
            MesProBatchRecordTemplateRespVO respVO = BeanUtils.toBean(item, MesProBatchRecordTemplateRespVO.class);
            MesProProcessDO process = processMap.get(item.getProcessId());
            if (process != null) {
                respVO.setProcessName(process.getName());
            }
            result.add(respVO);
        }
        return result;
    }

    private void validateTemplateCodeUnique(Long id, String templateCode) {
        MesProBatchRecordTemplateDO duplicate = templateMapper.selectByTemplateCode(templateCode);
        if (duplicate != null && ObjUtil.notEqual(duplicate.getId(), id)) {
            throw exception(PRO_BATCH_RECORD_TEMPLATE_CODE_DUPLICATE);
        }
    }

    private void validateProcessExists(Long processId) {
        if (processId != null && processMapper.selectById(processId) == null) {
            throw exception(PRO_PROCESS_NOT_EXISTS);
        }
    }

    private String resolveExtension(String fileName) {
        String lowerName = fileName.toLowerCase(Locale.ROOT);
        if (lowerName.endsWith(".docx")) {
            return ".docx";
        }
        if (lowerName.endsWith(".doc")) {
            return ".doc";
        }
        throw exception(PRO_BATCH_RECORD_IMPORT_FILE_EXTENSION_INVALID);
    }

    private String buildImportNo() {
        return "BRI" + LocalDateTime.now().format(IMPORT_NO_FORMATTER);
    }

    private String buildTemplateCode(String importNo, Integer sourceTableIndex) {
        return String.format(Locale.ROOT, "%s-%03d", importNo, sourceTableIndex);
    }
}
