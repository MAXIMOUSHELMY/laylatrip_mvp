package com.laylatrip.content;
import jakarta.persistence.*;
@Entity @Table(name="site_destinations")
public class SiteDestination {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public String city;
 @Column(nullable=false) public String country;
 @Column(nullable=false) public String slug;
 @Column(name="airport_code",nullable=false) public String airportCode;
 @Column(nullable=false) public String region;
 @Column(name="image_path",nullable=false) public String imagePath;
 @Column(name="display_order") public Integer displayOrder;
 @Column(nullable=false) public boolean visible;
}
