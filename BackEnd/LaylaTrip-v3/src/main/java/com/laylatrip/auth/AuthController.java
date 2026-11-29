package com.laylatrip.auth;
import com.laylatrip.user.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth;
    @org.springframework.beans.factory.annotation.Autowired private OtpController otp;
    public AuthController(AuthService auth){this.auth=auth;}
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request,@RequestHeader(value="X-Verification-Code",required=false) String code){otp.verify(request.email(),code);return auth.register(request);}
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request){return auth.login(request);}
    @PostMapping("/signin")
    public TokenResponse signin(@Valid @RequestBody LoginRequest request){return auth.login(request);}
    @PostMapping("/resend-otp")
    public java.util.Map<String,Boolean> resendOtp(@RequestBody java.util.Map<String,String> req){return otp.send(req);}
    @PostMapping("/verify-otp")
    public java.util.Map<String,Boolean> verifyOtp(@RequestBody java.util.Map<String,String> req){
        otp.checkWithoutConsuming(req.get("email"), req.get("code"));
        return java.util.Map.of("verified", true);
    }
    @PostMapping("/social")
    public org.springframework.http.ResponseEntity<java.util.Map<String,String>> social(@RequestBody(required = false) java.util.Map<String,String> req){
        return org.springframework.http.ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED)
                .body(java.util.Map.of("message", "Social login is not configured on this environment. Please sign in with email and password."));
    }
}
