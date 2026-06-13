package cn.iocoder.yudao.module.mes.service.pro.workorder.kingdee;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.workorder.vo.kingdee.MesKingdeeProductionMaterialListPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.workorder.vo.kingdee.MesKingdeeProductionMaterialListRespVO;
import jakarta.validation.Valid;

public interface MesKingdeeProductionMaterialListQueryService {

    PageResult<MesKingdeeProductionMaterialListRespVO> getPage(
            @Valid MesKingdeeProductionMaterialListPageReqVO pageReqVO);

}
