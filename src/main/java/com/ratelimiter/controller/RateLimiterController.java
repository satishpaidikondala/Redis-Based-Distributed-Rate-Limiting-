package com.ratelimiter.controller;

import com.ratelimiter.model.RateLimitConfigRequest;
import com.ratelimiter.model.RateLimitStatus;
import com.ratelimiter.service.RateLimiterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class RateLimiterController {

    private static final Logger log = LoggerFactory.getLogger(RateLimiterController.class);

    @Autowired
    private RateLimiterService rateLimiterService;

    @PostMapping("/api/data")
    public ResponseEntity<Map<String, Object>> postData(@RequestHeader("X-API-Key") String apiKey) {
        boolean allowed = rateLimiterService.isAllowed(apiKey);
        RateLimitStatus status = rateLimiterService.getStatus(apiKey);

        if (allowed) {
            return ResponseEntity.ok()
                    .header("X-RateLimit-Limit", String.valueOf(status.getLimit()))
                    .header("X-RateLimit-Remaining", String.valueOf(status.getRemaining()))
                    .header("X-RateLimit-Reset", String.valueOf(status.getReset()))
                    .body(Map.of("message", "Request processed successfully", "apiKey", apiKey));
        } else {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("X-RateLimit-Limit", String.valueOf(status.getLimit()))
                    .header("X-RateLimit-Remaining", String.valueOf(status.getRemaining()))
                    .header("X-RateLimit-Reset", String.valueOf(status.getReset()))
                    .body(Map.of("error", "Rate limit exceeded", "apiKey", apiKey));
        }
    }

    @PostMapping("/api/rate-limit/configure")
    public ResponseEntity<Map<String, String>> configureRateLimit(@RequestBody RateLimitConfigRequest config) {
        rateLimiterService.configureRateLimit(config);
        return ResponseEntity.ok(Map.of("message", "Rate limit configured successfully"));
    }

    @GetMapping("/api/rate-limit/status/{apiKey}")
    public ResponseEntity<RateLimitStatus> getStatus(@PathVariable String apiKey) {
        RateLimitStatus status = rateLimiterService.getStatus(apiKey);
        return ResponseEntity.ok(status);
    }

    @DeleteMapping("/api/rate-limit/reset/{apiKey}")
    public ResponseEntity<Map<String, String>> resetRateLimit(@PathVariable String apiKey) {
        rateLimiterService.resetRateLimit(apiKey);
        return ResponseEntity.ok(Map.of("message", "Rate limit reset successfully for key: " + apiKey));
    }
}
