-- src/main/resources/scripts/rate_limiter.lua
-- KEYS[1]: apiKey (the key for the sorted set)
-- ARGV[1]: currentTime (current unix timestamp in milliseconds)
-- ARGV[2]: windowSize (e.g., 60000 for 1 minute)

local key = KEYS[1]
local current_time = tonumber(ARGV[1])
local window = tonumber(ARGV[2])

-- Load the default limit from arguments or use 10
local limit = 10

-- Look up the rate limit configuration from the hash
local configured_limit = redis.call('HGET', 'rate-limit-configs', key)
if configured_limit then
  limit = tonumber(configured_limit)
end

-- The start of the time window
local window_start = current_time - window

-- Remove all timestamps that are outside the current window
redis.call('ZREMRANGEBYSCORE', key, 0, window_start)

-- Get the current number of requests in the window
local request_count = redis.call('ZCARD', key)

-- If the count is below the limit, add the new request and allow it
if request_count < limit then
  redis.call('ZADD', key, current_time, current_time)
  -- Set an expiration on the key to clean it up if it's not used anymore
  redis.call('EXPIRE', key, window / 1000) -- expire in seconds
  return 1 -- 1 means allowed
else
  return 0 -- 0 means denied
end
