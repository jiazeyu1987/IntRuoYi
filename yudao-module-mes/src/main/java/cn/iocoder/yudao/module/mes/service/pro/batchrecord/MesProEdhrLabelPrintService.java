package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrLabelInstancePageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrLabelInstanceRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrLabelPreviewReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrLabelPreviewRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrLabelTemplateActivateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrLabelTemplateCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrLabelTemplatePageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrLabelTemplateRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrPrintTaskConfirmReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrPrintTaskCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrPrintTaskMarkFailedReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrPrintTaskPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrPrintTaskRespVO;

public interface MesProEdhrLabelPrintService {

    PageResult<MesProEdhrLabelTemplateRespVO> getLabelTemplatePage(MesProEdhrLabelTemplatePageReqVO reqVO);

    MesProEdhrLabelTemplateRespVO createLabelTemplate(MesProEdhrLabelTemplateCreateReqVO reqVO);

    MesProEdhrLabelTemplateRespVO activateLabelTemplate(MesProEdhrLabelTemplateActivateReqVO reqVO);

    PageResult<MesProEdhrLabelInstanceRespVO> getLabelPage(MesProEdhrLabelInstancePageReqVO reqVO);

    MesProEdhrLabelPreviewRespVO previewLabel(MesProEdhrLabelPreviewReqVO reqVO);

    PageResult<MesProEdhrPrintTaskRespVO> getPrintTaskPage(MesProEdhrPrintTaskPageReqVO reqVO);

    MesProEdhrPrintTaskRespVO createPrintTask(MesProEdhrPrintTaskCreateReqVO reqVO);

    MesProEdhrPrintTaskRespVO markPrintTaskFailed(MesProEdhrPrintTaskMarkFailedReqVO reqVO);

    MesProEdhrPrintTaskRespVO confirmPrintTask(MesProEdhrPrintTaskConfirmReqVO reqVO);
}
