package io.ssaisriharsha.bifrost;

import io.jsonwebtoken.Claims;
import io.ssaisriharsha.bifrost.filters.InternalHeaderStripperFilter;
import io.ssaisriharsha.bifrost.filters.JwtFilter;
import io.ssaisriharsha.bifrost.filters.LoginJwtChecker;
import io.ssaisriharsha.bifrost.filters.RateLimitFilter;
import io.ssaisriharsha.bifrost.utils.HeaderModifier;
import io.ssaisriharsha.bifrost.utils.JwtValidationService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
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

@SpringBootApplication
@EnableConfigurationProperties(BifrostProperties.class)
@SuppressWarnings("rawtypes")
public class BifrostApplication {

    private final HeaderModifier headerModifier;

    public BifrostApplication(HeaderModifier headerModifier) {
	    this.headerModifier = headerModifier;
    }

    static void main(String[] args) {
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
				.securityMatcher(BifrostConstants.Routes.PUBLIC_LOGIN_MATCHER,
						BifrostConstants.Routes.PUBLIC_SIGNUP_MATCHER,
						BifrostConstants.Routes.ERROR,
						BifrostConstants.Routes.PUBLIC_REFRESH_MATCHER)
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
	@ConditionalOnProperty(prefix = BifrostConstants.Properties.TOKEN_BUCKET_PREFIX,
			name = BifrostConstants.Properties.RATE_LIMITER_ENABLE, havingValue = "true")
	public DefaultRedisScript<List> tokenBucketRedisScript() {
		DefaultRedisScript<List> redisScript = new DefaultRedisScript<>();
		redisScript.setResultType(List.class);
		redisScript.setLocation(new ClassPathResource(BifrostConstants.Resources.TOKEN_BUCKET_SCRIPT));
		return redisScript;
	}

	@Bean
	@ConditionalOnProperty(prefix = BifrostConstants.Properties.FIXED_TIME_WINDOW_PREFIX,
			name = BifrostConstants.Properties.RATE_LIMITER_ENABLE, havingValue = "true")
	public DefaultRedisScript<List> fixedTimeWindowRedisScript() {
		DefaultRedisScript<List> redisScript = new DefaultRedisScript<>();
		redisScript.setResultType(List.class);
		redisScript.setLocation(new ClassPathResource(BifrostConstants.Resources.FIXED_TIME_WINDOW_SCRIPT));
		return redisScript;
	}

	@Bean
	@ConditionalOnProperty(prefix = BifrostConstants.Properties.SLIDING_WINDOW_LOG_PREFIX,
			name = BifrostConstants.Properties.RATE_LIMITER_ENABLE, havingValue = "true")
	public DefaultRedisScript<List> slidingWindowLogRedisScript() {
		DefaultRedisScript<List> redisScript = new DefaultRedisScript<>();
		redisScript.setResultType(List.class);
		redisScript.setLocation(new ClassPathResource(BifrostConstants.Resources.SLIDING_WINDOW_LOG_SCRIPT));
		return redisScript;
	}

	@Bean
	@ConditionalOnProperty(prefix = BifrostConstants.Properties.SLIDING_WINDOW_COUNTER_PREFIX,
			name = BifrostConstants.Properties.RATE_LIMITER_ENABLE, havingValue = "true", matchIfMissing = false)
	public DefaultRedisScript<List> slidingWindowCounterRedisScript() {
		DefaultRedisScript<List> script = new DefaultRedisScript<>();
		script.setResultType(List.class);
		script.setLocation(new ClassPathResource(BifrostConstants.Resources.SLIDING_WINDOW_COUNTER_SCRIPT));
		return script;
	}

//	public RouterFunction<ServerResponse> registerRoutes(LoginJwtChecker jwtChecker, JwtValidationService jwtValidationService) {
//		return RouterFunctions.route()
//				.path(BifrostConstants.Routes.FLASH, builder
//						->{
//					// Public endpoints are registered here without the jwt filter.
//					builder.before(BeforeFilterFunctions.uri(BifrostConstants.Routes.HEIMDALL_URI));
//					builder.GET(BifrostConstants.Routes.HELLO, HandlerFunctions.http())
//							.before(BeforeFilterFunctions.rewritePath(BifrostConstants.Routes.FLASH_HELLO,
//									BifrostConstants.Routes.TEST))
//
//							.POST(BifrostConstants.Routes.LOGIN, RequestPredicates.accept(MediaType.APPLICATION_JSON), HandlerFunctions.http())
//							.before(BeforeFilterFunctions.rewritePath(BifrostConstants.Routes.FLASH_LOGIN,
//									BifrostConstants.Routes.API_AUTH_LOGIN))
//							.filter(jwtChecker.checkJwtCookies())
//							.before(req->{
//								List<String> audienceHeader = req.headers().header(BifrostConstants.Headers.AUDIENCE);
//								audienceHeader.clear();
//								audienceHeader.add(BifrostConstants.Headers.FLASH_AUDIENCE);
//								return req;
//							})
//
//							.POST(BifrostConstants.Routes.SIGNUP, RequestPredicates.accept(MediaType.APPLICATION_JSON), HandlerFunctions.http())
//							.before(BeforeFilterFunctions.rewritePath(BifrostConstants.Routes.FLASH_LOGIN,
//									BifrostConstants.Routes.API_AUTH_SIGNUP));
//
//
//					// Private endpoints
//					builder.path(BifrostConstants.Routes.PRIVATE_PATH, builder1 -> {
//								builder1.before(req->{
//									String jwt = req.cookies().getFirst(BifrostConstants.Cookies.JWT).toString();
//									Claims claims = jwtValidationService.extractClaims(jwt);
//									String sid = claims.get(BifrostConstants.Jwt.CLAIM_SESSION_ID, String.class);
//									List<String> sidHeader = req.headers().header(BifrostConstants.Headers.SESSION_ID);
//									sidHeader.clear();
//									sidHeader.add(sid);
//									return req;
//								});
//							});
//				})
//				.path(BifrostConstants.Routes.TEST, builder
//						-> {
//					builder.POST(BifrostConstants.Routes.LOGIN, HandlerFunctions.http())
//							.filter(jwtChecker.checkJwtCookies())
//							.before(BeforeFilterFunctions.uri(BifrostConstants.Routes.HEIMDALL_URI))
//							.before(BeforeFilterFunctions.rewritePath(BifrostConstants.Routes.TEST_LOGIN,
//									BifrostConstants.Routes.API_AUTH_LOGIN));
//				})
//				.before(req -> ServerRequest
//						.from(req)
//						.header(BifrostConstants.Headers.GATEWAY, BifrostConstants.Headers.GATEWAY_NAME)
//						.build())
//				.after((req, res)->{
//					res
//						.headers()
//						.add(BifrostConstants.Headers.GATEWAY, BifrostConstants.Headers.GATEWAY_NAME);
//					return res;
//				})
//				.build();
//	}

	public RouterFunction<ServerResponse> registerFlashRoutes() {
		return null;
	}

	public RouterFunction<ServerResponse> buildPublicHeimdallRoutes(LoginJwtChecker jwtChecker,
			List<String> validServices) {
		return RouterFunctions.route()
				.path(BifrostConstants.Routes.SERVICE_LOGIN, loginBuilder -> {
					loginBuilder.POST(BifrostConstants.Routes.ROOT, RequestPredicates.accept(MediaType.APPLICATION_JSON),HandlerFunctions.http())
							.before(BeforeFilterFunctions.rewritePath(BifrostConstants.Routes.SERVICE_LOGIN_REWRITE,
									BifrostConstants.Routes.API_AUTH_LOGIN))
							.filter(jwtChecker.checkJwtCookies())
							.before(req->{
								String service = req.pathVariables().get("service");
								List<String> audienceHeader = req.headers().header(BifrostConstants.Headers.AUDIENCE);
								audienceHeader.clear();
								audienceHeader.add(service);
								return req;
							});
				})

				.path(BifrostConstants.Routes.SERVICE_SIGNUP, signupBuilder -> {
					signupBuilder.POST(BifrostConstants.Routes.ROOT, RequestPredicates.accept(MediaType.APPLICATION_JSON), HandlerFunctions.http())
							.before(BeforeFilterFunctions.rewritePath(BifrostConstants.Routes.SERVICE_SIGNUP_REWRITE,
									BifrostConstants.Routes.API_AUTH_SIGNUP));
				})
				.before(BeforeFilterFunctions.uri(BifrostConstants.Routes.HEIMDALL_URI))
				// Filters the invalid service names and fwds only if service name is valid
				.filter(registeredServicesFilter(validServices))
				.build();
	}

	private HandlerFilterFunction<ServerResponse, ServerResponse> registeredServicesFilter(List<String> validServices) {
		return (req, next)->{
					String serviceName = UriComponentsBuilder
							.fromPath(req.path())
							.build()
							.getPathSegments()
							.getFirst();
					if(!validServices.contains(serviceName)) {
						return ServerResponse.badRequest().build();
					}
						return next.handle(req);
				};
	}

	public RouterFunction<ServerResponse> buildPrivateHeimdallRoutes() {
		return RouterFunctions.route()
				.path(BifrostConstants.Routes.SERVICE_REFRESH, refreshBuilder -> {
					refreshBuilder.GET(BifrostConstants.Routes.ROOT,HandlerFunctions.http())
							.filter((req, next)->{
								if(req.cookies().containsKey(BifrostConstants.Cookies.REFRESH_TOKEN)){
									return next.handle(req);
								}
								return ServerResponse.status(HttpStatus.UNAUTHORIZED).build();
							})
							.before(BeforeFilterFunctions.rewritePath(BifrostConstants.Routes.SERVICE_REFRESH_REWRITE,
									BifrostConstants.Routes.API_AUTH_REFRESH))
							.before(req->{
								String service = req.pathVariables().get("service");
								List<String> audienceHeader = req.headers().header(BifrostConstants.Headers.AUDIENCE);
								audienceHeader.clear();
								audienceHeader.add(service);
								return req;
							});
				})
				.path(BifrostConstants.Routes.SERVICE_LOGOUT, logoutBuilder -> {
					logoutBuilder.GET(BifrostConstants.Routes.ROOT,HandlerFunctions.http())
							.before(headerModifier::addSidHeader)
							.before(req->{
								String service = req.pathVariables().get("service");
								List<String> audienceHeader = req.headers().header(BifrostConstants.Headers.AUDIENCE);
								audienceHeader.clear();
								audienceHeader.add(service);
								return req;
							})
							.before(BeforeFilterFunctions.rewritePath(BifrostConstants.Routes.SERVICE_LOGOUT_REWRITE,
									BifrostConstants.Routes.API_AUTH_LOGOUT));
				})
				.before(BeforeFilterFunctions.uri(BifrostConstants.Routes.HEIMDALL_URI))
				.build();
	}

	@Bean
	public RouterFunction<ServerResponse> registerAllRoutes(LoginJwtChecker jwtChecker,
			BifrostProperties bifrostProperties) {
		return RouterFunctions.route()
				.add(buildPrivateHeimdallRoutes())
				.add(buildPublicHeimdallRoutes(jwtChecker, bifrostProperties.getRegisteredServices()))
				.before(headerModifier::addRequestIdHeader)
				.before(headerModifier::addGatewayHeader)
				.after((req, res)->
						ServerResponse.from(res)
								.header(BifrostConstants.Headers.GATEWAY,
										BifrostConstants.Headers.GATEWAY_NAME).build())
				.build();
	}
}
