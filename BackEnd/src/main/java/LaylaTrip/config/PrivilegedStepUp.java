package LaylaTrip.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.time.*;
import java.util.List;

@Component
class PrivilegedStepUp {
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final JwtDecoder decoder;
    private final String assurance;
    private final boolean required;

    PrivilegedStepUp(JdbcTemplate jdbc,Clock clock,@Value("${app.security.step-up-issuer:}") String issuer,
                     @Value("${app.security.step-up-jwks:}") String jwks,@Value("${app.security.step-up-acr:}") String assurance,
                     @Value("${app.security.step-up-required:false}") boolean required) {
        this.jdbc=jdbc;this.clock=clock;this.assurance=assurance;this.required=required;
        if(issuer.isBlank()&&jwks.isBlank()&&assurance.isBlank()) {
            if(required) throw new IllegalStateException("Required administrator proof provider is missing");
            decoder=null;
            return;
        }
        var identity=URI.create(issuer);
        var keys=URI.create(jwks);
        if(!"https".equals(identity.getScheme())||!"https".equals(keys.getScheme())||identity.getHost()==null
                ||!identity.getHost().equalsIgnoreCase(keys.getHost())||identity.getPort()!=keys.getPort()
                ||identity.getUserInfo()!=null||keys.getUserInfo()!=null||keys.getFragment()!=null||assurance.isBlank())
            throw new IllegalStateException("Invalid step-up provider configuration");
        var remote=NimbusJwtDecoder.withJwkSetUri(jwks)
                .restOperations(new org.springframework.web.client.RestTemplate(SupplierTransport.factory(5000))).build();
        remote.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        decoder=remote;
    }

    OncePerRequestFilter filter() {
        return new OncePerRequestFilter() {
            @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)
                    throws IOException,ServletException {
                String path=request.getRequestURI().substring(request.getContextPath().length());
                boolean sensitive=path.startsWith("/api/admin/")&&!"OPTIONS".equals(request.getMethod())
                        &&(required||!List.of("GET","HEAD").contains(request.getMethod()));
                if(decoder!=null&&sensitive&&SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken login) {
                    if(!check(login.getToken(),request.getHeader("X-Layla-Step-Up"))) {
                        org.slf4j.LoggerFactory.getLogger(PrivilegedStepUp.class)
                                .warn("security_event=privileged_step_up_rejected");
                        response.setStatus(403);
                        return;
                    }
                }
                chain.doFilter(request,response);
            }
        };
    }

    private boolean check(Jwt login,String token) {
        if(token==null||token.length()>8192) return false;
        try {
            Jwt proof=decoder.decode(token);
            String subject=jdbc.query("SELECT external_subject FROM privileged_identities WHERE user_id=?",
                    (rs,row)->rs.getString(1),Long.parseLong(login.getSubject())).stream().findFirst().orElse(null);
            if(!validClaims(proof,subject,login.getClaimAsString("sid"),assurance,clock.instant())) return false;
            return jdbc.update("""
                    INSERT INTO privileged_step_up_receipts(digest,expires_at) VALUES (?,?)
                    ON CONFLICT DO NOTHING
                    """,LaylaTrip.account.AccountTokens.digest(proof.getIssuer()+"\n"+proof.getId()),
                    proof.getExpiresAt().atOffset(ZoneOffset.UTC))==1;
        } catch (RuntimeException rejected) { return false; }
    }

    static boolean validClaims(Jwt proof,String subject,String session,String assurance,Instant now) {
        Object authTime=proof.getClaims().get("auth_time");
        Instant authenticated=authTime instanceof Instant it?it:
                authTime instanceof Number n?Instant.ofEpochSecond(n.longValue()):null;
        List<String> methods=proof.getClaimAsStringList("amr");
        return subject!=null&&session!=null&&subject.equals(proof.getSubject())
                &&proof.getAudience()!=null&&proof.getAudience().contains("laylatrip-admin-step-up")
                &&session.equals(proof.getClaimAsString("laylatrip_sid"))&&assurance.equals(proof.getClaimAsString("acr"))
                &&methods!=null&&methods.contains("hwk")&&authenticated!=null&&!authenticated.isAfter(now)
                &&authenticated.isAfter(now.minusSeconds(300))&&proof.getExpiresAt()!=null&&proof.getExpiresAt().isAfter(now)
                &&proof.getId()!=null&&!proof.getId().isBlank();
    }
}
