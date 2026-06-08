package az.aladdin.announcementparser.config;

import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(AppProperties.class)
public class AppConfig {

    @Bean
    RestTemplate restTemplate(RestTemplateBuilder builder, AppProperties properties) {
        RestTemplateBuilder customized = builder
                .connectTimeout(Duration.ofSeconds(15))
                .readTimeout(Duration.ofSeconds(90))
                .defaultHeader("User-Agent", properties.scraper().userAgent())
                .defaultHeader("Accept-Language", "az-AZ,az;q=0.9,en-US;q=0.8,en;q=0.7");
        String proxyUrl = properties.scraper().httpProxy();
        if (StringUtils.hasText(proxyUrl)) {
            URI uri = URI.create(proxyUrl);
            int port = uri.getPort() > 0 ? uri.getPort() : 80;
            Proxy proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(uri.getHost(), port));
            customized = customized.requestFactory(() -> {
                SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
                factory.setProxy(proxy);
                return factory;
            });
        }
        return customized.build();
    }
}
