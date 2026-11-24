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
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, EveUserService eveUserService) {
        var paths = PathPatternRequestMatcher.withDefaults();
        var protectedRequests = new OrRequestMatcher(
                paths.matcher("/api/plans/**"),
                paths.matcher("/api/structures/**"),
                paths.matcher("/api/pricing-profiles/**"),
                paths.matcher("/api/calculate")
        );
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(protectedRequests).authenticated()
                        // Adjust these to your actual protected routes
                        .requestMatchers("/api/test" ).authenticated()
                        .anyRequest().permitAll()
                )
                .exceptionHandling(exceptions -> exceptions.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), protectedRequests))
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
