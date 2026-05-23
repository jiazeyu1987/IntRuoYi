package cn.iocoder.yudao.module.showroom.dal.mysql.release;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.showroom.dal.dataobject.release.ShowroomReleaseAssetDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ShowroomReleaseAssetMapper extends BaseMapperX<ShowroomReleaseAssetDO> {

    default ShowroomReleaseAssetDO selectByAssetIdAndContentHash(String assetId, String contentHash) {
        return selectOne(new LambdaQueryWrapperX<ShowroomReleaseAssetDO>()
                .eq(ShowroomReleaseAssetDO::getAssetId, assetId)
                .eq(ShowroomReleaseAssetDO::getContentHash, contentHash)
                .last("LIMIT 1"));
    }
}
