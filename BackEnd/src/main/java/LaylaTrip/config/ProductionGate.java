package LaylaTrip.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import java.net.URI;

@Configuration
class ProductionGate {
    @Bean
    static BeanFactoryPostProcessor blockUnapprovedProduction(Environment env) {
        return beanFactory -> {
            if(env.acceptsProfiles(Profiles.of("prod","production"))) {
                throw new IllegalStateException("Production release is gated pending security and operational approval");
            }
            boolean test=env.acceptsProfiles(Profiles.of("test"));
            supplier(env,"app.duffel.base-url","api.duffel.com",test);
            supplier(env,"app.liteapi.base-url","api.liteapi.travel",test);
            supplier(env,"app.liteapi.booking-base-url","book.liteapi.travel",test);
        };
    }

    private static void supplier(Environment env,String property,String host,boolean test) {
        URI uri=URI.create(env.getRequiredProperty(property));
        boolean publicHost="https".equals(uri.getScheme()) && host.equalsIgnoreCase(uri.getHost())
                && (uri.getPort()==-1||uri.getPort()==443);
        boolean testHost=test && "http".equals(uri.getScheme()) && "127.0.0.1".equals(uri.getHost()) && uri.getPort()>0;
        if ((!publicHost&&!testHost)||uri.getRawUserInfo()!=null||uri.getRawQuery()!=null||uri.getRawFragment()!=null
                || !(uri.getRawPath().isEmpty()||uri.getRawPath().equals("/")))
            throw new IllegalStateException("Invalid supplier origin configuration");
    }
}
