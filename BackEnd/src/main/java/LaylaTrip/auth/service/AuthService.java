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
    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService, AccountSessions accountSessions) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.accountSessions = accountSessions;
        this.dummyPasswordHash =
                passwordEncoder.encode("unused-login-placeholder");
    }

    @Transactional
    public AuthResponse register(RegisterRequest request, boolean legacyResponse) {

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
                session.refreshToken()
        );
    }
}