package LaylaTrip.config;

import LaylaTrip.account.AccountSessions;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

final class PendingAccountFilter extends OncePerRequestFilter {
    private final AccountSessions sessions;
    PendingAccountFilter(AccountSessions sessions) { this.sessions = sessions; }

    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (!path.startsWith("/api/account/") && !path.startsWith("/api/auth/")
                && SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt
                && "PENDING".equals(sessions.state(Long.parseLong(jwt.getName())))) {
            response.setStatus(403);
            return;
        }
        chain.doFilter(request, response);
    }
}
