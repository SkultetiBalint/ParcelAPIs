package org.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

/**
 * HTTP kliens a ParcelAPI felé. A JDK beépített HttpClient-je minden metódust
 * (a PATCH-et is) támogat, így nincs szükség külön HTTP könyvtárra.
 */
@Configuration
public class ParcelAPIConfig {

    @Bean
    public RestClient backendRestClient(RestClient.Builder builder, GatewayProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(properties.connectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        return builder
                .requestFactory(requestFactory)
                .build();
    }
}
