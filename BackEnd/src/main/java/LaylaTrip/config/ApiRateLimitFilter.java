package LaylaTrip.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

final class ApiRateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW = Duration.ofMinutes(1).toNanos();
    private static final int MAX_KEYS = 10_000;
    private final SharedRateWindows shared;
    ApiRateLimitFilter(SharedRateWindows shared) { this.shared=shared; }
    private final Map<String, Integer> counts = new HashMap<>();
    private long startedAt = System.nanoTime();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String path = request.getServletPath();
        if (path.isEmpty()) {
            path = request.getRequestURI().substring(request.getContextPath().length());
        }
        if (path.startsWith("/api/admin/") || path.equals("/api/staff/accept")) {
            var admin = SecurityContextHolder.getContext().getAuthentication();
            if (admin instanceof JwtAuthenticationToken jwt && !allow("admin:" + jwt.getName(), 60)) {
                response.setStatus(429);
                response.setHeader("Retry-After", "60");
                return;
            }
        }
        if ("POST".equals(request.getMethod())) {
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            boolean auth = path.equals("/api/auth/login") || path.equals("/api/auth/register");
            boolean ai = path.startsWith("/api/ask-layla/") || path.startsWith("/api/accessibility/speech/");
            boolean provider = path.equals("/api/flights/search") || path.equals("/api/hotels/search")
                    || path.equals("/api/hotels/prebook") || path.equals("/api/hotels/prebook/reconcile")
                    || path.equals("/api/flights/bookings") || path.equals("/api/hotels/bookings")
                    || path.matches("/api/(flights|hotels)/bookings/price")
                    || path.matches("/api/bookings/[0-9]+/(cancel|cancellation-quote|reconcile|payments/[^/]+)")
                    || path.matches("/api/flights/offers/[^/]+/revalidate");
            boolean account = path.startsWith("/api/account/") || path.startsWith("/api/auth/password-reset/")
                    || path.equals("/api/auth/refresh") || path.startsWith("/api/checkouts");
            boolean webhook = path.equals("/api/payments/webhooks/sandbox");
            if ((auth && !allow("ip:" + path + ":" + request.getRemoteAddr(), 12))
                    || (account && !allow("account-ip:" + request.getRemoteAddr(), 90))
                    || (webhook && !allow("webhook:" + request.getRemoteAddr(), 120))
                    || (ai && authentication instanceof JwtAuthenticationToken aiJwt && !allow("ai:" + aiJwt.getName(), 12))
                    || (provider && authentication instanceof JwtAuthenticationToken jwt
                    && !allow("user:" + jwt.getName(), 30))) {
                response.setStatus(429);
                response.setHeader("Retry-After", "60");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private boolean allow(String key, int limit) {
        return shared.enabled ? shared.allow(key,limit) : localAllow(key,limit);
    }

    private synchronized boolean localAllow(String key, int limit) {
        long now = System.nanoTime();
        if (now - startedAt >= WINDOW) {
            counts.clear();
            startedAt = now;
        }
        int count = counts.getOrDefault(key, 0);
        if (count >= limit || (count == 0 && counts.size() >= MAX_KEYS)) {
            return false;
        }
        counts.put(key, count + 1);
        return true;
    }
}
