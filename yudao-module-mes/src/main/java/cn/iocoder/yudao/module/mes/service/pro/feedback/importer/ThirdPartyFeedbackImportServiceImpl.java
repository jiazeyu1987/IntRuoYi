package cn.iocoder.yudao.module.mes.service.pro.feedback.importer;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackImportRecordMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FILE_EMPTY;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_FILE_TYPE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_FEEDBACK_IMPORT_ROW_DUPLICATE;
import static cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO.ATTRIBUTION_STATUS_PENDING;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;

@Service
@Validated
public class ThirdPartyFeedbackImportServiceImpl implements ThirdPartyFeedbackImportService {

    @Resource
    private ThirdPartyFeedbackExcelParser parser;
    @Resource
    private MesProFeedbackImportRecordMapper importRecordMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ThirdPartyFeedbackImportResult importWorkbook(MultipartFile file) {
        validateFile(file);
        byte[] fileBytes = getFileBytes(file);
        String sourceFileSha256 = sha256Hex(fileBytes);
        ThirdPartyFeedbackExcelParseResult parseResult = parser.parse(new java.io.ByteArrayInputStream(fileBytes));
        List<Long> importRecordIds = new ArrayList<>();
        for (ThirdPartyFeedbackExcelRow row : parseResult.rows()) {
            if (importRecordMapper.selectBySourceFingerprint(sourceFileSha256, row.sheetName(), row.rowNo()) != null) {
                throw exception(PRO_FEEDBACK_IMPORT_ROW_DUPLICATE, row.sheetName(), row.rowNo());
            }
            MesProFeedbackImportRecordDO record = MesProFeedbackImportRecordDO.builder()
                    .sourceFileName(StrUtil.blankToDefault(file.getOriginalFilename(), "third-party-feedback.xlsx"))
                    .sourceFileSha256(sourceFileSha256)
                    .sheetName(row.sheetName())
                    .rowNo(row.rowNo())
                    .feedbackId(0L)
                    .attributionStatus(ATTRIBUTION_STATUS_PENDING)
                    .taskCode(row.taskCode())
                    .workOrderCode(row.workOrderCode())
                    .itemCode(row.itemCode())
                    .processCode(row.processCode())
                    .sourcePayloadJson(JsonUtils.toJsonString(toPayload(row)))
                    .scheduleOrderId(null)
                    .scheduleOrderProcessId(null)
                    .candidateCount(null)
                    .remark(buildTraceRemark(row))
                    .build();
            importRecordMapper.insert(record);
            importRecordIds.add(record.getId());
        }

        ThirdPartyFeedbackImportResult result = new ThirdPartyFeedbackImportResult();
        result.setSheetCount(parseResult.sheetCount());
        result.setImportedCount(importRecordIds.size());
        result.setPendingCount(importRecordIds.size());
        result.setSubmittedCount(0);
        result.setFeedbackCodes(List.of());
        result.setImportRecordIds(importRecordIds);
        return result;
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw exception(PRO_FEEDBACK_IMPORT_FILE_EMPTY);
        }
        String originalFilename = StrUtil.blankToDefault(file.getOriginalFilename(), "");
        if (!StrUtil.endWithIgnoreCase(originalFilename, ".xlsx")) {
            throw exception(PRO_FEEDBACK_IMPORT_FILE_TYPE_INVALID);
        }
    }

    private byte[] getFileBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (Exception ex) {
            throw exception(PRO_FEEDBACK_IMPORT_FILE_EMPTY);
        }
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String buildTraceRemark(ThirdPartyFeedbackExcelRow row) {
        return StrUtil.format("third-party import file row: sheet={}, row={}, userName={}, resourceGroup={}, resource={}, mold={}, dept={}",
                row.sheetName(), row.rowNo(), row.feedbackUserName(), row.resourceGroup(), row.resourceName(), row.moldCode(), row.department());
    }

    private ThirdPartyFeedbackImportPayload toPayload(ThirdPartyFeedbackExcelRow row) {
        ThirdPartyFeedbackImportPayload payload = new ThirdPartyFeedbackImportPayload();
        payload.setSheetName(row.sheetName());
        payload.setRowNo(row.rowNo());
        payload.setFeedbackTime(row.feedbackTime());
        payload.setFeedbackUserCode(row.feedbackUserCode());
        payload.setFeedbackUserName(row.feedbackUserName());
        payload.setApproverName(row.approverName());
        payload.setWorkOrderCode(row.workOrderCode());
        payload.setResourceGroup(row.resourceGroup());
        payload.setResourceName(row.resourceName());
        payload.setTaskCode(row.taskCode());
        payload.setItemCode(row.itemCode());
        payload.setItemName(row.itemName());
        payload.setSpecification(row.specification());
        payload.setMoldCode(row.moldCode());
        payload.setProcessCode(row.processCode());
        payload.setProcessName(row.processName());
        payload.setDepartment(row.department());
        payload.setFeedbackQuantity(row.feedbackQuantity());
        return payload;
    }
}
