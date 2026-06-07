package cn.iocoder.yudao.module.mdm.api.product;

import cn.iocoder.yudao.module.mdm.api.product.dto.MdmProductRespDTO;
import cn.iocoder.yudao.module.mdm.api.product.dto.MdmProductShowroomSyncReqDTO;

import java.util.List;

public interface MdmProductApi {

    MdmProductRespDTO getProduct(Long id);

    MdmProductRespDTO getProductByProductCode(String productCode);

    MdmProductRespDTO getEnabledDccProduct(Long id);

    MdmProductRespDTO getEnabledDccProductByDccProductCode(String dccProductCode);

    List<MdmProductRespDTO> listSimpleProducts(String status, Boolean requireDccProductCode, String keyword);

    MdmProductRespDTO saveProductFromShowroom(MdmProductShowroomSyncReqDTO reqDTO);

}
