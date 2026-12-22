package com.travelplan.paymentservice.controllers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.travelplan.paymentservice.services.PaymentService;

// loads only the controller and the security classes, the service is a mock
@WebMvcTest(controllers = PaymentController.class, includeFilters = @ComponentScan.Filter(
        type = FilterType.REGEX,
        pattern = "com.travelplan.paymentservice.config.(SecurityConfig|Custom.*)"))
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    // needed because the main class uses @EnableJpaAuditing and there is no database here
    @MockitoBean
    private JpaMetamodelMappingContext jpaMetamodelMappingContext;

    @Test
    @DisplayName("a manager can read their own earnings")
    void getUserEarnings_whenOwner_shouldReturn200() throws Exception {
        mockMvc.perform(get("/payments/users/manager-1/earnings")
                .header("X-USER-ID", "manager-1")
                .header("X-USER-AUTHORITIES", "[\"ROLE_TRAVEL_MANAGER\"]"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("an admin can read the earnings of a manager")
    void getUserEarnings_whenAdmin_shouldReturn200() throws Exception {
        mockMvc.perform(get("/payments/users/manager-1/earnings")
                .header("X-USER-ID", "admin-1")
                .header("X-USER-AUTHORITIES", "[\"ROLE_ADMIN\"]"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("another user cannot read the earnings of a manager")
    void getUserEarnings_whenOtherUser_shouldReturn403() throws Exception {
        mockMvc.perform(get("/payments/users/manager-1/earnings")
                .header("X-USER-ID", "traveler-1")
                .header("X-USER-AUTHORITIES", "[\"ROLE_TRAVELER\"]"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("a manager can read their own income")
    void getManagerIncome_whenOwner_shouldReturn200() throws Exception {
        mockMvc.perform(get("/payments/users/manager-1/income")
                .header("X-USER-ID", "manager-1")
                .header("X-USER-AUTHORITIES", "[\"ROLE_TRAVEL_MANAGER\"]"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("another user cannot read the income of a manager")
    void getManagerIncome_whenOtherUser_shouldReturn403() throws Exception {
        mockMvc.perform(get("/payments/users/manager-1/income")
                .header("X-USER-ID", "traveler-1")
                .header("X-USER-AUTHORITIES", "[\"ROLE_TRAVELER\"]"))
                .andExpect(status().isForbidden());
    }
}
