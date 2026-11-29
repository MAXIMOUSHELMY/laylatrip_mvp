package com.laylatrip.booking;
import com.laylatrip.catalog.*;
import com.laylatrip.common.BadRequestException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class BookingService {
 private final BookingRepository bookings; private final CatalogService catalog;
 public BookingService(BookingRepository bookings,CatalogService catalog){this.bookings=bookings;this.catalog=catalog;}
 @Transactional
 public Booking create(UUID user,String offerId,String key){
  if(key==null||key.isBlank()||key.length()>100) throw new BadRequestException("Idempotency-Key required (max 100 characters)");
  Optional<Booking> existing=bookings.findByUserIdAndIdempotencyKey(user,key);
  if(existing.isPresent()){
   if(!existing.get().getOfferId().equals(offerId)) throw new BadRequestException("Idempotency key already used for another offer");
   return existing.get();
  }
  var offer=catalog.get(offerId).orElseThrow(()->new BadRequestException("Unknown offer"));
  if(offer.availability()<1) throw new BadRequestException("Offer not available");
  // DEMO ONLY: Snapshot price; real suppliers require re-pricing + availability confirmation.
  var booking=new Booking(user,key,offer.id(),offer.type(),offer.title(),offer.price(),offer.currency());
  try {return bookings.saveAndFlush(booking);} catch(org.springframework.dao.DataIntegrityViolationException e){
   return bookings.findByUserIdAndIdempotencyKey(user,key).orElseThrow(()->e);
  }
 }
 public List<Booking> mine(UUID user){return bookings.findAllByUserIdOrderByCreatedAtDesc(user);}
 @Transactional public Booking cancel(UUID user,UUID id){
  var booking=bookings.findById(id).filter(b->b.getUserId().equals(user)).orElseThrow(()->new BadRequestException("Booking not found"));
  booking.cancel();return booking;
 }
 @Transactional public Booking pay(UUID user,UUID id){
  var booking=bookings.findById(id).filter(b->b.getUserId().equals(user)).orElseThrow(()->new BadRequestException("Booking not found"));
  if(booking.getStatus().equals("DEMO_PAID")) return booking;
  booking.markPaid();return booking;
 }
}
