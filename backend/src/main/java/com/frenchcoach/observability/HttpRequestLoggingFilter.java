package com.frenchcoach.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Adds HTTP request context (method, route, status, duration) to the MDC so
 * every log line emitted while serving a request — including the trace/span
 * ids injected by the OpenTelemetry Java agent — carries the same correlation
 * data. Also emits one structured access-log line per request for Loki.
 *
 * Request/response bodies are never logged.
 */
@Component
public class HttpRequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger accessLog = LoggerFactory.getLogger("HTTP_ACCESS");

    private static final String METHOD = "http.method";
    private static final String ROUTE = "http.route";
    private static final String STATUS = "http.status";
    private static final String DURATION = "http.duration_ms";

    private final UrlPathHelper pathHelper = new UrlPathHelper();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = pathHelper.getPathWithinApplication(request);
        // Actuator lives on a separate management port, but skip it anyway if
        // it ever shares the main port, plus static assets.
        return path.startsWith("/actuator")
                || path.startsWith("/h2-console")
                || path.startsWith("/css")
                || path.startsWith("/js")
                || path.startsWith("/favicon");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long start = System.nanoTime();
        MDC.put(METHOD, request.getMethod());
        MDC.put(ROUTE, sanitize(request.getRequestURI()));

        try {
            chain.doFilter(request, response);
        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            int status = response.getStatus();
            String route = routePattern(request);

            MDC.put(STATUS, String.valueOf(status));
            MDC.put(DURATION, String.valueOf(durationMs));
            if (route != null) {
                MDC.put(ROUTE, route);
            }

            if (status >= 500) {
                accessLog.warn("HTTP {} {} -> {} ({} ms)", request.getMethod(), MDC.get(ROUTE), status, durationMs);
            } else {
                accessLog.info("HTTP {} {} -> {} ({} ms)", request.getMethod(), MDC.get(ROUTE), status, durationMs);
            }

            MDC.remove(METHOD);
            MDC.remove(ROUTE);
            MDC.remove(STATUS);
            MDC.remove(DURATION);
        }
    }

    /** Prefer the Spring MVC route template (e.g. /api/chat/{id}) over the raw URI. */
    private String routePattern(HttpServletRequest request) {
        Object pattern = request.getAttribute(
                org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        return pattern instanceof String s ? s : null;
    }

    private String sanitize(String uri) {
        if (uri == null) {
            return "unknown";
        }
        int query = uri.indexOf('?');
        String path = query >= 0 ? uri.substring(0, query) : uri;
        return path.length() > 200 ? path.substring(0, 200) : path;
    }
}
