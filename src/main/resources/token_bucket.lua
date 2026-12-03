local rate = tonumber(ARGV[1])
local capacity = tonumber(ARGV[2])
local current_time_in_secs = tonumber(ARGV[3])
local ttl = math.ceil(capacity/rate)

--[[
tokens key = rate_limiter:ip_addr:tokens
timestamp key = rate_limiter:ip_addr:timestamp
]]

local tokens_key = KEYS[1]
local timestamp_key = KEYS[2]

local last_available_tokens = tonumber(redis.call("get", tokens_key))
if last_available_tokens == nil then
    last_available_tokens = capacity
end
local last_timestamp = tonumber(redis.call("get", timestamp_key))
if last_timestamp == nil then
    last_timestamp = current_time_in_secs
end
local current_available_tokens = math.min(capacity, last_available_tokens+(current_time_in_secs-last_timestamp)*rate)
local status = nil
if math.floor(current_available_tokens)>0 then
    current_available_tokens = current_available_tokens - 1
    status = "allowed"
else
    status = "rejected"
end
redis.call("setex", tokens_key, ttl, current_available_tokens)
redis.call("setex", timestamp_key, ttl, current_time_in_secs)
return {status, math.floor(current_available_tokens)}
