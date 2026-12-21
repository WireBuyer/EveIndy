package com.wirebuyer.eveindy_backend.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, EveUserService eveUserService) {
        http
                // everything not listed here needs login, so a new endpoint is protected by default.
                // login and logout don't need listing: their filters handle them before this check runs
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/blueprints",
                                // returns 401 itself when signed out
                                "/api/me",
                                // docker health check
                                "/actuator/health",
                                // spring forwards errors here, so a 400 on a public endpoint would become a 401
                                "/error"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .csrf(CsrfConfigurer::spa)
                .oauth2Login(oauth -> oauth
                        .authorizationEndpoint(endpoint -> endpoint
                                .baseUri("/api/login/oauth2/authorization")
                        )
                        .redirectionEndpoint(endpoint -> endpoint
                                .baseUri("/api/login/oauth2/code/*")
                        )
                        .userInfoEndpoint(userInfo -> userInfo
                                .userService(eveUserService)
                        )
                        .defaultSuccessUrl("/", true))
                .logout(logout -> logout
                        .logoutUrl("/api/logout")
                        .logoutSuccessHandler(
                                new HttpStatusReturningLogoutSuccessHandler()
                        ));
        return http.build();

    }


    // since we use a reverse proxy (Caddy) we have to add this to make oauth login work. without this it makes the
    // redirect-uri start with http, not https which providers expect
    // use server:
    //  forward-headers-strategy: framework
    // instead of the bean below. leaving for reference
//    @Bean
//    FilterRegistrationBean<ForwardedHeaderFilter> forwardedHeaderFilter() {
//
//        final FilterRegistrationBean<ForwardedHeaderFilter> filterRegistrationBean = new FilterRegistrationBean<ForwardedHeaderFilter>();
//
//        filterRegistrationBean.setFilter(new ForwardedHeaderFilter());
//        filterRegistrationBean.setOrder(Ordered.HIGHEST_PRECEDENCE);
//
//        return filterRegistrationBean;
//    }
}
