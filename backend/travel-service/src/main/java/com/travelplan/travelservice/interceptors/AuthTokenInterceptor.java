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
    private static final String REQUEST_ID_HEADER = "X-Request-ID";

    @Override
    public void apply(RequestTemplate template) {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        if (attributes == null) {
            return;
        }

        HttpServletRequest request = attributes.getRequest();

        copyHeader(request, template, AUTH_HEADER);
        copyHeader(request, template, USER_ID_HEADER);
        copyHeader(request, template, AUTHORITIES_HEADER);
        copyHeader(request, template, REQUEST_ID_HEADER);
    }

    private void copyHeader(
            HttpServletRequest request,
            RequestTemplate template,
            String headerName) {

        String value = request.getHeader(headerName);

        if (value != null && !value.isBlank()) {
            template.header(headerName, value);
        }
    }
}
