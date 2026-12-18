package LaylaTrip.auth.service;

import LaylaTrip.auth.dto.*;
import LaylaTrip.account.AccountSessions;
import LaylaTrip.user.entity.User;
import LaylaTrip.user.entity.Role;
import LaylaTrip.user.repository.UserRepository;
import LaylaTrip.user.repository.RoleRepository;
import LaylaTrip.exception.*;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AccountSessions accountSessions;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    private final LaylaTrip.account.OtpService otp;
    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService, AccountSessions accountSessions,
            org.springframework.jdbc.core.JdbcTemplate jdbc, LaylaTrip.account.OtpService otp) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.accountSessions = accountSessions;
        this.jdbc = jdbc;
        this.otp = otp;
        this.dummyPasswordHash =
                passwordEncoder.encode("unused-login-placeholder");
    }

    @Transactional
    public AuthResponse register(RegisterRequest request, boolean legacyResponse, String ip) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        String encoded = passwordEncoder.encode(request.password());
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException();
        }

        Role role = roleRepository.findByName("USER")
                .orElseThrow(() ->
                    new IllegalStateException("Default role not found"));

        User user = new User();

        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(request.phone());

        user.setPasswordHash(
                encoded
        );

        user.setRoles(new HashSet<>(Set.of(role)));

        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            Throwable cause = ex;

            while (cause != null) {
                if (cause instanceof
                    org.hibernate.exception.ConstraintViolationException c
                    && "users_email_key".equals(c.getConstraintName())) {
                    throw new EmailAlreadyExistsException();
                }
                cause = cause.getCause();
            }

            throw ex;
        }

        if (!legacyResponse) {
            otp.issue(user.getId(), LaylaTrip.account.OtpService.Purpose.ACTIVATE, email, "en", ip);
        }
        return legacyResponse ? buildResponse(user, accountSessions.open(user.getId())) : null;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidCredentialsException();
        }

        User user = userRepository.lockByEmail(email)
                .orElse(null);

        String hash = user == null
                ? dummyPasswordHash
                : user.getPasswordHash();

        boolean valid = passwordEncoder.matches(
                request.password(), hash
        );

        if (user == null || !valid || Set.of("DEACTIVATED","SUSPENDED").contains(accountSessions.state(user.getId()))) {
            throw new InvalidCredentialsException();
        }

        return buildResponse(user, accountSessions.open(user.getId()));
    }

    @Transactional
    public AuthResponse refresh(String token) {
        AccountSessions.Session session = accountSessions.rotate(token);
        if (session == null || Set.of("DEACTIVATED","SUSPENDED").contains(accountSessions.state(session.user()))) return null;
        return userRepository.findById(session.user()).map(user -> buildResponse(user, session)).orElse(null);
    }

    /**
     * Google sign-in after ID-token validation (email_verified=true enforced
     * by GoogleOAuthService). Linked identity logs in; a verified Google
     * email matching an existing account links to it (activating a
     * pending/unverified account, since Google proved mailbox ownership);
     * a brand-new email creates a verified ACTIVE account. Only a
     * conflicting different Google subject already linked to that account
     * is rejected.
     */
    @Transactional
    public AuthResponse googleLogin(String subject, String rawEmail, String name) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        var linked = jdbc.query(
            "SELECT user_id FROM oauth_identities WHERE provider='google' AND subject=?",
            (rs, i) -> rs.getLong(1), subject);
        User user;
        if (!linked.isEmpty()) {
            user = userRepository.findById(linked.getFirst())
                    .orElseThrow(InvalidCredentialsException::new);
        } else if (userRepository.findByEmail(email).isPresent()) {
            user = userRepository.findByEmail(email).get();
            var existingSubjects = jdbc.query(
                "SELECT subject FROM oauth_identities WHERE provider='google' AND user_id=?",
                (rs, i) -> rs.getString(1), user.getId());
            if (!existingSubjects.isEmpty() && !existingSubjects.contains(subject)) {
                throw new EmailAlreadyExistsException();
            }
            // Google verified the mailbox: activate pending/unverified,
            // never resurrect SUSPENDED/DEACTIVATED (checked below).
            jdbc.update("UPDATE users SET email_verified_at=COALESCE(email_verified_at, now()), "
                    + "account_state=CASE WHEN account_state IN ('PENDING','LEGACY') "
                    + "THEN 'ACTIVE' ELSE account_state END WHERE id=?", user.getId());
            if (existingSubjects.isEmpty()) {
                jdbc.update("INSERT INTO oauth_identities(provider,subject,user_id) VALUES ('google',?,?)",
                        subject, user.getId());
            }
        } else {
            Role role = roleRepository.findByName("USER")
                    .orElseThrow(() -> new IllegalStateException("Default role not found"));
            user = new User();
            user.setFullName(name == null || name.isBlank() ? email : name.trim());
            user.setEmail(email);
            // Unusable random password: Google-only account, no password login.
            user.setPasswordHash(passwordEncoder.encode(
                    java.util.UUID.randomUUID() + java.util.UUID.randomUUID().toString()));
            user.setRoles(new HashSet<>(Set.of(role)));
            user = userRepository.saveAndFlush(user);
            jdbc.update("UPDATE users SET email_verified_at=now(), account_state='ACTIVE' WHERE id=?",
                    user.getId());
            jdbc.update("INSERT INTO oauth_identities(provider,subject,user_id) VALUES ('google',?,?)",
                    subject, user.getId());
        }
        if (Set.of("DEACTIVATED", "SUSPENDED").contains(accountSessions.state(user.getId()))) {
            throw new InvalidCredentialsException();
        }
        return buildResponse(user, accountSessions.open(user.getId()));
    }

    private AuthResponse buildResponse(User user, AccountSessions.Session session) {

        Set<String> roles = user.getRoles()
                .stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        return new AuthResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                roles,
                jwtService.generateToken(user, session.id()),
                session.refreshToken(),
                Boolean.TRUE.equals(jdbc.queryForObject(
                        "SELECT email_verified_at IS NOT NULL FROM users WHERE id=?",
                        Boolean.class, user.getId()))
        );
    }
}