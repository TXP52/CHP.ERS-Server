//package com.chp.chpers.config.security.config;
//
//import lombok.RequiredArgsConstructor;
//import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
//import org.springframework.cache.CacheManager;
//import org.springframework.cache.annotation.EnableCaching;
//import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.context.annotation.Primary;
//import org.springframework.data.redis.cache.RedisCacheConfiguration;
//import org.springframework.data.redis.cache.RedisCacheManager;
//import org.springframework.data.redis.connection.RedisConnectionFactory;
//import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
//import org.springframework.data.redis.serializer.RedisSerializationContext;
//
//import java.time.Duration;
//import java.util.HashMap;
//import java.util.Map;
//
//@Configuration
//@EnableCaching
//@RequiredArgsConstructor
//public class CacheConfig {
//
//    @Bean
//    @Primary
//    @ConditionalOnProperty(name = "spring.redis.host")
//    public CacheManager redisCacheManager(RedisConnectionFactory redisConnectionFactory) {
//        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
//                .entryTtl(Duration.ofMinutes(10))
//                .serializeValuesWith(RedisSerializationContext.SerializationPair
//                        .fromSerializer(new GenericJackson2JsonRedisSerializer()));
//
//        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();
//
//        // Cache quyền user - TTL 5 phút
//        cacheConfigurations.put("userPermissionsCache",
//                defaultConfig.entryTtl(Duration.ofMinutes(5)));
//
//        // Cache roles - TTL 30 phút
//        cacheConfigurations.put("rolesCache",
//                defaultConfig.entryTtl(Duration.ofMinutes(30)));
//
//        // Cache permissions - TTL 1 giờ
//        cacheConfigurations.put("permissionsCache",
//                defaultConfig.entryTtl(Duration.ofHours(1)));
//
//        return RedisCacheManager.builder(redisConnectionFactory)
//                .cacheDefaults(defaultConfig)
//                .withInitialCacheConfigurations(cacheConfigurations)
//                .build();
//    }
//
//    @Bean
//    @ConditionalOnProperty(name = "spring.redis.host", havingValue = "false", matchIfMissing = true)
//    public CacheManager inMemoryCacheManager() {
//        return new ConcurrentMapCacheManager(
//                "userPermissionsCache",
//                "rolesCache",
//                "permissionsCache"
//        );
//    }
//}