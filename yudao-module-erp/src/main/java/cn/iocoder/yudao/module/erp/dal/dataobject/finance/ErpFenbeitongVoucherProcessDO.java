package cn.iocoder.yudao.module.erp.dal.dataobject.finance;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@TableName("erp_fenbeitong_voucher_process")
@KeySequence("erp_fenbeitong_voucher_process_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErpFenbeitongVoucherProcessDO extends BaseDO {

    public static final int STATUS_PROCESSING = 10;
    public static final int STATUS_SAVED = 20;
    public static final int STATUS_FAILED = 30;
    public static final int STATUS_RESULT_UNKNOWN = 40;

    @TableId
    private Long id;
    private String sourceSystem;
    private String sourceType;
    private String sourceId;
    private String sourceCode;
    private String idempotencyKey;
    private String contentHash;
    private Integer processStatus;
    private String processStage;
    private String marker;
    private String erpFid;
    private String erpNumber;
    private String erpDocumentStatus;
    private Integer errorCode;
    private String errorMessage;
    private String voucherPayload;

}
