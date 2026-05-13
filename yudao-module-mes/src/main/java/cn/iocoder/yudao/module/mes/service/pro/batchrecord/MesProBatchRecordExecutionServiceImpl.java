package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCellValueVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionCreateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionSaveDraftReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordTemplateDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordTemplateMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_BATCH_RECORD_TEMPLATE_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_WORK_ORDER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_BATCH_CODE_REQUIRED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_STATUS_INVALID;

@Service
public class MesProBatchRecordExecutionServiceImpl implements MesProBatchRecordExecutionService {

    private static final int EXECUTION_STATUS_DRAFT = 0;
    private static final int EXECUTION_STATUS_SUBMITTED = 1;
    private static final DateTimeFormatter EXECUTION_CODE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    @Resource
    private MesProBatchRecordExecutionMapper executionMapper;
    @Resource
    private MesProBatchRecordTemplateMapper templateMapper;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordExecutionCreateRespVO createBatchRecordExecution(MesProBatchRecordExecutionCreateReqVO reqVO) {
        MesProBatchRecordTemplateDO template = templateMapper.selectById(reqVO.getTemplateId());
        if (template == null) {
            throw exception(PRO_BATCH_RECORD_TEMPLATE_NOT_EXISTS);
        }
        MesProWorkOrderDO workOrder = workOrderMapper.selectById(reqVO.getWorkOrderId());
        if (workOrder == null) {
            throw exception(PRO_WORK_ORDER_NOT_EXISTS);
        }
        String batchCode = StrUtil.trim(reqVO.getBatchCode());
        if (StrUtil.isBlank(batchCode)) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_BATCH_CODE_REQUIRED);
        }

        MesProBatchRecordExecutionDO execution = MesProBatchRecordExecutionDO.builder()
                .executionCode("BRE-PENDING-" + System.nanoTime())
                .templateId(template.getId())
                .templateCode(template.getTemplateCode())
                .templateName(template.getTemplateName())
                .workOrderId(workOrder.getId())
                .workOrderCode(workOrder.getCode())
                .batchCode(batchCode)
                .status(EXECUTION_STATUS_DRAFT)
                .sheetLayoutJson(template.getSheetLayoutJson())
                .metaJson(template.getMetaJson())
                .cellValuesJson("[]")
                .remark(null)
                .build();
        executionMapper.insert(execution);

        String executionCode = buildExecutionCode(execution.getId());
        executionMapper.updateById(new MesProBatchRecordExecutionDO()
                .setId(execution.getId())
                .setExecutionCode(executionCode));

        return new MesProBatchRecordExecutionCreateRespVO()
                .setId(execution.getId())
                .setExecutionCode(executionCode)
                .setStatus(EXECUTION_STATUS_DRAFT);
    }

    @Override
    public PageResult<MesProBatchRecordExecutionRespVO> getBatchRecordExecutionPage(MesProBatchRecordExecutionPageReqVO pageReqVO) {
        PageResult<MesProBatchRecordExecutionDO> pageResult = executionMapper.selectPage(pageReqVO);
        return new PageResult<>(buildRespList(pageResult.getList()), pageResult.getTotal());
    }

    @Override
    public MesProBatchRecordExecutionRespVO getBatchRecordExecution(Long id) {
        MesProBatchRecordExecutionDO execution = executionMapper.selectById(id);
        if (execution == null) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_NOT_EXISTS);
        }
        return buildResp(execution);
    }

    @Override
    public void saveBatchRecordExecutionDraft(MesProBatchRecordExecutionSaveDraftReqVO reqVO) {
        MesProBatchRecordExecutionDO execution = getDraftExecution(reqVO.getId());
        MesProBatchRecordExecutionDO update = new MesProBatchRecordExecutionDO()
                .setId(execution.getId())
                .setCellValuesJson(JsonUtils.toJsonString(reqVO.getCellValues()))
                .setRemark(reqVO.getRemark());
        executionMapper.updateById(update);
    }

    @Override
    public void submitBatchRecordExecution(Long id) {
        MesProBatchRecordExecutionDO execution = getDraftExecution(id);
        executionMapper.updateById(new MesProBatchRecordExecutionDO()
                .setId(execution.getId())
                .setStatus(EXECUTION_STATUS_SUBMITTED));
    }

    private MesProBatchRecordExecutionDO getDraftExecution(Long id) {
        MesProBatchRecordExecutionDO execution = executionMapper.selectById(id);
        if (execution == null) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_NOT_EXISTS);
        }
        if (!Integer.valueOf(EXECUTION_STATUS_DRAFT).equals(execution.getStatus())) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_STATUS_INVALID);
        }
        return execution;
    }

    private List<MesProBatchRecordExecutionRespVO> buildRespList(List<MesProBatchRecordExecutionDO> list) {
        List<MesProBatchRecordExecutionRespVO> result = new ArrayList<>(list.size());
        for (MesProBatchRecordExecutionDO execution : list) {
            result.add(buildPageResp(execution));
        }
        return result;
    }

    private MesProBatchRecordExecutionRespVO buildResp(MesProBatchRecordExecutionDO execution) {
        MesProBatchRecordExecutionRespVO respVO = BeanUtils.toBean(execution, MesProBatchRecordExecutionRespVO.class);
        respVO.setCellValues(JsonUtils.parseArray(execution.getCellValuesJson(), MesProBatchRecordExecutionCellValueVO.class));
        return respVO;
    }

    private MesProBatchRecordExecutionRespVO buildPageResp(MesProBatchRecordExecutionDO execution) {
        return BeanUtils.toBean(execution, MesProBatchRecordExecutionRespVO.class);
    }

    private String buildExecutionCode(Long id) {
        return "BRE" + LocalDateTime.now().format(EXECUTION_CODE_TIME_FORMATTER)
                + String.format(Locale.ROOT, "%04d", id % 10000);
    }
}
