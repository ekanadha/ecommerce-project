    package com.ecommerce.product.config;

    import com.ecommerce.product.security.InternalApiKeyFilter;
    import com.ecommerce.product.security.JwtAuthenticationFilter;
    import org.springframework.context.annotation.Bean;
    import org.springframework.context.annotation.Configuration;
    import org.springframework.http.HttpMethod;
    import org.springframework.security.config.Customizer;
    import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
    import org.springframework.security.config.annotation.web.builders.HttpSecurity;
    import org.springframework.security.config.http.SessionCreationPolicy;
    import org.springframework.security.web.SecurityFilterChain;
    import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
    import org.springframework.web.cors.CorsConfiguration;
    import org.springframework.web.cors.CorsConfigurationSource;
    import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

    import java.util.List;

    @Configuration
    @EnableMethodSecurity
    public class SecurityConfig {
        private final JwtAuthenticationFilter jwtFilter;
        private final InternalApiKeyFilter internalApiKeyFilter;

        public SecurityConfig(JwtAuthenticationFilter jwtFilter, InternalApiKeyFilter internalApiKeyFilter) {
            this.jwtFilter = jwtFilter;
            this.internalApiKeyFilter = internalApiKeyFilter;
        }

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
            http.csrf(csrf -> csrf.disable())
                    .cors(Customizer.withDefaults())
                    .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers(HttpMethod.GET, "/api/products", "/api/products/**").permitAll()
                            .requestMatchers("/api/internal/**").permitAll()
                            .requestMatchers("/actuator/health", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                            .anyRequest().authenticated())
                    .exceptionHandling(exceptions -> exceptions
                            .authenticationEntryPoint((request, response, exception) -> {
                                response.setStatus(401);
                                response.setContentType("application/json");
                                response.getWriter().write("{\"timestamp\":\"\",\"status\":401,\"error\":\"UNAUTHORIZED\",\"message\":\"Authentication is required\"}");
                            })
                            .accessDeniedHandler((request, response, exception) -> {
                                response.setStatus(403);
                                response.setContentType("application/json");
                                response.getWriter().write("{\"timestamp\":\"\",\"status\":403,\"error\":\"FORBIDDEN\",\"message\":\"You do not have permission to perform this action\"}");
                            }))
                    .addFilterBefore(internalApiKeyFilter, UsernamePasswordAuthenticationFilter.class)
                    .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
            return http.build();
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
            CorsConfiguration configuration = new CorsConfiguration();
            configuration.setAllowedOrigins(List.of("http://localhost:5173")); #if you are using domain change it to your domain like https://yourdomain name
            configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
            configuration.setAllowedHeaders(List.of("Content-Type", "Authorization"));
            configuration.setAllowCredentials(true);
            UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
            source.registerCorsConfiguration("/**", configuration);
            return source;
        }
    }
