package com.example.crudlibrary.service.securityservice;

import com.example.crudlibrary.model.dto.auth.AuthenticationRequestDto;
import com.example.crudlibrary.model.dto.auth.AuthenticationResponseDto;
import com.example.crudlibrary.model.entity.User;
import com.example.crudlibrary.repository.UserRepository;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.ldap.core.AttributesMapper;
import org.springframework.ldap.core.LdapTemplate;
import org.springframework.ldap.query.LdapQuery;
import org.springframework.stereotype.Service;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import javax.naming.NamingException;
import javax.naming.directory.Attributes;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.springframework.ldap.query.LdapQueryBuilder.query;

@Service
@RequiredArgsConstructor
public class LdapAuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;

    // Qeyd: LdapTemplate bean-i növbəti addımda Ldap config-də verəcəyik
    private final LdapTemplate ldapTemplate;

    public AuthenticationResponseDto login(AuthenticationRequestDto request) {
        // 1) LDAP-a qarşı authenticate
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        // 2) Principal və rollar
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        Set<String> roles = userDetails.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        System.out.println(userDetails.getUsername());
        User user = userRepository.findByUniqName(userDetails.getUsername()).orElseThrow();
        // 3) JWT yarat (sənin servisinə uyğun)
        String token = jwtService.generatedToken(user);

        // 4) Expiration-ı tokenin özündən oxu (dəyişsə belə həmişə dəqiq olacaq)
        Date exp = jwtService.extractClaim(token, Claims::getExpiration);
        Instant expiresAt = exp.toInstant();

        // 5) Email-i LDAP-dan götür (tapılmazsa username-i qaytarırıq)
        String email = fetchEmailFromLdap(userDetails.getUsername())
                .orElse(userDetails.getUsername());

        // 6) Cavab
        return AuthenticationResponseDto.builder()
                .accessToken(token)
                .expiresAt(expiresAt)
                .username(userDetails.getUsername())
                .email(email)
                .roles(roles)
                .build();
    }

    /**
     * LDAP-dan 'mail' atributunu oxuyur.
     * a) Adətən filter: (uid={username}) və ya (sAMAccountName) / (cn) təşkilatınıza görə dəyişə bilər.
     * b) Əgər sizdə email başqa atributdadırsa, sadəcə "mail" yerinə onu yazın.
     */
    private Optional<String> fetchEmailFromLdap(String username) {
        try {
            LdapQuery q = query()
                    .where("uid").is(username); // ehtiyac olarsa sAMAccountName/cn ilə əvəz edin

            List<String> emails = ldapTemplate.search(q, (AttributesMapper<String>) attrs -> {
                Object mailAttr = getAttr(attrs, "mail");
                return mailAttr != null ? mailAttr.toString() : null;
            });

            return emails.stream()
                    .filter(e -> e != null && !e.isBlank())
                    .findFirst();
        } catch (Exception e) {
            // logging əlavə edə bilərsiniz
            return Optional.empty();
        }
    }

    private Object getAttr(Attributes attrs, String name) throws NamingException {
        return (attrs != null && attrs.get(name) != null) ? attrs.get(name).get() : null;
    }
}
