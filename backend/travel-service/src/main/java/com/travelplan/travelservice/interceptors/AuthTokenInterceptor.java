package com.travelplan.travelservice.interceptors;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;


@Component
public class AuthTokenInterceptor implements RequestInterceptor {

    private static final String AUTH_HEADER = "Authorization";
    private static final String USER_ID_HEADER = "X-USER-ID";
    private static final String AUTHORITIES_HEADER = "X-USER-AUTHORITIES";

    @Override
    public void apply(RequestTemplate template) {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        if (attributes == null) {
            return;
        }

        HttpServletRequest request = attributes.getRequest();

        String authToken = request.getHeader(AUTH_HEADER);

        if (authToken != null && !authToken.isBlank()) {
            template.header(AUTH_HEADER, authToken);
        }

        String userId = request.getHeader(USER_ID_HEADER);

        if (userId != null && !userId.isBlank()) {
            template.header(USER_ID_HEADER, userId);
        }

        String authorities = request.getHeader(AUTHORITIES_HEADER);

        if (authorities != null && !authorities.isBlank()) {
            template.header(AUTHORITIES_HEADER, authorities);
        }
    }
}
