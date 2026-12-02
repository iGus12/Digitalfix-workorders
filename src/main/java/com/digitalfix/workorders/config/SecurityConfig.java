
package com.digitalfix.workorders.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .csrf(csrf -> csrf.disable())

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .authorizeHttpRequests(auth -> auth

                // CONSULTAR ORDENES DE TRABAJO
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/workorders/**"
                )
                .hasAnyRole("Admin", "Supervisor", "Cliente")

                // CREAR ORDENES DE TRABAJO
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/workorders"
                )
                .hasAnyRole("Admin", "Cliente")

                // ACTUALIZAR Y CERRAR ORDENES
                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/workorders/*/status"
                )
                .hasAnyRole("Admin", "Supervisor")

                // BLOQUEAR OTRAS SOLICITUDES
                .anyRequest().denyAll()
            )

            // AUTENTICACION JWT MICROSOFT ENTRA ID
            .oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwt ->
                    jwt.jwtAuthenticationConverter(
                        jwtAuthenticationConverter()
                    )
                )
            );

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter converter =
                new JwtGrantedAuthoritiesConverter();

        converter.setAuthoritiesClaimName("roles");
        converter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter jwtConverter =
                new JwtAuthenticationConverter();

        jwtConverter.setJwtGrantedAuthoritiesConverter(converter);

        return jwtConverter;
    }
}
