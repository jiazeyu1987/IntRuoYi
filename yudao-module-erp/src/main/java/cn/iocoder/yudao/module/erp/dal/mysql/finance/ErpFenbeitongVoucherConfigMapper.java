package cn.iocoder.yudao.module.erp.dal.mysql.finance;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFenbeitongVoucherConfigDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ErpFenbeitongVoucherConfigMapper
        extends BaseMapperX<ErpFenbeitongVoucherConfigDO> {

    default ErpFenbeitongVoucherConfigDO selectByConfigKey(String configKey) {
        return selectOne(
                new LambdaQueryWrapperX<ErpFenbeitongVoucherConfigDO>()
                        .eq(ErpFenbeitongVoucherConfigDO::getConfigKey,
                                configKey));
    }

}
