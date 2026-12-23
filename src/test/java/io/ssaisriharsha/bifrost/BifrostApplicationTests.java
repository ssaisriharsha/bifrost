package io.ssaisriharsha.bifrost;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.servlet.function.HandlerFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("dev")
class BifrostApplicationTests {

	@Autowired
	private BifrostProperties bifrostProperties;

	@Test
	void contextLoads() {
	}

	@Test
	void registeredServicesBindFromDevYaml() {
		assertEquals(List.of("heimdall", "flash", "brook"), bifrostProperties.getRegisteredServices());
	}

	@Test
	void registeredServicesFilterForwardsConfiguredService() throws Exception {
		ServerRequest request = mock(ServerRequest.class);
		when(request.path()).thenReturn("/heimdall/signup");
		AtomicBoolean forwarded = new AtomicBoolean();
		HandlerFunction<ServerResponse> next = req -> {
			forwarded.set(true);
			return ServerResponse.ok().build();
		};

		ServerResponse response = BifrostApplication.registeredServicesFilter(bifrostProperties.getRegisteredServices())
				.apply(next)
				.handle(request);

		assertEquals(HttpStatus.OK.value(), response.statusCode().value());
		assertTrue(forwarded.get());
	}

	@Test
	void registeredServicesFilterRejectsUnknownService() throws Exception {
		ServerRequest request = mock(ServerRequest.class);
		when(request.path()).thenReturn("/unregistered/signup");
		AtomicBoolean forwarded = new AtomicBoolean();
		HandlerFunction<ServerResponse> next = req -> {
			forwarded.set(true);
			return ServerResponse.ok().build();
		};

		ServerResponse response = BifrostApplication.registeredServicesFilter(bifrostProperties.getRegisteredServices())
				.apply(next)
				.handle(request);

		assertEquals(HttpStatus.BAD_REQUEST.value(), response.statusCode().value());
		assertFalse(forwarded.get());
	}
}
