package cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.tenant.core.aop.TenantIgnore;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesKingdeeProductionOrderSyncRecordDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface MesKingdeeProductionOrderSyncRecordMapper extends BaseMapperX<MesKingdeeProductionOrderSyncRecordDO> {

    default MesKingdeeProductionOrderSyncRecordDO selectBySourceKey(String sourceFid, String sourceMaterialNumber) {
        return selectOne(MesKingdeeProductionOrderSyncRecordDO::getSourceFid, sourceFid,
                MesKingdeeProductionOrderSyncRecordDO::getSourceMaterialNumber, sourceMaterialNumber);
    }

    default MesKingdeeProductionOrderSyncRecordDO selectByWorkOrderId(Long workOrderId) {
        return selectOne(MesKingdeeProductionOrderSyncRecordDO::getWorkOrderId, workOrderId);
    }

    @TenantIgnore
    @Select("SELECT id, source_fid, source_bill_no, source_material_number, work_order_id, create_time, update_time, creator, updater, deleted, tenant_id "
            + "FROM mes_kingdee_production_order_sync_record "
            + "WHERE source_fid = #{sourceFid} AND source_material_number = #{sourceMaterialNumber} AND deleted = b'0' "
            + "LIMIT 1")
    MesKingdeeProductionOrderSyncRecordDO selectBySourceKeyIgnoreTenant(String sourceFid, String sourceMaterialNumber);

}
