package cn.iocoder.yudao.module.showroom.content.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.iocoder.yudao.module.mdm.api.product.MdmProductApi;
import cn.iocoder.yudao.module.mdm.api.product.dto.MdmProductRespDTO;
import cn.iocoder.yudao.module.mdm.api.product.dto.MdmProductShowroomSyncReqDTO;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomMdmProductMappingPreview;
import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomCompanyDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomProductDO;
import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomProductRevisionDO;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomCompanyMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomProductMapper;
import cn.iocoder.yudao.module.showroom.dal.mysql.content.ShowroomProductRevisionMapper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ShowroomMdmProductMappingService {

    private static final String ACTION_CREATE_FROM_SHOWROOM = "CREATE_FROM_SHOWROOM";
    private static final String ACTION_MATCH_BY_PRODUCT_CODE = "MATCH_BY_PRODUCT_CODE";
    private static final String ACTION_UPDATE_BOUND_MASTER = "UPDATE_BOUND_MASTER";
    private static final String ACTION_INVALID = "INVALID";

    private final ShowroomProductMapper productMapper;
    private final ShowroomProductRevisionMapper productRevisionMapper;
    private final ShowroomCompanyMapper companyMapper;
    private final ObjectProvider<MdmProductApi> productApiProvider;

    public ShowroomMdmProductMappingService(ShowroomProductMapper productMapper,
                                            ShowroomProductRevisionMapper productRevisionMapper,
                                            ShowroomCompanyMapper companyMapper,
                                            ObjectProvider<MdmProductApi> productApiProvider) {
        this.productMapper = productMapper;
        this.productRevisionMapper = productRevisionMapper;
        this.companyMapper = companyMapper;
        this.productApiProvider = productApiProvider;
    }

    public ShowroomMdmProductMappingPreview previewMapping() {
        return buildPreview(requireProductApi());
    }

    @Transactional(rollbackFor = Exception.class)
    public ShowroomMdmProductMappingPreview confirmMapping(String mappingHash) {
        if (StrUtil.isBlank(mappingHash)) {
            throw new IllegalStateException("SHOWROOM_MDM_MAPPING_HASH_REQUIRED: 展厅映射预览标识不能为空");
        }
        MdmProductApi productApi = requireProductApi();
        ShowroomMdmProductMappingPreview preview = buildPreview(productApi);
        if (!Objects.equals(preview.mappingHash(), mappingHash)) {
            throw new IllegalStateException("SHOWROOM_MDM_MAPPING_CHANGED: 展厅产品内容已变化，请重新预览");
        }
        if (preview.failureCount() > 0) {
            throw new IllegalStateException("SHOWROOM_MDM_MAPPING_HAS_FAILURES: 展厅映射存在失败行，请先修正");
        }
        for (ShowroomMdmProductMappingPreview.Row row : preview.rows()) {
            MdmProductRespDTO savedProduct = productApi.saveProductFromShowroom(MdmProductShowroomSyncReqDTO.builder()
                    .productMasterId(row.productMasterId())
                    .productCode(row.productCode())
                    .nameCn(row.nameCn())
                    .nameEn(row.nameEn())
                    .modelSpecification(row.modelSpecification())
                    .category(row.category())
                    .build());
            productMapper.updateById(ShowroomProductDO.builder()
                    .id(row.showroomProductId())
                    .productMasterId(savedProduct.getId())
                    .build());
        }
        return preview;
    }

    private ShowroomMdmProductMappingPreview buildPreview(MdmProductApi productApi) {
        List<ShowroomProductDO> products = productMapper.selectListOrdered();
        Map<String, Long> productCodeCounts = products.stream()
                .map(this::generatedProductCode)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(code -> code, LinkedHashMap::new, Collectors.counting()));
        List<ShowroomMdmProductMappingPreview.Row> rows = products.stream()
                .map(product -> buildPreviewRow(productApi, product, productCodeCounts))
                .toList();
        return summarize(rows);
    }

    private ShowroomMdmProductMappingPreview.Row buildPreviewRow(MdmProductApi productApi,
                                                                 ShowroomProductDO product,
                                                                 Map<String, Long> productCodeCounts) {
        ShowroomProductRevisionDO revision = productRevisionMapper.selectLatestByProductId(product.getId());
        String generatedProductCode = generatedProductCode(product);
        String nameCn = normalize(revision == null ? null : revision.getNameCn());
        String nameEn = normalize(revision == null ? null : revision.getNameEn());
        String modelSpecification = normalize(revision == null ? null : revision.getModelSpecification());
        OwnerCompanyResolution ownerCompany = resolveOwnerCompany(revision);
        String category = ownerCompany.displayName();
        String failure = validateRow(product, revision, generatedProductCode, nameCn, ownerCompany.failureReason(),
                productCodeCounts);
        if (failure != null) {
            return row(product, product.getProductMasterId(), generatedProductCode, nameCn, nameEn, modelSpecification,
                    category, ACTION_INVALID, failure);
        }
        if (product.getProductMasterId() != null) {
            MdmProductRespDTO boundProduct = productApi.getProduct(product.getProductMasterId());
            if (boundProduct == null) {
                return row(product, product.getProductMasterId(), generatedProductCode, nameCn, nameEn, modelSpecification,
                        category, ACTION_INVALID, "已绑定的产品主数据不存在");
            }
            String boundProductCode = normalize(boundProduct.getProductCode());
            if (boundProductCode == null) {
                return row(product, product.getProductMasterId(), generatedProductCode, nameCn, nameEn, modelSpecification,
                        category, ACTION_INVALID, "已绑定的产品主数据编码不能为空");
            }
            return row(product, boundProduct.getId(), boundProductCode, nameCn, nameEn, modelSpecification, category,
                    ACTION_UPDATE_BOUND_MASTER, null);
        }
        String productCode = generatedProductCode;
        MdmProductRespDTO existingProduct = productApi.getProductByProductCode(productCode);
        if (existingProduct == null) {
            return row(product, null, productCode, nameCn, nameEn, modelSpecification, category,
                    ACTION_CREATE_FROM_SHOWROOM, null);
        }
        return row(product, existingProduct.getId(), productCode, nameCn, nameEn, modelSpecification, category,
                ACTION_MATCH_BY_PRODUCT_CODE, null);
    }

    private String validateRow(ShowroomProductDO product, ShowroomProductRevisionDO revision, String productCode,
                               String nameCn, String ownerCompanyFailure, Map<String, Long> productCodeCounts) {
        if (product.getId() == null) {
            return "展厅产品 ID 不能为空";
        }
        if (revision == null) {
            return "展厅产品缺少版本内容";
        }
        if (productCode == null) {
            return "展厅产品编码不能为空";
        }
        if (productCodeCounts.getOrDefault(productCode, 0L) > 1) {
            return "展厅产品编码重复";
        }
        if (nameCn == null) {
            return "展厅产品中文名称不能为空";
        }
        if (ownerCompanyFailure != null) {
            return ownerCompanyFailure;
        }
        return null;
    }

    private OwnerCompanyResolution resolveOwnerCompany(ShowroomProductRevisionDO revision) {
        if (revision == null) {
            return new OwnerCompanyResolution(null, null);
        }
        if (revision.getOwnerCompanyId() == null) {
            return new OwnerCompanyResolution(null, null);
        }
        ShowroomCompanyDO company = companyMapper.selectById(revision.getOwnerCompanyId());
        if (company == null) {
            if (isYingtaiOwnerType(revision.getProductOwnerType())) {
                return resolveUniqueYingtaiOwnerCompany();
            }
            return new OwnerCompanyResolution(null, "展厅产品持证公司不存在");
        }
        String displayName = normalize(company.getDisplayName());
        if (displayName == null) {
            return new OwnerCompanyResolution(null, "展厅产品持证公司名称不能为空");
        }
        return new OwnerCompanyResolution(displayName, null);
    }

    private OwnerCompanyResolution resolveUniqueYingtaiOwnerCompany() {
        List<ShowroomCompanyDO> matches = companyMapper.selectListOrdered().stream()
                .filter(this::isYingtaiCompany)
                .toList();
        if (matches.isEmpty()) {
            return new OwnerCompanyResolution(null, "当前租户瑛泰公司不存在，无法解析持证公司");
        }
        if (matches.size() > 1) {
            return new OwnerCompanyResolution(null, "当前租户瑛泰公司不唯一，无法解析持证公司");
        }
        String displayName = normalize(matches.get(0).getDisplayName());
        if (displayName == null) {
            return new OwnerCompanyResolution(null, "当前租户瑛泰公司名称不能为空");
        }
        return new OwnerCompanyResolution(displayName, null);
    }

    private boolean isYingtaiCompany(ShowroomCompanyDO company) {
        if (company == null || !"MAIN".equalsIgnoreCase(text(company.getCompanyType()))) {
            return false;
        }
        String displayName = text(company.getDisplayName());
        String displayNameEn = text(company.getDisplayNameEn());
        String compareText = displayName + displayNameEn;
        return compareText.contains("瑛泰")
                || compareText.contains("盈泰")
                || compareText.toLowerCase().contains("yingtai")
                || compareText.toLowerCase().contains("int-medical");
    }

    private boolean isYingtaiOwnerType(String productOwnerType) {
        return "YINGTAI".equalsIgnoreCase(text(productOwnerType));
    }

    private ShowroomMdmProductMappingPreview summarize(List<ShowroomMdmProductMappingPreview.Row> rows) {
        int createCount = countAction(rows, ACTION_CREATE_FROM_SHOWROOM);
        int updateCount = countAction(rows, ACTION_UPDATE_BOUND_MASTER);
        int linkedCount = countAction(rows, ACTION_MATCH_BY_PRODUCT_CODE);
        int failureCount = countAction(rows, ACTION_INVALID);
        return new ShowroomMdmProductMappingPreview(mappingHash(rows), rows.size(), createCount, updateCount,
                linkedCount, failureCount, rows);
    }

    private int countAction(List<ShowroomMdmProductMappingPreview.Row> rows, String action) {
        return (int) rows.stream().filter(row -> action.equals(row.action())).count();
    }

    private ShowroomMdmProductMappingPreview.Row row(ShowroomProductDO product, Long productMasterId,
                                                     String productCode, String nameCn, String nameEn,
                                                     String modelSpecification, String category, String action,
                                                     String failureReason) {
        return new ShowroomMdmProductMappingPreview.Row(product.getId(), productMasterId, productCode, nameCn,
                nameEn, modelSpecification, category, action, failureReason);
    }

    private String mappingHash(List<ShowroomMdmProductMappingPreview.Row> rows) {
        String material = rows.stream()
                .map(row -> String.join("|",
                        text(row.showroomProductId()),
                        text(row.productMasterId()),
                        text(row.productCode()),
                        text(row.nameCn()),
                        text(row.nameEn()),
                        text(row.modelSpecification()),
                        text(row.category()),
                        text(row.action()),
                        text(row.failureReason())))
                .collect(Collectors.joining("\n"));
        return DigestUtil.sha256Hex(material);
    }

    private MdmProductApi requireProductApi() {
        MdmProductApi productApi = productApiProvider.getIfAvailable();
        if (productApi == null) {
            throw new IllegalStateException("SHOWROOM_REQUIRED_FIELD_MISSING: mdm product api is required");
        }
        return productApi;
    }

    private String normalize(String value) {
        return StrUtil.trimToNull(value);
    }

    private String generatedProductCode(ShowroomProductDO product) {
        return product == null || product.getId() == null ? null : "INT-" + product.getId();
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private record OwnerCompanyResolution(String displayName, String failureReason) {
    }

}
