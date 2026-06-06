# Redis-Based Distributed Rate Limiting

A distributed rate limiting service for REST APIs built with Spring Boot and Redis. Implements the Sliding Window Log algorithm using Redis Sorted Sets and Lua scripting for atomic operations.

## Prerequisites

- Java 17+
- Docker (for running Redis)
- Maven or Gradle

## Setup

### 1. Start Redis

Run the setup script to start a Redis container:

```bash
chmod +x setup-redis.sh
./setup-redis.sh
```

This starts a Redis 7 container on port 6379 and verifies connectivity.

### 2. Build the Application

```bash
mvn clean package
```

### 3. Run the Application

```bash
mvn spring-boot:run
```

The application starts on port 8080.

## API Endpoints

### POST /api/data

Protected endpoint that requires rate limiting. Send requests with an `X-API-Key` header.

```bash
curl -X POST http://localhost:8080/api/data \
  -H "X-API-Key: my-api-key" \
  -H "Content-Type: application/json"
```

**Success (200):**
```json
{ "message": "Request processed successfully", "apiKey": "my-api-key" }
```

**Rate Limited (429):**
```json
{ "error": "Rate limit exceeded", "apiKey": "my-api-key" }
```

**Response Headers:**
- `X-RateLimit-Limit` — maximum requests per minute
- `X-RateLimit-Remaining` — remaining requests in the current window
- `X-RateLimit-Reset` — Unix timestamp (seconds) when the window resets

### POST /api/rate-limit/configure

Configure a custom rate limit for a specific API key.

```bash
curl -X POST http://localhost:8080/api/rate-limit/configure \
  -H "Content-Type: application/json" \
  -d '{"apiKey": "my-api-key", "requestsPerMinute": 20}'
```

**Response (200):**
```json
{ "message": "Rate limit configured successfully" }
```

### GET /api/rate-limit/status/{apiKey}

Get the current rate limit status for an API key.

```bash
curl http://localhost:8080/api/rate-limit/status/my-api-key
```

**Response (200):**
```json
{
  "apiKey": "my-api-key",
  "limit": 20,
  "remaining": 18,
  "reset": 1717668000
}
```

### DELETE /api/rate-limit/reset/{apiKey}

Reset the rate limit counter for a specific API key.

```bash
curl -X DELETE http://localhost:8080/api/rate-limit/reset/my-api-key
```

**Response (200):**
```json
{ "message": "Rate limit reset successfully for key: my-api-key" }
```

## Testing Rate Limiting

Send multiple requests quickly to see the rate limiter in action:

```bash
for i in $(seq 1 15); do
  curl -s -w "\nHTTP %{http_code}\n" -X POST http://localhost:8080/api/data \
    -H "X-API-Key: test-key" -H "Content-Type: application/json"
done
```

The first 10 requests (default limit) should return 200, and subsequent requests return 429.

## Architecture

- **Lua Script** (`src/main/resources/scripts/rate_limiter.lua`) — atomic sliding window log logic executed on Redis
- **Redis Sorted Sets** — stores request timestamps for each API key
- **Redis Hash** (`rate-limit-configs`) — stores per-key rate limit configurations
- **Default Limit** — 10 requests per minute for unconfigured API keys
- **Memory Management** — sorted sets auto-expire via Redis EXPIRE to prevent memory leaks
