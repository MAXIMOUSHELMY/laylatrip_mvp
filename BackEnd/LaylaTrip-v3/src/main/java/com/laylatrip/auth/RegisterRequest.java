package com.laylatrip.auth;
import jakarta.validation.constraints.*;
public record RegisterRequest(
    @NotBlank @Size(max=80) String firstName,
    @NotBlank @Size(max=80) String lastName,
    @NotBlank @Email @Size(max=254) String email,
    @NotBlank @Size(min=8, max=72) String password,
    @Pattern(regexp="^\\+[1-9][0-9]{0,3}$") String phoneCountryCode,
    @Pattern(regexp="^[0-9]{6,15}$") String phoneNumber
) {
    @AssertTrue(message="Phone number and country code must be provided together")
    public boolean isPhoneContactValid(){
        boolean hasPhone = phoneNumber != null && !phoneNumber.isBlank();
        boolean hasDial = phoneCountryCode != null && !phoneCountryCode.isBlank();
        return hasPhone == hasDial;
    }
    public RegisterRequest(String firstName,String lastName,String email,String password){
        this(firstName,lastName,email,password,null,null);
    }
}
