package com.laylatrip.content;
import jakarta.persistence.*;
@Entity @Table(name="site_promotions")
public class SitePromotion {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public String title;
 @Column(nullable=false) public String subtitle;
 @Column(nullable=false) public String description;
 @Column(nullable=false) public String badge;
 @Column(name="destination_code") public String destinationCode;
 @Column(name="display_order") public Integer displayOrder;
 @Column(nullable=false) public boolean visible;
}
