package com.laylatrip.content;
import jakarta.persistence.*;
@Entity @Table(name="site_hotel_picks")
public class SiteHotelPick {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public String city;
 @Column(name="city_code",nullable=false) public String cityCode;
 @Column(name="hotel_name",nullable=false) public String hotelName;
 @Column(name="display_order") public Integer displayOrder;
 @Column(nullable=false) public boolean visible;
}
