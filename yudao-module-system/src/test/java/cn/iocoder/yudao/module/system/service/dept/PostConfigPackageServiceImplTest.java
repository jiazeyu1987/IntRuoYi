package cn.iocoder.yudao.module.system.service.dept;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import jakarta.annotation.Resource;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Import(PostConfigPackageServiceImpl.class)
class PostConfigPackageServiceImplTest extends BaseDbUnitTest {

    @Resource
    private PostConfigPackageServiceImpl postConfigPackageService;

    @Test
    void importPackage_shouldAllowEmptyPostsRoundTrip() {
        PostConfigPackageServiceImpl.PostConfigPackage payload = new PostConfigPackageServiceImpl.PostConfigPackage();
        payload.setPackageVersion("1");

        postConfigPackageService.importPackage(JsonUtils.toJsonByte(payload));

        String exported = new String(postConfigPackageService.exportPackage());
        assertEquals("{\"packageVersion\":\"1\",\"posts\":[]}", exported);
    }
}
