package com.laylatrip.auth;
import com.laylatrip.user.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwtEncoder;
    @org.springframework.beans.factory.annotation.Autowired private org.springframework.jdbc.core.JdbcTemplate db;
    public AuthService(UserRepository users, PasswordEncoder encoder, JwtEncoder jwtEncoder) {
        this.users=users; this.encoder=encoder; this.jwtEncoder=jwtEncoder;
    }
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if(users.findByEmail(email).isPresent()) throw new EmailAlreadyUsedException();
        var user = new User(request.firstName().trim(), request.lastName().trim(), email, encoder.encode(request.password()));
        if (request.phoneNumber() != null && !request.phoneNumber().isBlank()) {
            user.setPhoneContact(request.phoneCountryCode(), request.phoneNumber());
        }
        try { return UserResponse.from(users.saveAndFlush(user)); }
        catch (DataIntegrityViolationException ex) { throw new EmailAlreadyUsedException(); }
    }
    @Transactional(readOnly=true)
    public TokenResponse login(LoginRequest request) {
        var user = users.findByEmail(normalizeEmail(request.email())).orElseThrow(InvalidLoginException::new);
        if(!encoder.matches(request.password(), user.getPasswordHash())) throw new InvalidLoginException();
        Instant now=Instant.now();
        Instant expires=now.plus(60, ChronoUnit.MINUTES);
        var claims=JwtClaimsSet.builder().issuer("laylatrip-api").subject(user.getId().toString())
                .issuedAt(now).expiresAt(expires).claim("email", user.getEmail()).claim("sv", db.queryForObject("SELECT session_version FROM app_users WHERE id=?", Integer.class,user.getId())).build();
        String token=jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new TokenResponse(token,"Bearer",3600);
    }
    private String normalizeEmail(String email){return email.trim().toLowerCase(Locale.ROOT);}
}
