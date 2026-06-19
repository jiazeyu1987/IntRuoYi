package cn.iocoder.yudao.module.mes.dal.redis.md.autocode;

import cn.iocoder.yudao.module.mes.dal.redis.RedisKeyConstants;
import jakarta.annotation.Resource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * MES 编码规则的 Redis DAO
 *
 * @author 瑛泰源码
 */
@Repository
public class MesMdAutoCodeRedisDAO {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 递增序号（带初始值和循环）
     *
     * @param keySuffix key 后缀（不包含 prefix）
     * @param duration 过期时间
     * @param step 步长
     * @param start 起始值（仅在 key 不存在时使用）
     * @return 递增后的值
     */
    public Long increment(String keySuffix, Duration duration, Supplier<Long> initialValueSupplier, Integer step) {
        String key = RedisKeyConstants.AUTO_CODE + keySuffix;

        String currentValue = stringRedisTemplate.opsForValue().get(key);
        if (currentValue == null) {
            Long initialValue = initialValueSupplier.get();
            Boolean success = stringRedisTemplate.opsForValue().setIfAbsent(key, String.valueOf(initialValue));
            if (Boolean.TRUE.equals(success)) {
                if (duration != null) {
                    stringRedisTemplate.expire(key, duration);
                }
                return initialValue;
            }
        }

        // 情况二：key 已存在，递增
        Long value = stringRedisTemplate.opsForValue().increment(key, step);
        if (duration != null) {
            stringRedisTemplate.expire(key, duration);
        }
        return value;
    }

}
