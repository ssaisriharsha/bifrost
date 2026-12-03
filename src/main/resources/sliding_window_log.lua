-- key = rate_limiter:ip (keys[1]) args = UUID, max_reqs_in_time_threshold, time_threshold
local key = KEYS[1]
local UUID = ARGV[1]
local current_time = tonumber(redis.call("TIME")[1])
local max_reqs = tonumber(ARGV[2])
local time_threshold = tonumber(ARGV[3])
local exists = redis.call("EXISTS", key)
local current_count = 0
if exists == 1 then
    redis.call("ZREMRANGEBYSCORE", key, 0, current_time-time_threshold)
    current_count = redis.call("ZCARD", key)
end
if current_count < max_reqs then
    redis.call("ZADD", key, current_time, UUID)
    redis.call("EXPIRE", key, time_threshold*2)
    return {"allowed", max_reqs-current_count}
else
    return {"rejected", 0}
end