package com.library.bigscreen.service.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.library.bigscreen.config.AppProperties;
import com.library.bigscreen.model.vo.HomeScreenVO;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class HomeScreenCacheService {

    private static final Logger log = LoggerFactory.getLogger(HomeScreenCacheService.class);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final AppProperties appProperties;

    public HomeScreenCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper, AppProperties appProperties) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.appProperties = appProperties;
    }

    public Optional<HomeScreenVO> get() {
        try {
            String payload = redisTemplate.opsForValue().get(appProperties.getScreen().getCacheKey());
            if (payload == null || payload.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(payload, HomeScreenVO.class));
        } catch (RedisConnectionFailureException exception) {
            log.warn("Redis unavailable, skipping home screen cache read");
            return Optional.empty();
        } catch (JsonProcessingException exception) {
            log.warn("Failed to read home screen cache, ignoring stale payload", exception);
            return Optional.empty();
        }
    }

    public void put(HomeScreenVO homeScreenVO) {
        try {
            String payload = objectMapper.writeValueAsString(homeScreenVO);
            redisTemplate.opsForValue().set(
                    appProperties.getScreen().getCacheKey(),
                    payload,
                    Duration.ofSeconds(appProperties.getScreen().getCacheTtlSeconds())
            );
        } catch (RedisConnectionFailureException exception) {
            log.warn("Redis unavailable, skipping home screen cache write");
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to write home screen cache", exception);
        }
    }
}
