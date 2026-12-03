local key = KEYS[1]
local max_reqs_allowed = tonumber(ARGV[1])

local current_time = tonumber(redis.call("TIME")[1])
local current_interval = math.floor(current_time/60)
local next_interval = (current_interval+1)*60

local current_key = key .. ":" .. current_interval
local current_allowed_reqs = tonumber(redis.call("get", current_key))
if not current_allowed_reqs then
    current_allowed_reqs = 1 -- we allow this request
    local ttl = next_interval-current_time
    redis.call("setex", current_key, ttl, current_allowed_reqs)
elseif current_allowed_reqs < max_reqs_allowed then
    redis.call("incr", current_key)
else
    return {"rejected", next_interval-current_time}
end

return {"allowed", 0}
