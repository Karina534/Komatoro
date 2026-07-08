package org.project.komatoroproductivity.security.jwt.service;

import org.project.komatoroproductivity.security.jwt.JwtToken;
import org.project.komatoroproductivity.security.jwt.TokenUser;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.AuthenticationUserDetailsService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;

import java.time.Instant;

public class JwtAuthenticationUserDetailsService
        implements AuthenticationUserDetailsService<PreAuthenticatedAuthenticationToken> {
    @Override
    public UserDetails loadUserDetails(PreAuthenticatedAuthenticationToken authenticationToken)
            throws UsernameNotFoundException {

        if (authenticationToken.getPrincipal() instanceof JwtToken token){
            return new TokenUser(token.subject(), "nopass", true,true,
                    token.expiresAt().isAfter(Instant.now()), true,
                    token.authorities().stream().map(SimpleGrantedAuthority::new).toList(),
                    token);
        }
        return null;
    }
}


