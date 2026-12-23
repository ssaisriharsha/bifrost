package io.ssaisriharsha.bifrost;

import io.jsonwebtoken.Claims;
import io.ssaisriharsha.bifrost.filters.InternalHeaderStripperFilter;
import io.ssaisriharsha.bifrost.filters.JwtFilter;
import io.ssaisriharsha.bifrost.filters.LoginJwtChecker;
import io.ssaisriharsha.bifrost.filters.RateLimitFilter;
import io.ssaisriharsha.bifrost.utils.HeaderModifier;
import io.ssaisriharsha.bifrost.utils.JwtValidationService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.request.async.WebAsyncManagerIntegrationFilter;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.web.ErrorResponse;
import org.springframework.web.servlet.function.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Set;

@SpringBootApplication
@SuppressWarnings("rawtypes")
public class BifrostApplication {

    private final HeaderModifier headerModifier;

    public BifrostApplication(HeaderModifier headerModifier) {
	    this.headerModifier = headerModifier;
    }

    public static void main(String[] args) {
		SpringApplication.run(BifrostApplication.class, args);
	}

	@Bean
	public RedisTemplate<String, String> redisTemplate(RedisConnectionFactory connectionFactory) {
		RedisTemplate<String, String> template = new RedisTemplate<>();
		template.setConnectionFactory(connectionFactory);
		template.setKeySerializer(RedisSerializer.string());
		template.setValueSerializer(RedisSerializer.string());
		template.setHashKeySerializer(RedisSerializer.string());
		template.setHashValueSerializer(RedisSerializer.json());
		return template;
	}

	@Bean
	@Order(1)
	public SecurityFilterChain publicSfc(HttpSecurity http,
										 InternalHeaderStripperFilter internalHeaderStripperFilter,
										 RateLimitFilter rateLimitFilter) {
		return http
				.securityMatcher("/*/login", "/*/signup", "/error", "/*/refresh")
				.authorizeHttpRequests(req->req.anyRequest().permitAll())
				.formLogin(AbstractHttpConfigurer::disable)
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.requestCache(cache->cache.requestCache(new NullRequestCache()))
				.addFilterBefore(internalHeaderStripperFilter, WebAsyncManagerIntegrationFilter.class)
				.addFilterBefore(rateLimitFilter, SecurityContextHolderFilter.class)
				.build();
	}

	@Bean
	@Order(2)
	public SecurityFilterChain sfc(HttpSecurity http,
								   InternalHeaderStripperFilter internalHeaderStripperFilter,
								   RateLimitFilter rateLimitFilter,
								   JwtFilter jwtFilter) {
		return http
				.authorizeHttpRequests(req->req
						.anyRequest().authenticated())
				.formLogin(AbstractHttpConfigurer::disable)
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.requestCache(cache->cache.requestCache(new NullRequestCache()))
				.addFilterBefore(internalHeaderStripperFilter, WebAsyncManagerIntegrationFilter.class)
				.addFilterBefore(rateLimitFilter, SecurityContextHolderFilter.class)
				.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
				.build();
	}



	@Bean
	public FilterRegistrationBean<InternalHeaderStripperFilter> internalHeaderStripperRegistration(
			InternalHeaderStripperFilter internalHeaderStripperFilter) {
		FilterRegistrationBean<InternalHeaderStripperFilter> registrationBean =
				new FilterRegistrationBean<>(internalHeaderStripperFilter);
		registrationBean.setEnabled(false);
		return registrationBean;
	}

	@Bean
	public FilterRegistrationBean<RateLimitFilter> rateLimitRegistration(RateLimitFilter rateLimitFilter) {
		FilterRegistrationBean<RateLimitFilter> registrationBean = new FilterRegistrationBean<>(rateLimitFilter);
		registrationBean.setEnabled(false);
		return registrationBean;
	}

	@Bean
	public FilterRegistrationBean<JwtFilter> jwtFilterFilterRegistrationBean(JwtFilter filter) {
		FilterRegistrationBean<JwtFilter> registrationBean = new FilterRegistrationBean<>(filter);
		registrationBean.setEnabled(false);
		return registrationBean;
	}

	@Bean
	@ConditionalOnProperty(prefix = "rate-limiter.token-bucket", name="enable", havingValue = "true")
	public DefaultRedisScript<List> tokenBucketRedisScript() {
		DefaultRedisScript<List> redisScript = new DefaultRedisScript<>();
		redisScript.setResultType(List.class);
		redisScript.setLocation(new ClassPathResource("token_bucket.lua"));
		return redisScript;
	}

	@Bean
	@ConditionalOnProperty(prefix = "rate-limiter.fixed-time-window", name="enable", havingValue = "true")
	public DefaultRedisScript<List> fixedTimeWindowRedisScript() {
		DefaultRedisScript<List> redisScript = new DefaultRedisScript<>();
		redisScript.setResultType(List.class);
		redisScript.setLocation(new ClassPathResource("fixed_time_window.lua"));
		return redisScript;
	}

	@Bean
	@ConditionalOnProperty(prefix = "rate-limiter.sliding-window-log", name="enable", havingValue = "true")
	public DefaultRedisScript<List> slidingWindowLogRedisScript() {
		DefaultRedisScript<List> redisScript = new DefaultRedisScript<>();
		redisScript.setResultType(List.class);
		redisScript.setLocation(new ClassPathResource("sliding_window_log.lua"));
		return redisScript;
	}

	@Bean
	@ConditionalOnProperty(prefix = "rate-limiter.sliding-window-counter", name = "enable", havingValue = "true", matchIfMissing = false)
	public DefaultRedisScript<List> slidingWindowCounterRedisScript() {
		DefaultRedisScript<List> script = new DefaultRedisScript<>();
		script.setResultType(List.class);
		script.setLocation(new ClassPathResource("sliding_window_counter.lua"));
		return script;
	}

	@Bean
	public RouterFunction<ServerResponse> registerRoutes(LoginJwtChecker jwtChecker, JwtValidationService jwtValidationService) {
		return RouterFunctions.route()
				.path("/flash", builder
						->{
					// Public endpoints are registered here without the jwt filter.
					builder.before(BeforeFilterFunctions.uri("http://localhost:8081"));
					builder.GET("/hello", HandlerFunctions.http())
							.before(BeforeFilterFunctions.rewritePath("/flash/hello", "/test"))

							.POST("/login", RequestPredicates.accept(MediaType.APPLICATION_JSON), HandlerFunctions.http())
							.before(BeforeFilterFunctions.rewritePath("/flash/login", "/api/auth/login"))
							.filter(jwtChecker.checkJwtCookies())
							.before(req->{
								List<String> audienceHeader = req.headers().header("x-aud");
								audienceHeader.clear();
								audienceHeader.add("flash");
								return req;
							})

							.POST("/signup", RequestPredicates.accept(MediaType.APPLICATION_JSON), HandlerFunctions.http())
							.before(BeforeFilterFunctions.rewritePath("/flash/login", "/api/auth/signup"));


					// Private endpoints
					builder.path("/**", builder1 -> {
								builder1.before(req->{
									String jwt = req.cookies().getFirst("jwt").toString();
									Claims claims = jwtValidationService.extractClaims(jwt);
									String sid = claims.get("sid", String.class);
									List<String> sidHeader = req.headers().header("sid");
									sidHeader.clear();
									sidHeader.add(sid);
									return req;
								});
							});
				})
				.path("/test", builder
						-> {
					builder.POST("/login", HandlerFunctions.http())
							.filter(jwtChecker.checkJwtCookies())
							.before(BeforeFilterFunctions.uri("http://localhost:8081"))
							.before(BeforeFilterFunctions.rewritePath("/test/login", "/api/auth/login"));
				})
				.before(req -> ServerRequest
						.from(req)
						.header("x-gateway", "Bifrost")
						.build())
				.after((req, res)->{
					res
						.headers()
						.add("x-gateway", "Bifrost");
					return res;
				})
				.build();
	}

	public RouterFunction<ServerResponse> registerFlashRoutes() {
		return null;
	}

	public RouterFunction<ServerResponse> buildPublicHeimdallRoutes(LoginJwtChecker jwtChecker, @Value("${bifrost.registered-services}") Set<String> validServices) {
		return RouterFunctions.route()
				.path("/{service}/login", loginBuilder -> {
					loginBuilder.POST("/", RequestPredicates.accept(MediaType.APPLICATION_JSON),HandlerFunctions.http())
							.before(BeforeFilterFunctions.rewritePath("/[^/]+/login", "/api/auth/login"))
							.filter(jwtChecker.checkJwtCookies())
							.before(req->{
								String service = req.pathVariables().get("service");
								List<String> audienceHeader = req.headers().header("x-aud");
								audienceHeader.clear();
								audienceHeader.add(service);
								return req;
							});
				})

				.path("/{service}/signup", signupBuilder -> {
					signupBuilder.POST("/", RequestPredicates.accept(MediaType.APPLICATION_JSON), HandlerFunctions.http())
							.before(BeforeFilterFunctions.rewritePath("/[^/]+/signup", "/api/auth/signup"));
				})
				.before(BeforeFilterFunctions.uri("http://localhost:8081"))
				// Filters the invalid service names and fwds only if service name is valid
				.filter((req, next)->{
					String serviceName = UriComponentsBuilder
							.fromPath(req.path())
							.build()
							.getPathSegments()
							.getFirst();
					if(!validServices.contains(serviceName)) {
						return ServerResponse.badRequest().build();
					}
					return next.handle(req);
				})
				.build();
	}

	public RouterFunction<ServerResponse> buildPrivateHeimdallRoutes() {
		return RouterFunctions.route()
				.path("/{service}/refresh", refreshBuilder -> {
					refreshBuilder.GET("/",HandlerFunctions.http())
							.filter((req, next)->{
								if(req.cookies().containsKey("refreshToken")){
									next.handle(req);
								}
								return ServerResponse.status(HttpStatus.UNAUTHORIZED).build();
							})
							.before(BeforeFilterFunctions.rewritePath("/[^/]+/refresh", "/api/auth/refresh"))
							.before(req->{
								String service = req.pathVariables().get("service");
								List<String> audienceHeader = req.headers().header("x-aud");
								audienceHeader.clear();
								audienceHeader.add(service);
								return req;
							});
				})
				.path("/{service}/logout", logoutBuilder -> {
					logoutBuilder.GET("/",HandlerFunctions.http())
							.before(headerModifier::addSidHeader)
							.before(req->{
								String service = req.pathVariables().get("service");
								List<String> audienceHeader = req.headers().header("x-aud");
								audienceHeader.clear();
								audienceHeader.add(service);
								return req;
							})
							.before(BeforeFilterFunctions.rewritePath("/[^/]+/logout", "/api/auth/logout"));
				})
				.before(BeforeFilterFunctions.uri("http://localhost:8081"))
				.build();
	}

	@Bean
	public RouterFunction<ServerResponse> registerAllRoutes(LoginJwtChecker jwtChecker, @Value("${bifrost.registered-services}") Set<String> validServices) {
		return buildPrivateHeimdallRoutes()
				.and(buildPublicHeimdallRoutes(jwtChecker, validServices));
	}
}
