package LaylaTrip.auth;

import LaylaTrip.account.AccountSessions;
import LaylaTrip.auth.service.AuthService;
import LaylaTrip.auth.service.JwtService;
import LaylaTrip.exception.EmailAlreadyExistsException;
import LaylaTrip.user.entity.Role;
import LaylaTrip.user.entity.User;
import LaylaTrip.user.repository.RoleRepository;
import LaylaTrip.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GoogleLoginTests {
    private final UserRepository users = mock(UserRepository.class);
    private final RoleRepository roles = mock(RoleRepository.class);
    private final JwtService jwt = mock(JwtService.class);
    private final AccountSessions sessions = mock(AccountSessions.class);
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final AuthService auth = new AuthService(users, roles,
            new BCryptPasswordEncoder(4), jwt, sessions, jdbc);

    private User user(long id, String email) {
        User u = new User(); u.setEmail(email); u.setFullName("Test");
        try { var f = User.class.getDeclaredField("id"); f.setAccessible(true); f.set(u, id); }
        catch (Exception e) { throw new RuntimeException(e); }
        Role r = new Role(); r.setName("USER"); u.setRoles(java.util.Set.of(r));
        return u;
    }

    @Test void existingVerifiedAccountLinksAndLogsIn() {
        User u = user(7, "a@example.com");
        when(jdbc.query(anyString(), any(RowMapper.class), eq("sub-1"))).thenReturn(List.of());
        when(users.findByEmail("a@example.com")).thenReturn(Optional.of(u));
        when(jdbc.query(anyString(), any(RowMapper.class), eq(7L))).thenReturn(List.of());
        when(sessions.state(7L)).thenReturn("ACTIVE");
        when(sessions.open(7L)).thenReturn(new AccountSessions.Session(UUID.randomUUID(), 7, "refresh"));
        when(jwt.generateToken(eq(u), any())).thenReturn("jwt");
        var res = auth.googleLogin("sub-1", "A@Example.com", "A");
        assertEquals("jwt", res.token());
        verify(jdbc).update(contains("INSERT INTO oauth_identities"), eq("sub-1"), eq(7L));
    }

    @Test void existingPendingAccountActivatesAndLinks() {
        User u = user(8, "p@example.com");
        when(jdbc.query(anyString(), any(RowMapper.class), eq("sub-3"))).thenReturn(List.of());
        when(users.findByEmail("p@example.com")).thenReturn(Optional.of(u));
        when(jdbc.query(anyString(), any(RowMapper.class), eq(8L))).thenReturn(List.of());
        when(sessions.state(8L)).thenReturn("ACTIVE");
        when(sessions.open(8L)).thenReturn(new AccountSessions.Session(UUID.randomUUID(), 8, "refresh"));
        when(jwt.generateToken(eq(u), any())).thenReturn("jwt");
        var res = auth.googleLogin("sub-3", "p@example.com", "P");
        assertEquals(8L, res.id());
        verify(jdbc).update(contains("PENDING"), eq(8L));
        verify(jdbc).update(contains("INSERT INTO oauth_identities"), eq("sub-3"), eq(8L));
    }

    @Test void conflictingGoogleSubjectIsRejected() {
        User u = user(7, "a@example.com");
        when(jdbc.query(anyString(), any(RowMapper.class), eq("sub-other"))).thenReturn(List.of());
        when(users.findByEmail("a@example.com")).thenReturn(Optional.of(u));
        when(jdbc.query(anyString(), any(RowMapper.class), eq(7L))).thenReturn(List.of("sub-1"));
        assertThrows(EmailAlreadyExistsException.class,
                () -> auth.googleLogin("sub-other", "a@example.com", "A"));
        verify(sessions, never()).open(anyLong());
    }

    @Test void linkedIdentityLogsInWithNormalSession() {
        User u = user(7, "a@example.com");
        when(jdbc.query(anyString(), any(RowMapper.class), eq("sub-1"))).thenReturn(List.of(7L));
        when(users.findById(7L)).thenReturn(Optional.of(u));
        when(sessions.state(7L)).thenReturn("ACTIVE");
        when(sessions.open(7L)).thenReturn(new AccountSessions.Session(UUID.randomUUID(), 7, "refresh"));
        when(jwt.generateToken(eq(u), any())).thenReturn("jwt");
        var res = auth.googleLogin("sub-1", "a@example.com", "A");
        assertEquals("jwt", res.token());
        assertEquals("refresh", res.refreshToken());
    }

    @Test void newGoogleUserCreatedVerifiedAndLinked() {
        when(jdbc.query(anyString(), any(RowMapper.class), eq("sub-2"))).thenReturn(List.of());
        when(users.findByEmail("b@example.com")).thenReturn(Optional.empty());
        Role r = new Role(); r.setName("USER");
        when(roles.findByName("USER")).thenReturn(Optional.of(r));
        when(users.saveAndFlush(any())).thenAnswer(i -> {
            User u = i.getArgument(0);
            try { var f = User.class.getDeclaredField("id"); f.setAccessible(true); f.set(u, 9L); }
            catch (Exception e) { throw new RuntimeException(e); }
            return u;
        });
        when(sessions.state(9L)).thenReturn("ACTIVE");
        when(sessions.open(9L)).thenReturn(new AccountSessions.Session(UUID.randomUUID(), 9, "refresh"));
        when(jwt.generateToken(any(), any())).thenReturn("jwt");
        var res = auth.googleLogin("sub-2", "b@example.com", "B");
        assertEquals(9L, res.id());
        verify(jdbc).update(contains("email_verified_at"), eq(9L));
        verify(jdbc).update(contains("INSERT INTO oauth_identities"), eq("sub-2"), eq(9L));
    }
}
