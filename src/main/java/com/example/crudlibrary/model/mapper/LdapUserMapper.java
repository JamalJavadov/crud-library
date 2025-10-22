package com.example.crudlibrary.model.mapper;

import lombok.Getter;
import org.springframework.ldap.core.DirContextAdapter;
import org.springframework.ldap.core.DirContextOperations;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.ldap.userdetails.UserDetailsContextMapper;

import java.util.Collection;

public class LdapUserMapper implements UserDetailsContextMapper {

    @Override
    public UserDetails mapUserFromContext(DirContextOperations ctx,
                                          String username,
                                          @SuppressWarnings("rawtypes") Collection authorities) {
        String email       = ctx.getStringAttribute("mail");
        String displayName = ctx.getStringAttribute("cn");         // AD: displayName ola bilər
        String givenName   = ctx.getStringAttribute("givenName");  // AD
        String sn          = ctx.getStringAttribute("sn");         // soyad
        String dn          = ctx.getDn() != null ? ctx.getDn().toString() : null;

        return new CustomUserDetails(
                username,
                "N/A",
                authorities.stream().map(a -> (GrantedAuthority)a).toList(),
                email,
                displayName != null ? displayName : username,
                givenName,
                sn,
                dn
        );
    }

    @Override
    public void mapUserToContext(UserDetails user, DirContextOperations ctx) { }

    @Override
    public void mapUserToContext(UserDetails user, DirContextAdapter ctx) {

    }

    @Getter
    public static class CustomUserDetails extends User {
        private final String email;
        private final String displayName;
        private final String givenName;
        private final String surname;
        private final String dn;

        public CustomUserDetails(String username,
                                 String password,
                                 Collection<? extends GrantedAuthority> authorities,
                                 String email,
                                 String displayName,
                                 String givenName,
                                 String surname,
                                 String dn) {
            super(username, password, authorities);
            this.email = email;
            this.displayName = displayName;
            this.givenName = givenName;
            this.surname = surname;
            this.dn = dn;
        }
    }
}
