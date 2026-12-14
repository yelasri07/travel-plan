package com.travel_plan.booking_service.interceptors;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
public class AuthTokenInterceptor implements RequestInterceptor {

    private static final String AUTH_HEADER = "Authorization";
    private static final String USER_ID_HEADER = "X-USER-ID";
    private static final String AUTHORITIES_HEADER = "X-USER-AUTHORITIES";
    private static final String REQUEST_ID_HEADER = "X-Request-ID";
    private static final String INTERNAL_SECRET_HEADER = "X-Internal-Secret";

    @Value("${INTERNAL_AUTH_SECRET:693ef55ae042e766901239d34551023c0f1b7ad63fb0c40fc58c3fba80960454}")
    private String internalSecret;

    @Override
    public void apply(RequestTemplate template) {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        if (attributes == null) {
            return;
        }

        HttpServletRequest request = attributes.getRequest();

        copyHeader(request, template, AUTH_HEADER);
        copyHeader(request, template, USER_ID_HEADER);
        copyHeader(request, template, AUTHORITIES_HEADER);
        copyHeader(request, template, REQUEST_ID_HEADER);

        template.header(INTERNAL_SECRET_HEADER, internalSecret);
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
