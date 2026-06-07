package cn.iocoder.yudao.module.mdm.api.product;

import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mdm.api.product.dto.MdmProductRespDTO;
import cn.iocoder.yudao.module.mdm.api.product.dto.MdmProductShowroomSyncReqDTO;
import cn.iocoder.yudao.module.mdm.dal.dataobject.product.MdmProductDO;
import cn.iocoder.yudao.module.mdm.service.product.MdmProductService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
public class MdmProductApiImpl implements MdmProductApi {

    @Resource
    private MdmProductService productService;

    @Override
    public MdmProductRespDTO getProduct(Long id) {
        return toRespDTO(productService.getProduct(id));
    }

    @Override
    public MdmProductRespDTO getProductByProductCode(String productCode) {
        return toRespDTO(productService.getProductByProductCode(productCode));
    }

    @Override
    public MdmProductRespDTO getEnabledDccProduct(Long id) {
        return toRespDTO(productService.getEnabledDccProduct(id));
    }

    @Override
    public MdmProductRespDTO getEnabledDccProductByDccProductCode(String dccProductCode) {
        return toRespDTO(productService.getEnabledDccProductByDccProductCode(dccProductCode));
    }

    @Override
    public List<MdmProductRespDTO> listSimpleProducts(String status, Boolean requireDccProductCode, String keyword) {
        return BeanUtils.toBean(productService.listSimpleProducts(status, requireDccProductCode, keyword),
                MdmProductRespDTO.class);
    }

    @Override
    public MdmProductRespDTO saveProductFromShowroom(MdmProductShowroomSyncReqDTO reqDTO) {
        return toRespDTO(productService.saveProductFromShowroom(reqDTO));
    }

    private MdmProductRespDTO toRespDTO(MdmProductDO product) {
        return product == null ? null : BeanUtils.toBean(product, MdmProductRespDTO.class);
    }

}
