package com.laylatrip.user;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestController
@RequestMapping("/api/v1/users")
public class MeController {
    private final UserRepository users;
    public MeController(UserRepository users){this.users=users;}
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return users.findById(UUID.fromString(jwt.getSubject())).map(UserResponse::from)
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
    public record ProfileUpdate(String firstName,String lastName) {}
    @PatchMapping("/me")
    @org.springframework.transaction.annotation.Transactional
    public UserResponse update(@AuthenticationPrincipal Jwt jwt,@RequestBody ProfileUpdate body){
        if(body.firstName()==null || body.lastName()==null || body.firstName().isBlank() || body.lastName().isBlank() || body.firstName().trim().length()>80 || body.lastName().trim().length()>80) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid name");
        User u=users.findById(UUID.fromString(jwt.getSubject())).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        u.rename(body.firstName().trim(),body.lastName().trim());return UserResponse.from(users.save(u));
    }
}
