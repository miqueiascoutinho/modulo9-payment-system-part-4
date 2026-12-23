package com.eliasnogueira.paymentservice.unit.controller;

import com.eliasnogueira.paymentservice.controller.PaymentController;
import com.eliasnogueira.paymentservice.dto.PaymentResponse;
import com.eliasnogueira.paymentservice.model.enums.PaymentSource;
import com.eliasnogueira.paymentservice.model.enums.PaymentStatus;
import com.eliasnogueira.paymentservice.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.CoreMatchers.is;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PaymentController.class)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @Test
    void getPaymentById() throws Exception {

        var expected = PaymentResponse.builder().id(1L).payerId(UUID.randomUUID()).paymentSource(PaymentSource.PIX).amount(new BigDecimal("100.12")).status(PaymentStatus.FRAUD).build();
        when(paymentService.getPaymentById(anyLong())).thenReturn(expected);

        mockMvc.perform(get("/api/payments/{paymentId}", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(expected.getId().intValue())))
                .andExpect(jsonPath("$.payerId", is(expected.getPayerId().toString())))
                .andExpect(jsonPath("$.paymentSource", is(expected.getPaymentSource().toString())))
                .andExpect(jsonPath("$.amount", is(expected.getAmount().doubleValue())))
                .andExpect(jsonPath("$.status", is(expected.getStatus().toString())));

        verify(paymentService, Mockito.times(1)).getPaymentById(Mockito.any());
    }

}