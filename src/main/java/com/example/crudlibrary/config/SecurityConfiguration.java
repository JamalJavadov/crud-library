package com.example.crudlibrary.config;

import com.example.crudlibrary.repository.UserRepository;
import com.example.crudlibrary.service.securityservice.JwtService;
import com.example.crudlibrary.service.securityservice.UserRefreshTokenService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ldap.core.support.LdapContextSource;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.ldap.authentication.BindAuthenticator;
import org.springframework.security.ldap.authentication.LdapAuthenticationProvider;
import org.springframework.security.ldap.search.FilterBasedLdapUserSearch;
import org.springframework.security.ldap.userdetails.DefaultLdapAuthoritiesPopulator;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Slf4j
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
@EnableMethodSecurity
public class SecurityConfiguration {
    private final JwtAuthenticationFilter jwtAuthFilter;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final AuthenticationProvider authenticationProvider;
    private final UserRefreshTokenService refreshTokenService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,LdapAuthenticationProvider ldapAuthenticationProvider) throws Exception {
        http.cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/v1/auth/**",
                                "/api/v1/authchef/**",
                                "/api/v1/authbusiness/**").permitAll()
                        .anyRequest().authenticated())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(ldapAuthenticationProvider)
                .authenticationProvider(authenticationProvider)
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.getWriter().write("Unauthorized");
                        }));
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://127.0.0.1:5500", "http://localhost:5500","https://meal-finder-front.vercel.app"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }


    // --- LDAP Context ---
    @Bean
    public LdapContextSource ldapContextSource() {
        LdapContextSource ctx = new LdapContextSource();
        ctx.setUrl("ldaps://ldap.example.org:636");     // yml-dən də oxuya bilərsən
        ctx.setBase("dc=example,dc=org");
        ctx.setUserDn("cn=admin,dc=example,dc=org");    // lazımdırsa
        ctx.setPassword("adminPass");
        ctx.afterPropertiesSet();
        return ctx;
    }

    // --- İstifadəçi axtarışı ---
    @Bean
    public FilterBasedLdapUserSearch ldapUserSearch(LdapContextSource ctx) {
        FilterBasedLdapUserSearch search = new FilterBasedLdapUserSearch(
                "ou=users",               // userSearchBase
                "(uid={0})",              // AD: (sAMAccountName={0})
                ctx
        );
        search.setSearchSubtree(true);
        return search;
    }

    // --- Qruplardan rolları götürmək ---
    @Bean
    public DefaultLdapAuthoritiesPopulator ldapAuthorities(LdapContextSource ctx) {
        DefaultLdapAuthoritiesPopulator pop = new DefaultLdapAuthoritiesPopulator(ctx, "ou=groups");
        pop.setGroupSearchFilter("(member={0})");  // AD/OpenLDAP üçün tipik
        pop.setConvertToUpperCase(true);           // ROLE_… formatında gəlməsini asanlaşdırır
        // pop.setRolePrefix("ROLE_");             // lazım olsa dəyiş
        return pop;
    }

    // --- LDAP AuthenticationProvider ---
    @Bean
    public LdapAuthenticationProvider ldapAuthenticationProvider(
            LdapContextSource ctx,
            FilterBasedLdapUserSearch userSearch,
            DefaultLdapAuthoritiesPopulator authoritiesPopulator
    ) {
        BindAuthenticator authenticator = new BindAuthenticator(ctx);
        authenticator.setUserSearch(userSearch);

        LdapAuthenticationProvider provider =
                new LdapAuthenticationProvider(authenticator, authoritiesPopulator);
        provider.set
        // LDAP-dan əlavə atributları öz UserDetails-inə ötürmək istəyirsənsə mapper ver:
        // provider.setUserDetailsContextMapper(new LdapUserMapper());
        return provider;
    }

}
