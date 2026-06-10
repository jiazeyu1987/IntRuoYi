package cn.iocoder.yudao.module.mes.service.pro.feedback;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportAttributeReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportCandidateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportRecordPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord.MesProFeedbackImportRecordRespVO;

import java.util.List;

public interface MesProFeedbackImportRecordService {

    PageResult<MesProFeedbackImportRecordRespVO> getImportRecordPage(MesProFeedbackImportRecordPageReqVO reqVO);

    List<MesProFeedbackImportCandidateRespVO> getAttributionCandidates(Long importRecordId);

    Long attributeImportRecord(MesProFeedbackImportAttributeReqVO reqVO);
}
