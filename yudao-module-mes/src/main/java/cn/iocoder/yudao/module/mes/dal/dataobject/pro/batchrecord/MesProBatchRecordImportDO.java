package cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;
import lombok.experimental.Accessors;

@TableName("mes_pro_batch_record_import")
@KeySequence("mes_pro_batch_record_import_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class MesProBatchRecordImportDO extends BaseDO {

    @TableId
    private Long id;

    private String importNo;

    private String sourceFileName;

    private String sourceExtension;

    private Long sourceFileId;

    private Integer parseStatus;

    private Integer tableCount;

    private Integer selectedCount;

    private Boolean committed;

    private String rawParseJson;

    private String errorMessage;

    private String remark;
}
