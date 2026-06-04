package cn.iocoder.yudao.module.dcc.dal.mysql.file;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileMasterDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface DccControlledFileMasterMapper extends BaseMapperX<DccControlledFileMasterDO> {

    default DccControlledFileMasterDO selectByCategoryIdAndFileName(Long categoryId, String fileName) {
        return selectOne(DccControlledFileMasterDO::getCategoryId, categoryId,
                DccControlledFileMasterDO::getFileName, fileName);
    }

    @Select("""
            SELECT id,
                   category_id,
                   file_name,
                   file_number,
                   current_active_controlled_file_id,
                   status,
                   create_time,
                   update_time,
                   creator,
                   updater,
                   deleted
            FROM dcc_controlled_file_master
            WHERE category_id = #{categoryId}
              AND file_name = #{fileName}
              AND deleted = b'1'
            LIMIT 1
            """)
    DccControlledFileMasterDO selectDeletedByCategoryIdAndFileName(@Param("categoryId") Long categoryId,
                                                                   @Param("fileName") String fileName);

    @Update("""
            UPDATE dcc_controlled_file_master
            SET deleted = b'0',
                file_number = #{fileNumber},
                current_active_controlled_file_id = NULL,
                status = #{status},
                update_time = NOW()
            WHERE id = #{id}
              AND category_id = #{categoryId}
              AND file_name = #{fileName}
              AND deleted = b'1'
            """)
    int restoreDeletedNasMaster(@Param("id") Long id,
                                @Param("categoryId") Long categoryId,
                                @Param("fileName") String fileName,
                                @Param("fileNumber") String fileNumber,
                                @Param("status") String status);
}
