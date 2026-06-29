package cn.iocoder.yudao.module.system.service.dept;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.system.dal.dataobject.dept.PostDO;
import cn.iocoder.yudao.module.system.dal.mysql.dept.PostMapper;
import jakarta.annotation.Resource;
import lombok.Data;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class PostConfigPackageServiceImpl implements PostConfigPackageService {

    private static final String PACKAGE_VERSION = "1";

    @Resource
    private PostMapper postMapper;

    @Override
    public byte[] exportPackage() {
        PostConfigPackage payload = new PostConfigPackage();
        payload.setPackageVersion(PACKAGE_VERSION);
        payload.setPosts(postMapper.selectList().stream()
                .sorted(Comparator.comparing(PostDO::getSort).thenComparing(PostDO::getId))
                .map(this::toItem)
                .toList());
        return JsonUtils.toJsonByte(payload);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void importPackage(byte[] content) {
        PostConfigPackage payload = JsonUtils.parseObject(content, PostConfigPackage.class);
        validatePayload(payload);
        for (PostConfigItem item : payload.getPosts()) {
            validateItem(item);
            PostDO existing = postMapper.selectByCode(item.getCode());
            if (existing == null) {
                PostDO post = new PostDO();
                post.setName(item.getName());
                post.setCode(item.getCode());
                post.setSort(item.getSort());
                post.setStatus(item.getStatus());
                post.setRemark(item.getRemark());
                postMapper.insert(post);
                continue;
            }
            existing.setName(item.getName());
            existing.setSort(item.getSort());
            existing.setStatus(item.getStatus());
            existing.setRemark(item.getRemark());
            postMapper.updateById(existing);
        }
    }

    private PostConfigItem toItem(PostDO post) {
        PostConfigItem item = new PostConfigItem();
        item.setCode(post.getCode());
        item.setName(post.getName());
        item.setSort(post.getSort());
        item.setStatus(post.getStatus());
        item.setRemark(post.getRemark());
        return item;
    }

    private void validatePayload(PostConfigPackage payload) {
        if (payload == null) {
            throw new IllegalArgumentException("Invalid post config package JSON");
        }
        if (!PACKAGE_VERSION.equals(payload.getPackageVersion())) {
            throw new IllegalArgumentException("Unsupported post config package version: " + payload.getPackageVersion());
        }
        if (payload.getPosts() == null) {
            throw new IllegalArgumentException("Post config package posts cannot be null");
        }
    }

    private void validateItem(PostConfigItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Post config package contains null post");
        }
        if (!StringUtils.hasText(item.getCode())) {
            throw new IllegalArgumentException("Post config package missing post code");
        }
        if (!StringUtils.hasText(item.getName())) {
            throw new IllegalArgumentException("Post config package missing post name for code=" + item.getCode());
        }
        if (item.getSort() == null) {
            throw new IllegalArgumentException("Post config package missing post sort for code=" + item.getCode());
        }
        if (item.getStatus() == null) {
            throw new IllegalArgumentException("Post config package missing post status for code=" + item.getCode());
        }
    }

    @Data
    public static class PostConfigPackage {
        private String packageVersion;
        private List<PostConfigItem> posts = new ArrayList<>();
    }

    @Data
    public static class PostConfigItem {
        private String code;
        private String name;
        private Integer sort;
        private Integer status = CommonStatusEnum.ENABLE.getStatus();
        private String remark;
    }
}
