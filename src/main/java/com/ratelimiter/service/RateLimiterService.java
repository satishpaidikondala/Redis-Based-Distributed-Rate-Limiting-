package com.ratelimiter.service;

import com.ratelimiter.model.RateLimitConfigRequest;
import com.ratelimiter.model.RateLimitStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Set;

@Service
public class RateLimiterService {

    private static final Logger log = LoggerFactory.getLogger(RateLimiterService.class);
    private static final long DEFAULT_WINDOW_SIZE = 60000; // 1 minute in milliseconds
    private static final long DEFAULT_LIMIT = 10;
    private static final String CONFIG_HASH_KEY = "rate-limit-configs";

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private DefaultRedisScript<Long> rateLimiterScript;

    public boolean isAllowed(String apiKey) {
        try {
            long currentTime = System.currentTimeMillis();
            List<String> keys = Collections.singletonList(apiKey);
            Long result = redisTemplate.execute(rateLimiterScript, keys, String.valueOf(currentTime), String.valueOf(DEFAULT_WINDOW_SIZE));
            return result != null && result == 1;
        } catch (Exception e) {
            log.error("Error executing rate limiter script for key: {}", apiKey, e);
            return false;
        }
    }

    public void configureRateLimit(RateLimitConfigRequest config) {
        try {
            redisTemplate.opsForHash().put(CONFIG_HASH_KEY, config.getApiKey(), String.valueOf(config.getRequestsPerMinute()));
            log.info("Configured rate limit for key '{}': {} requests per minute", config.getApiKey(), config.getRequestsPerMinute());
        } catch (Exception e) {
            log.error("Error configuring rate limit for key: {}", config.getApiKey(), e);
            throw new RuntimeException("Failed to configure rate limit", e);
        }
    }

    public RateLimitStatus getStatus(String apiKey) {
        try {
            long currentTime = System.currentTimeMillis();
            long windowStart = currentTime - DEFAULT_WINDOW_SIZE;
            String redisKey = apiKey;

            // Get configured limit
            String limitStr = (String) redisTemplate.opsForHash().get(CONFIG_HASH_KEY, apiKey);
            long limit = limitStr != null ? Long.parseLong(limitStr) : DEFAULT_LIMIT;

            // Remove expired entries
            redisTemplate.opsForZSet().removeRangeByScore(redisKey, 0, windowStart);

            // Get current count
            Long count = redisTemplate.opsForZSet().zCard(redisKey);
            long currentCount = count != null ? count : 0;
            long remaining = Math.max(0, limit - currentCount);

            // Calculate reset time: oldest timestamp + window size
            Set<String> oldest = redisTemplate.opsForZSet().range(redisKey, 0, 0);
            long reset;
            if (oldest != null && !oldest.isEmpty()) {
                Double oldestScore = redisTemplate.opsForZSet().score(redisKey, oldest.iterator().next());
                if (oldestScore != null) {
                    reset = (long) (oldestScore / 1000) + (DEFAULT_WINDOW_SIZE / 1000);
                } else {
                    reset = (currentTime / 1000) + (DEFAULT_WINDOW_SIZE / 1000);
                }
            } else {
                reset = (currentTime / 1000) + (DEFAULT_WINDOW_SIZE / 1000);
            }

            return new RateLimitStatus(apiKey, limit, remaining, reset);
        } catch (Exception e) {
            log.error("Error getting rate limit status for key: {}", apiKey, e);
            return new RateLimitStatus(apiKey, DEFAULT_LIMIT, DEFAULT_LIMIT, (System.currentTimeMillis() / 1000) + (DEFAULT_WINDOW_SIZE / 1000));
        }
    }

    public void resetRateLimit(String apiKey) {
        try {
            redisTemplate.delete(apiKey);
            log.info("Reset rate limit for key: {}", apiKey);
        } catch (Exception e) {
            log.error("Error resetting rate limit for key: {}", apiKey, e);
            throw new RuntimeException("Failed to reset rate limit", e);
        }
    }
}
