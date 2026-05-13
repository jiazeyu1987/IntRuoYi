package cn.iocoder.yudao.module.dcc.dal.dataobject.file;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DCC controlled file.
 */
@TableName("dcc_controlled_file")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DccControlledFileDO extends BaseDO {

    @TableId
    private Long id;
    private Long categoryId;
    private Long directoryId;
    private Long originalFileId;
    private Long stampedFileId;
    private String title;
    private String versionNo;
    private LocalDate effectiveDate;
    private String remark;
    private String status;
    private Long requesterId;
    private String processInstanceId;
    private String processDefinitionKey;
    private LocalDateTime submittedTime;
    private LocalDateTime approvedTime;
    private LocalDateTime rejectedTime;
    private LocalDateTime stampedTime;
    private String rejectReason;

}
