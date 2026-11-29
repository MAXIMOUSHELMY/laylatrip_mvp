package com.laylatrip.assistant;
import com.fasterxml.jackson.databind.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.util.*;
import java.util.concurrent.Semaphore;
@RestController @RequestMapping("/api/v1/agent")
public class AgentController {
 private final String model; private final RestClient http; private final ObjectMapper json;
 private final Semaphore slots=new Semaphore(2);
 private static final Set<String> FIELDS=Set.of("flightFrom","flightTo","depart","adults","children","nights","budget","currency","package");
 public AgentController(@Value("${LAYLA_OLLAMA_MODEL:}") String model,@Value("${LAYLA_OLLAMA_URL:http://127.0.0.1:11434}") String url,ObjectMapper json){this.model=model;this.json=json;var f=new SimpleClientHttpRequestFactory();f.setConnectTimeout(2000);f.setReadTimeout(60000);this.http=RestClient.builder().requestFactory(f).baseUrl(url).build();}
 @PostMapping("/interpret") public Map<String,Object> interpret(@RequestBody JsonNode req){
  if(model.isBlank()||!req.path("message").isTextual()||req.path("message").asText().length()>1000||!slots.tryAcquire())return Map.of("available",false);
  try {
   var context=json.createObjectNode(); for(String k:FIELDS){JsonNode n=req.path("context").path(k);if(n.isValueNode()&&n.toString().length()<=64)context.set(k,n);}
   String prompt="You are Layla, a multilingual travel assistant. Understand natural language and dialects including Egyptian Arabic. Reply in the language of the latest message, or the user's preferred language if ambiguous. Preserve known trip context unless changed. For travel planning return action search only when the user asks to find or change offers; use chat for unrelated questions and greetings. For cancellation or order lookup use orders; do not execute any action. Use ISO dates and IATA codes. Ask for missing details. Never invent prices, availability, bookings, cancellation or refunds. Do not request sensitive data. Output only JSON. Today: "+java.time.LocalDate.now();
   var props=new LinkedHashMap<String,Object>();props.put("reply",Map.of("type","string"));props.put("action",Map.of("type","string","enum",List.of("chat","search","orders")));props.put("language",Map.of("type","string"));
   for(String k:FIELDS){String type=Set.of("adults","children","nights").contains(k)?"integer":k.equals("budget")?"number":k.equals("package")?"boolean":"string";props.put(k,Map.of("type",List.of(type,"null")));}
   var schema=Map.of("type","object","properties",props,"required",List.of("reply","action","language"),"additionalProperties",false);
   var user=json.createObjectNode().put("message",req.path("message").asText()).put("preferredLanguage",req.path("language").asText("en").substring(0,Math.min(16,req.path("language").asText("en").length())));user.set("context",context);
   JsonNode response=http.post().uri("/api/chat").body(Map.of("model",model,"messages",List.of(Map.of("role","system","content",prompt),Map.of("role","user","content",user.toString())),"format",schema,"stream",false,"options",Map.of("temperature",0,"num_predict",512))).retrieve().body(JsonNode.class);
   if(response==null)return Map.of("available",false);JsonNode raw=json.readTree(response.path("message").path("content").asText());if(raw==null||!raw.isObject())return Map.of("available",false);
   var safe=json.createObjectNode();for(String k:FIELDS){JsonNode n=raw.path(k);if(n.isValueNode()&&!n.isNull()&&n.toString().length()<=64)safe.set(k,n);}
   String reply=raw.path("reply").asText("");safe.put("reply",reply.substring(0,Math.min(1500,reply.length())));String action=raw.path("action").asText("chat");safe.put("action",Set.of("search","orders","chat").contains(action)?action:"chat");String lang=raw.path("language").asText("en");safe.put("language",lang.matches("[A-Za-z]{2,3}(-[A-Za-z]{2,8})?")?lang:"en");return Map.of("available",true,"intent",safe);
  }catch(Exception e){return Map.of("available",false);}finally{slots.release();}
 }
}
