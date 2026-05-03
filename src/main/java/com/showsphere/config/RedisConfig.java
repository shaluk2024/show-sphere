package com.showsphere.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * RedisConfig
 *
 * Redis is used for:
 * 1. Seat Locking - prevent double-booking (TTL: 5 min)
 *    Key pattern: "seat:lock:{showId}:{seatId}" → userId
 *
 * 2. Show Cache - cache show listings (TTL: 10 min)
 *    Key pattern: "show:cache:{showId}" → ShowDTO JSON
 *
 * 3. Booking Rate Limiting - prevent abuse
 *    Key pattern: "rate:limit:{userId}" → request count
 */
@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);

        // Keys: plain string
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());

        // Values: JSON (human-readable in Redis, works with Object types)
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());

        template.afterPropertiesSet();
        return template;
    }
}