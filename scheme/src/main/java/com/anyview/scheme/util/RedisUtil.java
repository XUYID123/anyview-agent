package com.anyview.scheme.util;

import com.anyview.constants.QuestionRedisConstants;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * @author fzw
 * 缓存相关工具
 * @date 2022-09-25 15:59
 */
@Component
public class RedisUtil {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    public void hDelByKeyAndPreHkey(String key, String preHKey) {
        Set<String> keys = redisTemplate.<String, List>opsForHash().keys(QuestionRedisConstants.REDIS_LAB_PRACTICE_QUESTION_CACHE);
        keys.forEach(s -> {
            if (s.startsWith(preHKey)) {
                redisTemplate.opsForHash().delete(QuestionRedisConstants.REDIS_LAB_PRACTICE_QUESTION_CACHE, s);
            }
        });
    }

}
