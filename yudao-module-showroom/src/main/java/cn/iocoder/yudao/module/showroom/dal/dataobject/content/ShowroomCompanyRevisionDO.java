package cn.iocoder.yudao.module.showroom.dal.dataobject.content;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import cn.iocoder.yudao.framework.tenant.core.aop.TenantIgnore;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

@TableName("showroom_company_revision")
@TenantIgnore
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShowroomCompanyRevisionDO extends BaseDO {

    @TableId
    private Long id;

    private Long companyId;

    private Integer revisionNo;

    private String status;

    private String developmentHistory;

    private String parkIntroduction;

    private String incubationPlatform;

    private String subsidiaryOverview;

    private String stockInfo;

    private String coverImage;

    private String coreManufacturingCapability;

    private String honorsAwards;

    private Long submittedBy;

    private Long approvedBy;

    private LocalDateTime publishedAt;

}
