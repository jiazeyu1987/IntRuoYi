package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class FenbeitongPerson {

    String id;
    String name;
    String code;
    String thirdId;
    String departmentId;
    String departmentName;
    String departmentCode;
    String thirdDepartmentId;

}
