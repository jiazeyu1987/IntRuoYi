package cn.iocoder.yudao.module.dcc.service.category;

import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccFileTypeTaxonomySaveReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileTypeTaxonomyDO;

import java.util.List;

public interface DccFileTypeTaxonomyAdminService {

    Long createTaxonomy(DccFileTypeTaxonomySaveReqVO reqVO);

    void updateTaxonomy(DccFileTypeTaxonomySaveReqVO reqVO);

    void deleteTaxonomy(Long id);

    List<DccFileTypeTaxonomyDO> getTaxonomyList();

    DccFileTypeTaxonomyPath resolveActivePath(Long id);
}
