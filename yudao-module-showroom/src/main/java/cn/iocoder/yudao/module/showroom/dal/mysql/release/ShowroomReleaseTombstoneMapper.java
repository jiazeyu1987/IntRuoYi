package cn.iocoder.yudao.module.showroom.dal.mysql.release;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.showroom.dal.dataobject.release.ShowroomReleaseTombstoneDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ShowroomReleaseTombstoneMapper extends BaseMapperX<ShowroomReleaseTombstoneDO> {

    default ShowroomReleaseTombstoneDO selectByResource(String resourceType, String resourceKey) {
        return selectOne(new LambdaQueryWrapperX<ShowroomReleaseTombstoneDO>()
                .eq(ShowroomReleaseTombstoneDO::getResourceType, resourceType)
                .eq(ShowroomReleaseTombstoneDO::getResourceKey, resourceKey)
                .last("LIMIT 1"));
    }

    default ShowroomReleaseTombstoneDO selectByScopedResource(Long tenantId, String siteKey, String stage,
                                                             String resourceType, String resourceKey) {
        return selectOne(new LambdaQueryWrapperX<ShowroomReleaseTombstoneDO>()
                .eq(ShowroomReleaseTombstoneDO::getTenantId, tenantId)
                .eq(ShowroomReleaseTombstoneDO::getSiteKey, siteKey)
                .eq(ShowroomReleaseTombstoneDO::getStage, stage)
                .eq(ShowroomReleaseTombstoneDO::getResourceType, resourceType)
                .eq(ShowroomReleaseTombstoneDO::getResourceKey, resourceKey)
                .last("LIMIT 1"));
    }

    default int deleteByResource(String resourceType, String resourceKey) {
        return delete(new LambdaQueryWrapperX<ShowroomReleaseTombstoneDO>()
                .eq(ShowroomReleaseTombstoneDO::getResourceType, resourceType)
                .eq(ShowroomReleaseTombstoneDO::getResourceKey, resourceKey));
    }

    default int deleteByScopedResource(Long tenantId, String siteKey, String stage, String resourceType,
                                       String resourceKey) {
        return delete(new LambdaQueryWrapperX<ShowroomReleaseTombstoneDO>()
                .eq(ShowroomReleaseTombstoneDO::getTenantId, tenantId)
                .eq(ShowroomReleaseTombstoneDO::getSiteKey, siteKey)
                .eq(ShowroomReleaseTombstoneDO::getStage, stage)
                .eq(ShowroomReleaseTombstoneDO::getResourceType, resourceType)
                .eq(ShowroomReleaseTombstoneDO::getResourceKey, resourceKey));
    }
}
