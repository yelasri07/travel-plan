package com.travelplan.userservice.filters;

import java.io.IOException;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class AuthFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        System.out.println("111111111111111111111111111");

        try {
            final String userId = request.getHeader("X-USER-ID");

        System.out.println("222222222222222222222222222222");


            final ObjectMapper mapper = new ObjectMapper();
        System.out.println("3333333333333333333333333333333333333");


            final Set<String> authorities = mapper.readValue(request.getHeader("X-USER-AUTHORITIES"), Set.class);
        System.out.println("444444444444444444444444444444444444444444");


            if (userId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                var authToken = new UsernamePasswordAuthenticationToken(
                        userId, null, getAuthorities(authorities));

                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        } catch (Exception e) {
            System.out.println(e);
            log.error(e.getMessage());
        }

        filterChain.doFilter(request, response);
    }

    private Collection<? extends GrantedAuthority> getAuthorities(Set<String> authorities) {
        Set<GrantedAuthority> grantedAuthorities = new HashSet<>();
        for (String a : authorities) {
            grantedAuthorities.add(new SimpleGrantedAuthority(a));
        }

        return grantedAuthorities;
    }

}