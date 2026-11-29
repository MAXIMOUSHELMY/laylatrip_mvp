package com.laylatrip.live;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/** Best-effort per-node protection. A distributed API-gateway limiter is still required at scale. */
@Component
public class LiveSearchRateLimitFilter extends OncePerRequestFilter {
    private record Window(long since, int used) {}
    private static final int MAX_PER_MINUTE = 15;
    private final ConcurrentHashMap<String,Window> clients = new ConcurrentHashMap<>();

    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                                FilterChain chain) throws ServletException, IOException {
        boolean agent=request.getRequestURI().equals("/api/v1/agent/interpret");
        if (!agent && (request.getRequestURI().equals("/api/v1/live/status")
                || !request.getRequestURI().startsWith("/api/v1/live/"))) {
            chain.doFilter(request,response);return;
        }
        long now=System.currentTimeMillis();
        // Read the direct connection address; don't trust unvalidated client-supplied proxy headers.
        String key=request.getRemoteAddr()+(agent?":agent":":search");
        Window w=clients.compute(key,(k,old)->old==null||now-old.since>=60_000
                ?new Window(now,1):new Window(old.since,old.used+1));
        if(clients.size()>20_000) clients.entrySet().removeIf(e->now-e.getValue().since>=120_000);
        if(w.used>(agent?6:MAX_PER_MINUTE)){
            response.setStatus(429);response.setContentType("application/json");
            response.setHeader("Retry-After","60");
            response.getWriter().write("{\"message\":\"Too many travel searches. Please try again shortly.\"}");
            return;
        }
        chain.doFilter(request,response);
    }
}
