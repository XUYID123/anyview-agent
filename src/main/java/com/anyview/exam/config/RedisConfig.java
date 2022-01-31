package com.anyview.exam.config;

import com.anyview.constants.ExamplanEnum;
import com.anyview.exam.cache.RedisListener;
import com.anyview.exam.constants.RedisConstants;
import com.anyview.exam.util.RedisUtil;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * @Author CZM
 * @create 2020/10/20 16:43
 */
@Configuration
public class RedisConfig {

    @Bean("redisTemplate")
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<String, Object>();
        template.setConnectionFactory(factory);
        Jackson2JsonRedisSerializer jackson2JsonRedisSerializer = new
                Jackson2JsonRedisSerializer(Object.class);
        ObjectMapper om = new ObjectMapper();
        om.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        om.activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance ,
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.WRAPPER_ARRAY);
        jackson2JsonRedisSerializer.setObjectMapper(om);
        StringRedisSerializer stringRedisSerializer = new StringRedisSerializer();

        // key采用String的序列化方式
        template.setKeySerializer(stringRedisSerializer);
        // hash的key也采用String的序列化方式
        template.setHashKeySerializer(stringRedisSerializer);
        // value序列化方式采用jackson
        template.setValueSerializer(jackson2JsonRedisSerializer);
        // hash的value序列化方式采用jackson
        template.setHashValueSerializer(jackson2JsonRedisSerializer);
        //必须执行这个函数,初始化RedisTemplate
        template.afterPropertiesSet();
        return template;
    }

    @Bean("redisTemplateString")
    public RedisTemplate<String, String> redisTemplateString(RedisConnectionFactory factory) {
        RedisTemplate<String, String> template = new RedisTemplate<String, String>();
        template.setConnectionFactory(factory);
        Jackson2JsonRedisSerializer jackson2JsonRedisSerializer = new
                Jackson2JsonRedisSerializer(Object.class);
        StringRedisSerializer stringRedisSerializer = new StringRedisSerializer();
        // key采用String的序列化方式
        template.setKeySerializer(stringRedisSerializer);
        // value序列化方式采用jackson
        template.setValueSerializer(jackson2JsonRedisSerializer);

        //必须执行这个函数,初始化RedisTemplate
        template.afterPropertiesSet();
        return template;
    }

    @Bean("examMessage")
    public MessageListenerAdapter setMessageListenerAdapter(RedisListener redisListener){
        return new MessageListenerAdapter(redisListener, RedisConstants.EXAM_REDIS_LISTENER_METHOD);
    }

    @Bean("questionPass")
    public MessageListenerAdapter messageQuestionPassListenerAdapter(RedisListener redisListener){
        return new MessageListenerAdapter(redisListener, RedisConstants.QUESTION_PASS_LISTENER_METHOD);
    }

    @Bean
    public RedisMessageListenerContainer setRedisMessageListenerContainer(RedisConnectionFactory redisConnectionFactory,
                                                                          @Qualifier("examMessage") MessageListenerAdapter setMessageListenerAdapter,
                                                                          @Qualifier("questionPass") MessageListenerAdapter messageQuestionPassListenerAdapter){
        RedisMessageListenerContainer messageListenerContainer=new RedisMessageListenerContainer();
        messageListenerContainer.setConnectionFactory(redisConnectionFactory);
        messageListenerContainer.addMessageListener(setMessageListenerAdapter, new PatternTopic(ExamplanEnum.EXAM_CHANNEL));
        messageListenerContainer.addMessageListener(messageQuestionPassListenerAdapter, new PatternTopic(ExamplanEnum.QUESTION_PASS_CHANNEL));
        return messageListenerContainer;
    }

    @Autowired
    public void initCount(RedisUtil redisUtil){
        // 初始化redis连接数，每次启动应用时将全部初始为0
        redisUtil.set(RedisConstants.ONLINE_STUDENT_COUNT, RedisConstants.COMMON_REDIS_INIT_VALUE);
        redisUtil.set(RedisConstants.ONLINE_TEACHER_COUNT, RedisConstants.COMMON_REDIS_INIT_VALUE);
        redisUtil.set(RedisConstants.ONLINE_SCHOOL_MANAGER_COUNT, RedisConstants.COMMON_REDIS_INIT_VALUE);
        redisUtil.set(RedisConstants.ONLINE_SUPER_MANAGER_COUNT, RedisConstants.COMMON_REDIS_INIT_VALUE);
    }
}