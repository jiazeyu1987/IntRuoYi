package cn.iocoder.yudao.module.showroom.controller.display;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.showroom.controller.ShowroomApiRuntime;
import jakarta.annotation.security.PermitAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/showroom/display")
@Validated
public class ShowroomDisplayController {

    private final ShowroomApiRuntime runtime;

    @Autowired
    public ShowroomDisplayController(ShowroomApiRuntime runtime) {
        this.runtime = runtime;
    }

    @GetMapping("/home")
    public CommonResult<HomePayload> getHome() {
        return success(runtime.displayHome());
    }

    @GetMapping("/company")
    @PermitAll
    public CommonResult<CompanyPayload> getCompany() {
        return success(runtime.displayCompany());
    }

    @GetMapping("/hall/{hallId}")
    @PermitAll
    public CommonResult<HallPayload> getHall(@PathVariable("hallId") Long hallId) {
        return success(runtime.displayHall(hallId));
    }

    @GetMapping("/product/{productId}")
    @PermitAll
    public CommonResult<ProductPayload> getProduct(@PathVariable("productId") Long productId) {
        return success(runtime.displayProduct(productId));
    }

    @GetMapping("/narration")
    @PermitAll
    public CommonResult<NarrationPayload> getNarration(@RequestParam("targetType") String targetType,
                                                       @RequestParam("targetId") Long targetId,
                                                       @RequestParam("audienceType") String audienceType,
                                                       @RequestParam("language") String language) {
        return success(runtime.displayNarration(targetType, targetId, audienceType, language));
    }

    @GetMapping("/app-config")
    @PermitAll
    public CommonResult<AppConfigPayload> getAppConfig() {
        return success(runtime.displayAppConfig());
    }

    public record CompanySummary(Long id, String displayName, String description) {
    }

    public record DisplayCard(Long id, String nameCn, String nameEn, boolean incompleteFlag,
                              String previewImageUrl) {
    }

    public record PublicField(String label, String value) {
    }

    public record NarrationSummary(String targetType, Long targetId) {
    }

    public record HomePayload(CompanySummary companySummary, List<DisplayCard> hallEntries,
                              NarrationSummary narrationSummary) {
    }

    public record CompanyPayload(String title, String titleEn, String subtitleZh, String subtitleEn,
                                 String imageUrl, List<PublicField> publicProductFields,
                                 NarrationSummary narrationSummary) {
    }

    public record HallInfo(Long id, String nameCn, String description) {
    }

    public record HallPayload(HallInfo hall, List<DisplayCard> productCards, List<PublicField> publicProductFields,
                              NarrationSummary narrationSummary) {
    }

    public record ProductPayload(DisplayCard productCard, List<PublicField> publicProductFields,
                                 NarrationSummary narrationSummary) {
    }

    public record NarrationPayload(String text, String audioUrl) {
    }

    public record AppConfigPayload(AppConfigCompany company, List<AppConfigShowroom> showrooms) {
    }

    public record AppConfigCompany(Long companyId, String name, String nameEn, String homeImageUrl, String subtitleZh,
                                   String subtitleEn, String audioZhUrl, String audioEnUrl,
                                   List<PublicField> publicFields) {
    }

    public record AppConfigShowroom(Long hallId, String hallCode, String name, String nameEn, String description,
                                    String descriptionEn,
                                    String previewImageUrl, List<AppConfigProduct> products) {
    }

    public record AppConfigProduct(Long productId, String productCode, String nameCn, String nameEn,
                                   String previewImageUrl, String subtitleZh, String subtitleEn,
                                   String audioZhUrl, String audioEnUrl) {
    }

}
