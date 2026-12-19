package io.ssaisriharsha.bifrost;

import io.ssaisriharsha.bifrost.filters.InternalHeaderStripperFilter;
import io.ssaisriharsha.bifrost.utils.InternalHeaderStripper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InternalHeaderStripperFilterTest {

    @Test
    void stripsInternalAndBifrostPrefixedHeadersCaseInsensitively() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Aud", "admin");
        request.addHeader("x-aud", "other");
        request.addHeader("SID", "spoofed-sid");
        request.addHeader("X-UserName", "spoofed-user");
        request.addHeader("X-Gateway", "Fake");
        request.addHeader("X-Bifrost-User", "alice");
        request.addHeader("x-bifrost-role", "superuser");
        request.addHeader("Accept", "application/json");
        request.addHeader("X-Bifrost", "keep-no-hyphen");
        request.addHeader("X-Custom", "v1");
        request.addHeader("X-Custom", "v2");

        InternalHeaderStripper wrapped = new InternalHeaderStripper(request);

        for (String name : List.of("x-aud", "X-AUD", "sid", "x-username", "x-gateway",
                "x-bifrost-user", "X-BIFROST-ROLE")) {
            assertNull(wrapped.getHeader(name), () -> "Expected null for " + name);
            Enumeration<String> values = wrapped.getHeaders(name);
            assertNotNull(values, () -> "Expected empty enumeration (not null) for " + name);
            assertFalse(values.hasMoreElements(), () -> "Expected no values for " + name);
        }

        List<String> remainingNames = Collections.list(wrapped.getHeaderNames());
        assertEquals(List.of("Accept", "X-Bifrost", "X-Custom"), remainingNames);
        assertEquals("application/json", wrapped.getHeader("Accept"));
        assertEquals("keep-no-hyphen", wrapped.getHeader("X-Bifrost"));
        assertEquals(List.of("v1", "v2"), Collections.list(wrapped.getHeaders("X-Custom")));
    }

    @Test
    void stripsIntAndDateHeadersForInternalNamesAndPreservesOthers() {
        long timestamp = 1_700_000_000_000L;
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("SID", "42");
        request.addHeader("X-Bifrost-Version", "7");
        request.addHeader("X-Count", "9");
        request.addHeader("X-Aud", timestamp);
        request.addHeader("If-Modified-Since", timestamp);

        InternalHeaderStripper wrapped = new InternalHeaderStripper(request);

        assertEquals(-1, wrapped.getIntHeader("sid"));
        assertEquals(-1, wrapped.getIntHeader("X-Bifrost-Version"));
        assertEquals(9, wrapped.getIntHeader("X-Count"));
        assertEquals(-1L, wrapped.getDateHeader("x-aud"));
        assertEquals(timestamp, wrapped.getDateHeader("If-Modified-Since"));
    }

    @Test
    void handlesNullHeaderNameAndNullHeaderNamesEnumeration() {
        HttpServletRequest request = new HttpServletRequestWrapper(new MockHttpServletRequest()) {
            @Override
            public Enumeration<String> getHeaderNames() {
                return null;
            }
        };

        InternalHeaderStripper wrapped = new InternalHeaderStripper(request);

        assertNull(wrapped.getHeader(null));
        assertFalse(wrapped.getHeaders(null).hasMoreElements());
        assertEquals(-1, wrapped.getIntHeader(null));
        assertEquals(-1L, wrapped.getDateHeader(null));
        assertFalse(wrapped.getHeaderNames().hasMoreElements());
    }

    @Test
    void filterPassesWrappedRequestDownChain() throws Exception {
        InternalHeaderStripperFilter filter = new InternalHeaderStripperFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/flash/login");
        request.addHeader("X-Aud", "evil");
        request.addHeader("X-Bifrost-Id", "123");
        request.addHeader("Content-Type", "application/json");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<HttpServletRequest> seenRequest = new AtomicReference<>();
        MockFilterChain chain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
                seenRequest.set((HttpServletRequest) req);
            }
        };

        filter.doFilter(request, response, chain);

        HttpServletRequest downstream = seenRequest.get();
        assertNotNull(downstream);
        assertInstanceOf(InternalHeaderStripper.class, downstream);
        assertNull(downstream.getHeader("x-aud"));
        assertNull(downstream.getHeader("x-bifrost-id"));
        assertEquals("application/json", downstream.getHeader("Content-Type"));
        assertTrue(Collections.list(downstream.getHeaderNames()).contains("Content-Type"));
        assertFalse(Collections.list(downstream.getHeaderNames()).contains("X-Aud"));
    }
}
