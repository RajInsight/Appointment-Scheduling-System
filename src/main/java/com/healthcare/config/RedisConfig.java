package com.healthcare.config;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.healthcare.constants.AppConstants;
import com.healthcare.dto.response.DoctorStatisticsResponse;
import com.healthcare.dto.response.TimeSlotResponse;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.time.Duration;

/**
 * Configures per-cache JSON value serialization (records are not Serializable,
 * so the default JDK serializer cannot be used) and TTLs.
 */
@Configuration
public class RedisConfig {

    @Bean
    public RedisCacheManagerBuilderCustomizer redisCacheManagerBuilderCustomizer() {
        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        Jackson2JsonRedisSerializer<DoctorStatisticsResponse> statsSerializer =
                new Jackson2JsonRedisSerializer<>(mapper, DoctorStatisticsResponse.class);

        JavaType slotListType = mapper.getTypeFactory()
                .constructCollectionType(java.util.List.class, TimeSlotResponse.class);
        Jackson2JsonRedisSerializer<java.util.List<TimeSlotResponse>> availabilitySerializer =
                new Jackson2JsonRedisSerializer<>(mapper, slotListType);

        return builder -> builder
                .withCacheConfiguration(AppConstants.CACHE_DOCTOR_STATS,
                        cacheConfig(statsSerializer, Duration.ofMinutes(10)))
                .withCacheConfiguration(AppConstants.CACHE_DOCTOR_AVAILABILITY,
                        cacheConfig(availabilitySerializer, Duration.ofMinutes(5)));
    }

    private <T> RedisCacheConfiguration cacheConfig(RedisSerializer<T> serializer, Duration ttl) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues()
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
    }
}
