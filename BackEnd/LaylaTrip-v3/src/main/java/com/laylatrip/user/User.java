package com.laylatrip.user;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity
@Table(name = "app_users")
public class User {
    @Id private UUID id;
    @Column(nullable=false, length=80) private String firstName;
    @Column(nullable=false, length=80) private String lastName;
    @Column(nullable=false, unique=true, length=254) private String email;
    @Column(name="password_hash", nullable=false, length=100) private String passwordHash;
    @Column(nullable=false, updatable=false) private Instant createdAt;
    @Column(name="phone_country_code", length=5) private String phoneCountryCode;
    @Column(name="phone_number", length=15) private String phoneNumber;
    // Matches V12 and keeps Hibernate-generated test schemas in sync.
    @Column(name="session_version", nullable=false, updatable=false)
    private int sessionVersion = 0;
    protected User() { }
    public User(String firstName, String lastName, String email, String passwordHash) {
        this.id=UUID.randomUUID(); this.firstName=firstName; this.lastName=lastName;
        this.email=email; this.passwordHash=passwordHash; this.createdAt=Instant.now();
    }
    public void setPhoneContact(String dial, String phone) {
        this.phoneCountryCode = dial;
        this.phoneNumber = phone;
    }
    public void rename(String first, String last){this.firstName=first;this.lastName=last;}
    public String getPhoneCountryCode(){return phoneCountryCode;}
    public String getPhoneNumber(){return phoneNumber;}
    public UUID getId(){return id;}
    public String getFirstName(){return firstName;}
    public String getLastName(){return lastName;}
    public String getEmail(){return email;}
    public String getPasswordHash(){return passwordHash;}
    public Instant getCreatedAt(){return createdAt;}
}
