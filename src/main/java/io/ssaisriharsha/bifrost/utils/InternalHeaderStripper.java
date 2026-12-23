package io.ssaisriharsha.bifrost.utils;

import io.ssaisriharsha.bifrost.BifrostConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class InternalHeaderStripper extends HttpServletRequestWrapper {

    private static final Set<String> INTERNAL_HEADERS = Set.of(
            BifrostConstants.Headers.AUDIENCE,
            BifrostConstants.Headers.SESSION_ID,
            BifrostConstants.Headers.USERNAME,
            BifrostConstants.Headers.GATEWAY
    );
    private static final String INTERNAL_HEADER_PREFIX = BifrostConstants.Headers.BIFROST_PREFIX;

    public InternalHeaderStripper(HttpServletRequest request) {
        super(request);
    }

    private boolean isInternalHeader(String name) {
        if (name == null) {
            return false;
        }
        String normalized = name.toLowerCase(Locale.ROOT);
        return INTERNAL_HEADERS.contains(normalized) || normalized.startsWith(INTERNAL_HEADER_PREFIX);
    }

    @Override
    public String getHeader(String name) {
        if (isInternalHeader(name)) {
            return null;
        }
        return super.getHeader(name);
    }

    @Override
    public Enumeration<String> getHeaders(String name) {
        if (isInternalHeader(name)) {
            return Collections.emptyEnumeration();
        }
        return super.getHeaders(name);
    }

    @Override
    public Enumeration<String> getHeaderNames() {
        Enumeration<String> headerNames = super.getHeaderNames();
        if (headerNames == null) {
            return Collections.emptyEnumeration();
        }
        List<String> filtered = new ArrayList<>();
        while (headerNames.hasMoreElements()) {
            String name = headerNames.nextElement();
            if (!isInternalHeader(name)) {
                filtered.add(name);
            }
        }
        return Collections.enumeration(filtered);
    }

    @Override
    public int getIntHeader(String name) {
        if (isInternalHeader(name)) {
            return -1;
        }
        return super.getIntHeader(name);
    }

    @Override
    public long getDateHeader(String name) {
        if (isInternalHeader(name)) {
            return -1L;
        }
        return super.getDateHeader(name);
    }
}
