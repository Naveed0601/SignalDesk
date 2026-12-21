local capacity = tonumber(ARGV[1])
local rate = tonumber(ARGV[2])
local ttl = tonumber(ARGV[3])

-- Get current bucket state
local tokens = tonumber(redis.call('GET', KEYS[1]))
local last = tonumber(redis.call('GET', KEYS[2]))

-- Get Redis server time in milliseconds
local t = redis.call('TIME')
local now = tonumber(t[1]) * 1000
+ math.floor(tonumber(t[2]) / 1000)

-- Initialize bucket
if tokens == nil or last == nil then
	tokens = capacity
	last = now
end

-- Calculate refill
local elapsed = math.max(0, now - last)

tokens = math.min(
	capacity,
	tokens + elapsed * rate / 1000
)

-- Consume token
local allowed = 0

if tokens >= 1 then
	tokens = tokens - 1
	allowed = 1
end

-- Save updated state
redis.call('SETEX', KEYS[1], ttl, tokens)
redis.call('SETEX', KEYS[2], ttl, now)

-- Return both values
return {allowed, math.floor(tokens)}
