package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportCommitReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportCommitRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportParseRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplatePageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateUpdateReqVO;

public interface MesProBatchRecordTemplateService {

    MesProBatchRecordTemplateImportParseRespVO parseImportPreview(String originalFileName, byte[] content);

    MesProBatchRecordTemplateImportCommitRespVO commitImport(MesProBatchRecordTemplateImportCommitReqVO reqVO);

    PageResult<MesProBatchRecordTemplateRespVO> getBatchRecordTemplatePage(MesProBatchRecordTemplatePageReqVO pageReqVO);

    MesProBatchRecordTemplateRespVO getBatchRecordTemplate(Long id);

    void updateBatchRecordTemplate(MesProBatchRecordTemplateUpdateReqVO reqVO);

    void deleteBatchRecordTemplate(Long id);
}
