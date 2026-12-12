package org.example.config;

import lombok.RequiredArgsConstructor;
import org.example.security.AppUserDetailsService;
import org.example.security.JwtAuthenticationFilter;
import org.example.security.JwtService;
import org.example.security.RestAccessDeniedHandler;
import org.example.security.RestAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Biztonsági konfiguráció.
 * <ul>
 *   <li>Állapotmentes JWT hitelesítés (nincs session, nincs CSRF-kitettség, mert a token
 *       fejlécben utazik, nem cookie-ban).</li>
 *   <li>A publikus végpontokon kívül minden hitelesítést kér.</li>
 *   <li>Szerepkör-szintű jogosultság két rétegben: URL-szabályok itt, és
 *       {@code @PreAuthorize} a controllereken (lásd docs/03_design/api.md jogosultsági mátrix).</li>
 *   <li>CORS-t a backend nem kezel: kívülről csak a gateway érhető el.</li>
 * </ul>
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String OPERATOR = "OPERATOR";
    private static final String CLIENT = "CLIENT";

    private final JwtService jwtService;
    private final AppUserDetailsService userDetailsService;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .requestMatchers("/api/v1/public/**").permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/error").permitAll()
                        // Szerepkör-szabályok URL-szinten is, hogy a jogosulatlan kérés még a
                        // kéréstörzs validálása előtt 403-at kapjon (a controllerek @PreAuthorize
                        // annotációi második védelmi vonalként megmaradnak).
                        .requestMatchers("/api/v1/users/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/clients/**", "/api/v1/parcels/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/v1/apms").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/apms/**").hasRole(ADMIN)
                        .requestMatchers("/api/v1/clients/**", "/api/v1/dashboard/**", "/api/v1/audit/**")
                            .hasAnyRole(ADMIN, OPERATOR)
                        .requestMatchers(HttpMethod.GET, "/api/v1/notifications").hasAnyRole(ADMIN, OPERATOR)
                        .requestMatchers(HttpMethod.GET, "/api/v1/parcels/*/audit").hasAnyRole(ADMIN, OPERATOR)
                        .requestMatchers(HttpMethod.GET, "/api/v1/parcels/*/pickup-code").hasRole(CLIENT)
                        .requestMatchers(HttpMethod.POST, "/api/v1/parcels").hasAnyRole(ADMIN, OPERATOR)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/parcels/*").hasAnyRole(ADMIN, OPERATOR)
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/parcels/*/status",
                                "/api/v1/parcels/*/deliver-to-apm", "/api/v1/parcels/*/return")
                            .hasAnyRole(ADMIN, OPERATOR)
                        .anyRequest().authenticated())
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, userDetailsService),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
