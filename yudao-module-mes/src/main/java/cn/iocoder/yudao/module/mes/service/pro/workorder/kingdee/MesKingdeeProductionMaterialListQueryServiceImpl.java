package cn.iocoder.yudao.module.mes.service.pro.workorder.kingdee;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.workorder.vo.kingdee.MesKingdeeProductionMaterialListPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.workorder.vo.kingdee.MesKingdeeProductionMaterialListRespVO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesKingdeeProductionMaterialListMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class MesKingdeeProductionMaterialListQueryServiceImpl
        implements MesKingdeeProductionMaterialListQueryService {

    @Resource
    private MesKingdeeProductionMaterialListMapper productionMaterialListMapper;

    @Override
    public PageResult<MesKingdeeProductionMaterialListRespVO> getPage(
            MesKingdeeProductionMaterialListPageReqVO pageReqVO) {
        return BeanUtils.toBean(productionMaterialListMapper.selectPage(pageReqVO),
                MesKingdeeProductionMaterialListRespVO.class);
    }

}
