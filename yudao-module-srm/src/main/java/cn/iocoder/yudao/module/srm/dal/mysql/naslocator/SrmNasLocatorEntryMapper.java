package cn.iocoder.yudao.module.srm.dal.mysql.naslocator;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.srm.controller.admin.naslocator.vo.SrmNasLocatorPageReqVO;
import cn.iocoder.yudao.module.srm.dal.dataobject.naslocator.SrmNasLocatorEntryDO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SrmNasLocatorEntryMapper extends BaseMapperX<SrmNasLocatorEntryDO> {

    default PageResult<SrmNasLocatorEntryDO> selectFilePage(Long successTaskId, SrmNasLocatorPageReqVO reqVO) {
        Page<SrmNasLocatorEntryDO> page = Page.of(reqVO.getPageNo(), reqVO.getPageSize());
        IPage<SrmNasLocatorEntryDO> result = selectFilePage(page, successTaskId, reqVO.getKeyword());
        return new PageResult<>(result.getRecords(), result.getTotal());
    }

    IPage<SrmNasLocatorEntryDO> selectFilePage(IPage<SrmNasLocatorEntryDO> page,
                                               @Param("successTaskId") Long successTaskId,
                                               @Param("keyword") String keyword);

    default List<SrmNasLocatorEntryDO> selectListByRefreshTaskId(Long refreshTaskId) {
        return selectList(SrmNasLocatorEntryDO::getRefreshTaskId, refreshTaskId);
    }

    default int deleteByRefreshTaskId(Long refreshTaskId) {
        return delete(Wrappers.<SrmNasLocatorEntryDO>lambdaQuery()
                .eq(SrmNasLocatorEntryDO::getRefreshTaskId, refreshTaskId));
    }
}
