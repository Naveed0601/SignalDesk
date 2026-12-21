local capacity = tonumber(ARGV[1])
local rate     = tonumber(ARGV[2])
local ttl      = tonumber(ARGV[3])

local tokens = tonumber(redis.call('GET', KEYS[1]))
local last   = tonumber(redis.call('GET', KEYS[2]))

local t   = redis.call('TIME')
local now = t[1] * 1000 + math.floor(t[2] / 1000)

if tokens == nil or last == nil then
	tokens = capacity
	last = now
end

local elapsed = math.max(0, now - last)
tokens = math.min(capacity, tokens + elapsed * rate / 1000)

local allowed = 0
if tokens >= 1 then
	tokens = tokens - 1
	allowed = 1
end

redis.call('SETEX', KEYS[1], ttl, tokens)
redis.call('SETEX', KEYS[2], ttl, now)
return allowed