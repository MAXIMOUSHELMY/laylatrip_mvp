package LaylaTrip.ops;

import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.lang.reflect.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;

@RestController
class OpenApiController {
    private static final Pattern ROUTE_REGEX=Pattern.compile("\\{([A-Za-z][A-Za-z0-9_]*):[^{}]+}");
    private static final Set<String> PUBLIC=Set.of("/api/auth/register","/api/auth/login","/api/auth/refresh",
            "/api/auth/password-reset/request","/api/auth/password-reset/confirm","/api/payments/webhooks/sandbox");
    private final RequestMappingHandlerMapping mappings;

    OpenApiController(@Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings) {
        this.mappings=mappings;
    }

    @GetMapping("/api/docs/openapi")
    Map<String,Object> spec() {
        Map<String,Map<String,Object>> paths=new TreeMap<>();
        mappings.getHandlerMethods().forEach((mapping,handler)->{
            if(!handler.getBeanType().getName().startsWith("LaylaTrip.")
                    || handler.getBeanType().getName().contains("BackendApplicationTests")) return;
            for(String raw:mapping.getPatternValues()) {
                if(!raw.startsWith("/api/")||raw.equals("/api/docs/openapi")) continue;
                String path=ROUTE_REGEX.matcher(raw).replaceAll("{$1}");
                for(var method:mapping.getMethodsCondition().getMethods()) {
                    var operation=describe(handler.getMethod(),path);
                    operation.put("operationId",method.name().toLowerCase(Locale.ROOT)+"_"
                            +handler.getBeanType().getSimpleName()+"_"+handler.getMethod().getName()+"_"
                            +path.replaceAll("[^A-Za-z0-9]","_"));
                    paths.computeIfAbsent(path,ignored->new TreeMap<>()).put(method.name().toLowerCase(Locale.ROOT),operation);
                }
            }
        });
        return Map.of("openapi","3.1.0","info",Map.of("title","LaylaTrip API","version","0.1.0"),
                "paths",paths,"security",List.of(Map.of("bearerAuth",List.of())),
                "components",Map.of("securitySchemes",Map.of("bearerAuth",
                        Map.of("type","http","scheme","bearer","bearerFormat","JWT"))));
    }

    private Map<String,Object> describe(Method method,String path) {
        Map<String,Object> operation=new LinkedHashMap<>();
        operation.put("summary",method.getName());
        var tag=path.split("/")[2];
        operation.put("tags",List.of(tag));
        if(PUBLIC.contains(path)) operation.put("security",List.of());
        List<Map<String,Object>> parameters=new ArrayList<>();
        for(var p:method.getParameters()) {
            var pv=p.getAnnotation(PathVariable.class);
            var qp=p.getAnnotation(RequestParam.class);
            var header=p.getAnnotation(RequestHeader.class);
            var body=p.getAnnotation(RequestBody.class);
            if(pv!=null) parameters.add(param("path",name(pv.name(),pv.value(),p),true,p));
            if(qp!=null) {
                var query=param("query",name(qp.name(),qp.value(),p),
                        qp.required()&&ValueConstants.DEFAULT_NONE.equals(qp.defaultValue()),p);
                if (!ValueConstants.DEFAULT_NONE.equals(qp.defaultValue())) {
                    @SuppressWarnings("unchecked")
                    var rules=(Map<String,Object>)query.get("schema");
                    String value=qp.defaultValue();
                    // Avoid publishing integer defaults that cannot round-trip in JavaScript.
                    if (p.getType()==int.class) rules.put("default",Integer.valueOf(value));
                    else if (p.getType()==boolean.class) rules.put("default",Boolean.valueOf(value));
                    else if (p.getType()!=long.class) rules.put("default",value);
                }
                parameters.add(query);
            }
            if(header!=null) parameters.add(param("header",name(header.name(),header.value(),p),header.required(),p));
            if(body!=null) operation.put("requestBody",Map.of("required",body.required(),
                    "content",Map.of("application/json",Map.of("schema",constrained(p.getAnnotatedType(),p,0)))));
        }
        if(path.equals("/api/payments/webhooks/sandbox")) operation.put("requestBody",Map.of("required",true,
                "content",Map.of("application/json",Map.of("schema",Map.of("type","object")))));
        if(!parameters.isEmpty()) operation.put("parameters",parameters);
        var status=method.getAnnotation(ResponseStatus.class);
        String success=status==null?"200":Integer.toString(
                (status.code()==HttpStatus.INTERNAL_SERVER_ERROR?status.value():status.code()).value());
        if(path.equals("/api/auth/register")) success="202";
        Map<String,Object> responses=new TreeMap<>();
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("description","Success");
        if(method.getReturnType()!=void.class&&!success.equals("202")&&!success.equals("204")) {
            String type=path.endsWith("/stream")?"text/event-stream":path.endsWith("/synthesize")?"audio/wav":"application/json";
            result.put("content",Map.of(type,Map.of("schema",type.equals("application/json")
                    ?schema(method.getGenericReturnType(),0):Map.of("type","string"))));
        }
        responses.put(success,result);
        responses.put("default",Map.of("description","Error. Security and transport errors may have an empty body.",
                "content",Map.of("application/json",Map.of("schema",schema(LaylaTrip.exception.ErrorResponse.class,0)))));
        operation.put("responses",responses);
        return operation;
    }

    private static Map<String,Object> param(String in,String name,boolean required,Parameter parameter) {
        return Map.of("in",in,"name",name,"required",required,"schema",constrained(parameter.getAnnotatedType(),parameter,0));
    }

    private static String name(String name,String value,Parameter p) {
        return !name.isEmpty()?name:!value.isEmpty()?value:p.getName();
    }

    private static Map<String,Object> schema(Type type,int depth) {
        if(depth>12) return Map.of();
        if(type instanceof ParameterizedType generic) {
            if(generic.getRawType()==ResponseEntity.class) return schema(generic.getActualTypeArguments()[0],depth+1);
            if(generic.getRawType() instanceof Class<?> raw&&Collection.class.isAssignableFrom(raw))
                return Map.of("type","array","items",schema(generic.getActualTypeArguments()[0],depth+1));
            if(generic.getRawType() instanceof Class<?> raw&&Map.class.isAssignableFrom(raw)) return Map.of("type","object");
        }
        if(!(type instanceof Class<?> c)) return Map.of();
        if(c==String.class || c==java.util.UUID.class || java.time.temporal.TemporalAccessor.class.isAssignableFrom(c))
            return c==java.util.UUID.class?Map.of("type","string","format","uuid"):
                    c==java.time.LocalDate.class?Map.of("type","string","format","date"):
                    c==java.time.Instant.class||c==java.time.OffsetDateTime.class?Map.of("type","string","format","date-time"):
                    Map.of("type","string");
        if(c==boolean.class||c==Boolean.class) return Map.of("type","boolean");
        if(Set.of(long.class,int.class,Long.class,Integer.class).contains(c)) return Map.of("type","integer");
        if(Number.class.isAssignableFrom(c)) return Map.of("type","number");
        if(c.isEnum()) return Map.of("type","string","enum",Arrays.stream(c.getEnumConstants()).map(Object::toString).toList());
        if(c.isRecord()) {
            Map<String,Object> fields=new TreeMap<>();
            List<String> required=new ArrayList<>();
            for(var field:c.getRecordComponents()) {
                var accessor=field.getAccessor();
                fields.put(field.getName(),constrained(field.getAnnotatedType(),accessor,depth+1));
                if(field.getType().isPrimitive()||accessor.isAnnotationPresent(NotNull.class)
                        ||accessor.isAnnotationPresent(NotBlank.class)||accessor.isAnnotationPresent(NotEmpty.class))
                    required.add(field.getName());
            }
            return Map.of("type","object","properties",fields,"required",required);
        }
        return Map.of();
    }

    private static Map<String,Object> constrained(AnnotatedType type, AnnotatedElement declaration, int depth) {
        var rules=new LinkedHashMap<>(schema(type.getType(),depth));
        if(depth<=12&&"array".equals(rules.get("type"))&&type instanceof AnnotatedParameterizedType collection) {
            var item=collection.getAnnotatedActualTypeArguments()[0];
            rules.put("items",constrained(item,item,depth+1));
        }
        var size=declaration.getAnnotation(Size.class);
        boolean array="array".equals(rules.get("type"));
        if(size!=null&&(array||"string".equals(rules.get("type")))) {
            if(size.min()>0) rules.put(array?"minItems":"minLength",size.min());
            if(size.max()!=Integer.MAX_VALUE) rules.put(array?"maxItems":"maxLength",size.max());
        }
        if(declaration.isAnnotationPresent(NotBlank.class)) rules.putIfAbsent("minLength",1);
        if(declaration.isAnnotationPresent(NotEmpty.class)) rules.putIfAbsent(array?"minItems":"minLength",1);
        if(declaration.isAnnotationPresent(Email.class)) rules.put("format","email");
        var pattern=declaration.getAnnotation(jakarta.validation.constraints.Pattern.class);
        if(pattern!=null) rules.put("pattern","^(?:"+pattern.regexp()+")$");
        var min=declaration.getAnnotation(Min.class);
        var max=declaration.getAnnotation(Max.class);
        if(min!=null) rules.put("minimum",min.value());
        if(max!=null) rules.put("maximum",max.value());
        var decimal=declaration.getAnnotation(DecimalMin.class);
        if(decimal!=null) rules.put(decimal.inclusive()?"minimum":"exclusiveMinimum",new BigDecimal(decimal.value()));
        if(declaration.isAnnotationPresent(Positive.class)) rules.put("exclusiveMinimum",0);
        if(declaration.isAnnotationPresent(PositiveOrZero.class)) rules.put("minimum",0);
        return rules;
    }
}
