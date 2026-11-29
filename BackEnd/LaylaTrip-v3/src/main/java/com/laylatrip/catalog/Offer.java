package com.laylatrip.catalog;
import java.math.BigDecimal;
public record Offer(String id,String type,String provider,String title,String subtitle,String origin,String destination,
                    BigDecimal price,String currency,String departure,String arrival,int availability,double rating,String description) {}
