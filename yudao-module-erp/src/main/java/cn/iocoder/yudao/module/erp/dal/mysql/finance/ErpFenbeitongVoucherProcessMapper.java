package cn.iocoder.yudao.module.erp.dal.mysql.finance;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFenbeitongVoucherProcessDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ErpFenbeitongVoucherProcessMapper
        extends BaseMapperX<ErpFenbeitongVoucherProcessDO> {

    default ErpFenbeitongVoucherProcessDO selectByIdempotencyKey(String idempotencyKey) {
        return selectOne(new LambdaQueryWrapperX<ErpFenbeitongVoucherProcessDO>()
                .eq(ErpFenbeitongVoucherProcessDO::getIdempotencyKey, idempotencyKey));
    }

    default ErpFenbeitongVoucherProcessDO selectBySourceId(String sourceId) {
        return selectOne(new LambdaQueryWrapperX<ErpFenbeitongVoucherProcessDO>()
                .eq(ErpFenbeitongVoucherProcessDO::getSourceSystem, "FENBEITONG")
                .eq(ErpFenbeitongVoucherProcessDO::getSourceType, "REIMBURSEMENT")
                .eq(ErpFenbeitongVoucherProcessDO::getSourceId, sourceId));
    }

}
