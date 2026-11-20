package om.osos.dashboard.host;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@AutoConfiguration(after = {JacksonAutoConfiguration.class, WebMvcAutoConfiguration.class})
@ConditionalOnProperty(prefix = "osos.dashboard", name = "base-url")
@EnableConfigurationProperties(OsosDashboardProperties.class)
public class OsosDashboardAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public DashboardGateway ososDashboardGateway(OsosDashboardProperties properties, ObjectProvider<ObjectMapper> mapper) {
        return new DashboardGateway(properties, mapper.getIfAvailable(ObjectMapper::new));
    }

    @Bean
    @ConditionalOnMissingBean
    public OsosDashboardClient ososDashboardClient(DashboardGateway gateway, OsosDashboardUserProvider users,
                                                   ObjectProvider<ObjectMapper> mapper) {
        return new OsosDashboardClient(gateway, users, mapper.getIfAvailable(ObjectMapper::new));
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    static class WebConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public OsosDashboardExceptionHandler ososDashboardExceptionHandler() {
            return new OsosDashboardExceptionHandler();
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    @ConditionalOnProperty(prefix = "osos.dashboard", name = "proxy-enabled", havingValue = "true", matchIfMissing = true)
    static class ProxyConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public OsosDashboardProxyController ososDashboardProxyController(DashboardGateway gateway,
                                                                         OsosDashboardUserProvider users,
                                                                         OsosDashboardProperties properties) {
            return new OsosDashboardProxyController(gateway, users, properties.normalizedRoutePrefix());
        }

        @Bean
        public SmartInitializingSingleton ososDashboardProxyMapping(
                @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mapping,
                OsosDashboardProxyController controller,
                OsosDashboardProperties properties) {
            return () -> mapping.registerMapping(
                    RequestMappingInfo.paths(properties.normalizedRoutePrefix() + "/**")
                            .options(mapping.getBuilderConfiguration())
                            .build(),
                    controller,
                    ReflectionUtils.findMethod(OsosDashboardProxyController.class, "forward",
                            HttpServletRequest.class, HttpServletResponse.class));
        }
    }
}
