package com.laylatrip.catalog;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.*;
@Service
public class CatalogService {
    private final List<Offer> offers=List.of(
        flight("FL-CAI-DXB-A","SkyBridge Demo","Cairo → Dubai","Nonstop · Economy","CAI","DXB",7600,"09:30","13:40",8,4.6),
        flight("FL-CAI-DXB-B","CloudAir Demo","Cairo → Dubai","1 stop · Economy","CAI","DXB",6100,"06:15","12:55",6,4.2),
        flight("FL-CAI-IST-A","Atlas Wings Demo","Cairo → Istanbul","Nonstop · Economy","CAI","IST",5400,"12:00","15:20",5,4.7),
        flight("FL-CAI-LHR-A","GlobalJet Demo","Cairo → London","1 stop · Economy","CAI","LHR",12400,"02:15","10:40",4,4.5),
        flight("FL-DXB-CAI-A","SkyBridge Demo","Dubai → Cairo","Nonstop · Economy","DXB","CAI",7100,"18:20","20:40",7,4.5),
        hotel("HT-DXB-1","Palm Vista Demo","Palm Vista Hotel","Dubai Marina · 4 stars","Dubai",4300,9,4.7,"Rooftop pool · Free Wi-Fi"),
        hotel("HT-DXB-2","Urban Stay Demo","Urban Stay Downtown","Dubai Downtown · 3 stars","Dubai",2850,12,4.3,"Breakfast available · City view"),
        hotel("HT-IST-1","Bosphorus Inn Demo","Bosphorus Inn","Istanbul · 4 stars","Istanbul",3100,7,4.6,"Near historic attractions"),
        hotel("HT-CAI-1","Nile Retreat Demo","Nile Retreat","Cairo · 5 stars","Cairo",3750,10,4.8,"Nile view · Breakfast included"),
        hotel("HT-LON-1","Thames Loft Demo","Thames Loft Hotel","London · 4 stars","London",5900,5,4.5,"Central location · Free Wi-Fi")
    );
    private Offer flight(String id,String provider,String title,String subtitle,String from,String to,int price,String dep,String arr,int left,double rating){
      return new Offer(id,"FLIGHT",provider,title,subtitle,from,to,BigDecimal.valueOf(price),"EGP",dep,arr,left,rating,"Illustrative flight offer — not live inventory");
    }
    private Offer hotel(String id,String provider,String title,String subtitle,String city,int price,int left,double rating,String description){
      return new Offer(id,"HOTEL",provider,title,subtitle,"",city,BigDecimal.valueOf(price),"EGP","","",left,rating,description+" · Demo nightly rate");
    }
    public List<Offer> search(String type,String destination,String origin,String sort){
      Stream<Offer> result=offers.stream();
      if(type!=null&&!type.isBlank()&&!type.equalsIgnoreCase("ALL")) result=result.filter(o->o.type().equalsIgnoreCase(type));
      if(destination!=null&&!destination.isBlank()){
        String q=destination.trim().toLowerCase(Locale.ROOT);
        String city=switch(q){case "dxb"->"dubai";case "ist"->"istanbul";case "lhr"->"london";case "cai"->"cairo";default->q;};
        result=result.filter(o->o.destination().toLowerCase(Locale.ROOT).contains(q) || o.destination().toLowerCase(Locale.ROOT).contains(city) || o.title().toLowerCase(Locale.ROOT).contains(city));
      }
      if(origin!=null&&!origin.isBlank()) result=result.filter(o->o.type().equals("HOTEL") || o.origin().equalsIgnoreCase(origin.trim()));
      Comparator<Offer> comparator="rating".equalsIgnoreCase(sort)?Comparator.comparingDouble(Offer::rating).reversed():Comparator.comparing(Offer::price);
      return result.sorted(comparator).toList();
    }
    public Optional<Offer> get(String id){return offers.stream().filter(o->o.id().equals(id)).findFirst();}
    public List<Offer> all(){return offers;}
}
