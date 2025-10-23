package com.example.crudlibrary.config;

import com.example.crudlibrary.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.ldap.core.LdapTemplate;
import org.springframework.ldap.core.support.LdapContextSource;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.ldap.authentication.BindAuthenticator;
import org.springframework.security.ldap.authentication.LdapAuthenticationProvider;
import org.springframework.security.ldap.search.FilterBasedLdapUserSearch;
import org.springframework.security.ldap.userdetails.DefaultLdapAuthoritiesPopulator;

import java.util.Arrays;

/**
 * Spring Security Authentication Configuration
 *
 * Provides dual authentication support:
 * 1. Database-based authentication using JPA/Hibernate
 * 2. LDAP-based authentication for enterprise directory integration
 *
 * @author Your Name
 * @version 1.0
 * @since 2025-10-22
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class ApplicationConfig {

    private final UserRepository userRepository;
    private final Environment environment;

    // LDAP Configuration Keys
    private static final String LDAP_URL_KEY = "spring.ldap.urls";
    private static final String LDAP_BASE_KEY = "spring.ldap.base";
    private static final String LDAP_USERNAME_KEY = "spring.ldap.username";
    private static final String LDAP_PASSWORD_KEY = "spring.ldap.password";
    private static final String LDAP_USER_SEARCH_BASE_KEY = "spring.ldap.user-search-base";
    private static final String LDAP_USER_SEARCH_FILTER_KEY = "spring.ldap.user-search-filter";
    private static final String LDAP_GROUP_SEARCH_BASE_KEY = "spring.ldap.group-search-base";
    private static final String LDAP_GROUP_SEARCH_FILTER_KEY = "spring.ldap.group-search-filter";

    // Default LDAP Values
    private static final String DEFAULT_USER_SEARCH_BASE = "ou=users";
    private static final String DEFAULT_USER_SEARCH_FILTER = "(uid={0})";
    private static final String DEFAULT_GROUP_SEARCH_BASE = "ou=groups";
    private static final String DEFAULT_GROUP_SEARCH_FILTER = "(member={0})";

    /**
     * Configures UserDetailsService for database authentication.
     * Loads user details from the database using email as the username.
     *
     * @return UserDetailsService instance
     */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            log.debug("Loading user by email: {}", username);
            return userRepository.findByEmail(username)
                    .orElseThrow(() -> {
                        log.warn("User not found with email: {}", username);
                        return new UsernameNotFoundException("User not found: " + username);
                    });
        };
    }

    /**
     * Configures DAO authentication provider for database-based authentication.
     *
     * @return DaoAuthenticationProvider instance
     */
    @Bean
    public DaoAuthenticationProvider daoAuthenticationProvider() {
        log.info("Configuring DAO authentication provider");
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService());
        provider.setPasswordEncoder(passwordEncoder());
        provider.setHideUserNotFoundExceptions(false);
        return provider;
    }

    /**
     * Configures LDAP context source for LDAP authentication.
     *
     * @return LdapContextSource instance
     * @throws IllegalStateException if required LDAP properties are missing
     */
    @Bean
    public LdapContextSource ldapContextSource() {
        log.info("Configuring LDAP context source");

        LdapContextSource contextSource = new LdapContextSource();

        try {
            String ldapUrl = environment.getRequiredProperty(LDAP_URL_KEY);
            String ldapBase = environment.getRequiredProperty(LDAP_BASE_KEY);
            String ldapUsername = environment.getRequiredProperty(LDAP_USERNAME_KEY);
            String ldapPassword = environment.getRequiredProperty(LDAP_PASSWORD_KEY);

            contextSource.setUrl(ldapUrl);
            contextSource.setBase(ldapBase);
            contextSource.setUserDn(ldapUsername);
            contextSource.setPassword(ldapPassword);
            contextSource.afterPropertiesSet();

            log.info("LDAP context source configured successfully. URL: {}, Base: {}", ldapUrl, ldapBase);

        } catch (Exception e) {
            log.error("Failed to configure LDAP context source", e);
            throw new IllegalStateException("LDAP configuration error", e);
        }

        return contextSource;
    }

    /**
     * Configures LdapTemplate for LDAP operations.
     *
     * @param ldapContextSource the LDAP context source
     * @return LdapTemplate instance
     */
    @Bean
    public LdapTemplate ldapTemplate(LdapContextSource ldapContextSource) {
        log.info("Configuring LDAP template");
        return new LdapTemplate(ldapContextSource);
    }

    /**
     * Configures LDAP authentication provider.
     *
     * @param ldapContextSource the LDAP context source
     * @return LdapAuthenticationProvider instance
     */
    @Bean
    public LdapAuthenticationProvider ldapAuthenticationProvider(LdapContextSource ldapContextSource) {
        log.info("Configuring LDAP authentication provider");

        // Configure user search
        String userSearchBase = environment.getProperty(LDAP_USER_SEARCH_BASE_KEY, DEFAULT_USER_SEARCH_BASE);
        String userSearchFilter = environment.getProperty(LDAP_USER_SEARCH_FILTER_KEY, DEFAULT_USER_SEARCH_FILTER);

        FilterBasedLdapUserSearch userSearch = new FilterBasedLdapUserSearch(
                userSearchBase,
                userSearchFilter,
                ldapContextSource
        );

        log.debug("LDAP user search configured - Base: {}, Filter: {}", userSearchBase, userSearchFilter);

        // Configure bind authenticator
        BindAuthenticator bindAuthenticator = new BindAuthenticator(ldapContextSource);
        bindAuthenticator.setUserSearch(userSearch);

        // Configure authorities populator for roles
        String groupSearchBase = environment.getProperty(LDAP_GROUP_SEARCH_BASE_KEY, DEFAULT_GROUP_SEARCH_BASE);
        String groupSearchFilter = environment.getProperty(LDAP_GROUP_SEARCH_FILTER_KEY, DEFAULT_GROUP_SEARCH_FILTER);

        DefaultLdapAuthoritiesPopulator authoritiesPopulator = new DefaultLdapAuthoritiesPopulator(
                ldapContextSource,
                groupSearchBase
        );
        authoritiesPopulator.setGroupSearchFilter(groupSearchFilter);
        authoritiesPopulator.setGroupRoleAttribute("cn");
        authoritiesPopulator.setRolePrefix("ROLE_");

        log.debug("LDAP group search configured - Base: {}, Filter: {}", groupSearchBase, groupSearchFilter);

        LdapAuthenticationProvider provider = new LdapAuthenticationProvider(bindAuthenticator, authoritiesPopulator);

        log.info("LDAP authentication provider configured successfully");

        return provider;
    }

    /**
     * Configures the main authentication manager with multiple providers.
     * Authentication is attempted in order: LDAP first, then database.
     *
     * @param daoAuthenticationProvider the database authentication provider
     * @param ldapAuthenticationProvider the LDAP authentication provider
     * @return AuthenticationManager instance
     */
    @Bean
    public AuthenticationManager authenticationManager(
            DaoAuthenticationProvider daoAuthenticationProvider,
            LdapAuthenticationProvider ldapAuthenticationProvider) {

        log.info("Configuring authentication manager with LDAP and DAO providers");

        return new ProviderManager(
                Arrays.asList(ldapAuthenticationProvider, daoAuthenticationProvider)
        );
    }

    /**
     * Configures BCrypt password encoder for database authentication.
     * Uses strength 10 by default.
     *
     * @return PasswordEncoder instance
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        log.debug("Configuring BCrypt password encoder");
        return new BCryptPasswordEncoder();
    }
}