package dev.javademo.service.cache;

import dev.javademo.api.RoadshowResponse;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.time.Duration;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
@EnableCaching
@Profile("redis")
class RedisCacheConfig {
    @Bean
    RedisCacheConfiguration roadshowCacheConfiguration() {
        var serializer = new JacksonJsonRedisSerializer<>(RoadshowResponse.class);
        // H2 重启后会复用 ID，每次启动用独立前缀，避免读到上一次运行的缓存。
        String cachePrefix = "java-demo:" + UUID.randomUUID() + ":";
        return RedisCacheConfiguration.defaultCacheConfig()
                .prefixCacheNameWith(cachePrefix)
                .entryTtl(Duration.ofMinutes(5))
                .disableCachingNullValues()
                .serializeValuesWith(SerializationPair.fromSerializer(serializer));
    }
}
