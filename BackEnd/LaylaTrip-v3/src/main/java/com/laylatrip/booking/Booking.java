package com.laylatrip.booking;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="travel_bookings",uniqueConstraints=@UniqueConstraint(columnNames={"user_id","idempotency_key"}))
public class Booking {
 @Id private UUID id;
 @Column(name="user_id",nullable=false) private UUID userId;
 @Column(name="idempotency_key",nullable=false,length=100) private String idempotencyKey;
 @Column(nullable=false) private String offerId;
 @Column(nullable=false) private String offerType;
 @Column(nullable=false) private String title;
 @Column(nullable=false) private BigDecimal amount;
 @Column(nullable=false) private String currency;
 @Column(nullable=false) private String status;
 @Column(nullable=false) private Instant createdAt;
 protected Booking(){}
 public Booking(UUID userId,String key,String offerId,String offerType,String title,BigDecimal amount,String currency){
  this.id=UUID.randomUUID();this.userId=userId;this.idempotencyKey=key;this.offerId=offerId;
  this.offerType=offerType;this.title=title;this.amount=amount;this.currency=currency;
  this.status="PENDING_PAYMENT";this.createdAt=Instant.now();
 }
 public UUID getId(){return id;} public UUID getUserId(){return userId;}
 public String getIdempotencyKey(){return idempotencyKey;} public String getOfferId(){return offerId;}
 public String getOfferType(){return offerType;} public String getTitle(){return title;}
 public BigDecimal getAmount(){return amount;} public String getCurrency(){return currency;}
 public String getStatus(){return status;} public Instant getCreatedAt(){return createdAt;}
 public void markPaid(){if(!status.equals("PENDING_PAYMENT")) throw new IllegalStateException("Only pending bookings can be paid");status="DEMO_PAID";}
 public void cancel(){if(status.equals("DEMO_PAID")) throw new IllegalStateException("Paid bookings require refund flow");status="CANCELLED";}
}
