-- keys: prefix_key (rate_limiter:ip) args: maxRequestsAllowed
-- impl: request arrives -> check current time, find the current min,
-- use the formula to calculate the request status :
-- no of reqs in time threshold = no of reqs in current min + floor(no of reqs in prev min * overlap)
-- overlap = (current time in secs - base min for current time in secs)/60
-- ttl = time_threshold * 2 + 20

local prefix_key = KEYS[1]
local max_reqs_allowed = tonumber(ARGV[1])
local time_threshold = 60
local current_time_in_secs = tonumber(redis.call("TIME")[1])
local current_base_min_in_secs = math.floor(current_time_in_secs/60)*60
local prev_base_min_in_secs = math.floor((current_time_in_secs-60)/60)*60
local prev_min_key = prefix_key .. ":" .. prev_base_min_in_secs
local curr_min_key = prefix_key .. ":" .. current_base_min_in_secs
local ttl = time_threshold * 2 + 20
local overlap = (current_time_in_secs - current_base_min_in_secs)/60

local prev_key_exists = redis.call("EXISTS", prev_min_key)
local prev_min_reqs = 0

if prev_key_exists == 1 then
    prev_min_reqs = redis.call("GET", prev_min_key)
end

local curr_min_reqs = 0
local curr_key_exists = redis.call("EXISTS", curr_min_key)
if curr_key_exists ==1 then
    curr_min_reqs = redis.call("GET", curr_min_key)
end

local total_reqs_in_time_threshold = curr_min_reqs + math.floor(prev_min_reqs*overlap)
if total_reqs_in_time_threshold < max_reqs_allowed then
    redis.call("SETEX", curr_min_key, ttl, curr_min_reqs+1)
    return {"allowed", max_reqs_allowed - total_reqs_in_time_threshold - 1}
else
    return {"rejected", 0}
end