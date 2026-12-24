package io.ssaisriharsha.bifrost;

public final class BifrostConstants {

    private BifrostConstants() {
    }

    public static final class Routes {
        public static final String PUBLIC_LOGIN_MATCHER = "/*/login";
        public static final String PUBLIC_SIGNUP_MATCHER = "/*/signup";
        public static final String ERROR = "/error";
        public static final String PUBLIC_REFRESH_MATCHER = "/*/refresh";
        public static final String FLASH = "/flash";
        public static final String TEST = "/test";
        public static final String HELLO = "/hello";
        public static final String LOGIN = "/login";
        public static final String SIGNUP = "/signup";
        public static final String PRIVATE_PATH = "/**";
        public static final String FLASH_HELLO = "/flash/hello";
        public static final String TEST_HELLO = "/test/hello";
        public static final String FLASH_LOGIN = "/flash/login";
        public static final String TEST_LOGIN = "/test/login";
        public static final String API_AUTH_LOGIN = "/api/auth/login";
        public static final String API_AUTH_SIGNUP = "/api/auth/signup";
        public static final String SERVICE_LOGIN = "/{service}/login";
        public static final String SERVICE_SIGNUP = "/{service}/signup";
        public static final String SERVICE_REFRESH = "/{service}/refresh";
        public static final String SERVICE_LOGOUT = "/{service}/logout";
        public static final String ROOT = "/";
        public static final String SERVICE_LOGIN_REWRITE = "/[^/]+/login";
        public static final String SERVICE_SIGNUP_REWRITE = "/[^/]+/signup";
        public static final String SERVICE_REFRESH_REWRITE = "/[^/]+/refresh";
        public static final String SERVICE_LOGOUT_REWRITE = "/[^/]+/logout";
        public static final String API_AUTH_REFRESH = "/api/auth/refresh";
        public static final String API_AUTH_LOGOUT = "/api/auth/logout";
        public static final String HEIMDALL_URI = "http://localhost:8081";

        private Routes() {
        }
    }

    public static final class Headers {
        public static final String AUDIENCE = "x-aud";
        public static final String SESSION_ID = "sid";
        public static final String USERNAME = "x-username";
        public static final String GATEWAY = "x-gateway";
        public static final String BIFROST_PREFIX = "x-bifrost-";
        public static final String GATEWAY_NAME = "Bifrost";
        public static final String FLASH_AUDIENCE = "flash";
        public static final String REQUEST_ID_HEADER = BIFROST_PREFIX + "request-id";

        private Headers() {
        }
    }

    public static final class Cookies {
        public static final String JWT = "jwt";
        public static final String REFRESH_TOKEN = "refreshToken";

        private Cookies() {
        }
    }

    public static final class FilterAttributes {
        public static final String JWT_ERROR = "jwt_error";

        private FilterAttributes() {
        }
    }

    public static final class Jwt {
        public static final String CLAIM_SESSION_ID = "sid";
        public static final String CLAIM_VERSION = "ver";
        public static final String ERROR_INVALID_TOKEN = "Invalid JWT";

        private Jwt() {
        }
    }

    public static final class Redis {
        public static final String JWT_SESSION_VERSION_KEY_PREFIX = "heimdall:authentication:sid:";
        public static final String RATE_LIMITER_KEY_PREFIX = "rate_limiter:";
        public static final String SLIDING_WINDOW_KEY_PREFIX = "rate-limiter:";
        public static final String TOKEN_KEY_SUFFIX = ":tokens";
        public static final String TIMESTAMP_KEY_SUFFIX = ":timestamp";

        private Redis() {
        }
    }

    public static final class RateLimit {
        public static final String SCRIPT_STATUS_ALLOWED = "allowed";

        private RateLimit() {
        }
    }

    public static final class Properties {
        public static final String JWT_ISSUER = "spring.application.jwt.issuer";
        public static final String JWT_PUBLIC_KEY_ALGORITHM = "jwt.public_key.alg";
        public static final String JWT_PUBLIC_KEY_PATH = "jwt.public_key.path";
        public static final String REGISTERED_SERVICES = "bifrost.registered-services";
        public static final String RATE_LIMITER_ENABLE = "enable";
        public static final String TOKEN_BUCKET_PREFIX = "rate-limiter.token-bucket";
        public static final String TOKEN_BUCKET_CAPACITY = TOKEN_BUCKET_PREFIX + ".properties.capacity";
        public static final String TOKEN_BUCKET_REFILL_RATE = TOKEN_BUCKET_PREFIX + ".properties.refill-rate";
        public static final String FIXED_TIME_WINDOW_PREFIX = "rate-limiter.fixed-time-window";
        public static final String FIXED_TIME_WINDOW_MAX_REQUESTS_ALLOWED = FIXED_TIME_WINDOW_PREFIX
                + ".properties.max-requests-allowed";
        public static final String SLIDING_WINDOW_LOG_PREFIX = "rate-limiter.sliding-window-log";
        public static final String SLIDING_WINDOW_LOG_MAX_REQUESTS_ALLOWED = SLIDING_WINDOW_LOG_PREFIX
                + ".properties.max-requests-allowed";
        public static final String SLIDING_WINDOW_LOG_TIMEFRAME = SLIDING_WINDOW_LOG_PREFIX
                + ".properties.timeframe";
        public static final String SLIDING_WINDOW_COUNTER_PREFIX = "rate-limiter.sliding-window-counter";
        public static final String SLIDING_WINDOW_COUNTER_MAX_REQUESTS_ALLOWED = SLIDING_WINDOW_COUNTER_PREFIX
                + ".properties.max-requests-allowed";

        private Properties() {
        }
    }

    public static final class Resources {
        public static final String TOKEN_BUCKET_SCRIPT = "token_bucket.lua";
        public static final String FIXED_TIME_WINDOW_SCRIPT = "fixed_time_window.lua";
        public static final String SLIDING_WINDOW_LOG_SCRIPT = "sliding_window_log.lua";
        public static final String SLIDING_WINDOW_COUNTER_SCRIPT = "sliding_window_counter.lua";

        private Resources() {
        }
    }

    public static final class ResponseFields {
        public static final String STATUS = "status";
        public static final String MESSAGE = "message";

        private ResponseFields() {
        }
    }

    public static final class Messages {
        public static final String INVALID_TOKEN_MESSAGE = "Invalid JWT";
        public static final String TOO_MANY_REQUESTS = "Max request limit exceeded.";
        public static final String TOO_MANY_REQUESTS_REASON = "Too many requests";
        public static final String ALREADY_AUTHENTICATED = "Already Authenticated!";
        public static final String HELLO_RESPONSE = "hello";
        public static final String RATE_LIMIT_REJECT_LOG = "rejecting request with ip {}: reason:{}";
        public static final String INIT_TOKEN_BUCKET_LOG = "Initializing token bucket rate limiter";
        public static final String INIT_FIXED_TIME_WINDOW_LOG = "Initializing fixed time window rate limiter.";
        public static final String INIT_SLIDING_WINDOW_COUNTER_LOG = "Initializing sliding window counter rate limiter.";
        public static final String INIT_SLIDING_WINDOW_LOG_LOG = "Initializing sliding window log rate limiter.";
        public static final String ALLOW_TOKEN_BUCKET_LOG = "Allowing request with ip:{}, remaining tokens:{}";
        public static final String ALLOW_FIXED_TIME_WINDOW_LOG = "Allowing request with ip:{}";
        public static final String ALLOW_SLIDING_WINDOW_LOG_LOG = "Allowing request with ip: {}";

        private Messages() {
        }
    }
}