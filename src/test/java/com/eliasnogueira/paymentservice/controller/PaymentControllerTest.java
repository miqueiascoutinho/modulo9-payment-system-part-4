package com.eliasnogueira.paymentservice.controller;

import com.eliasnogueira.paymentservice.model.Payment;
import com.eliasnogueira.paymentservice.model.enums.PaymentSource;
import com.eliasnogueira.paymentservice.model.enums.PaymentStatus;
import com.eliasnogueira.paymentservice.repository.PaymentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.MediaType;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    void createPaymentOk() throws Exception {
        var uuid = UUID.randomUUID();
        var request = String.format(Locale.US, """
            {
                "payerId": "%s",
                "paymentSource": "%s",
                "amount": %.2f
            }
            """, uuid, PaymentSource.CREDIT_CARD, new BigDecimal("100.00"));

        mockMvc.perform(
                post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON.toString())
                        .content(request)
            ).andExpect(status().isCreated())
        .andExpect(jsonPath("$.paymentSource", is(PaymentSource.CREDIT_CARD.toString())))
        .andExpect(jsonPath("$.status", is(PaymentStatus.PENDING.toString())))
        .andExpect(jsonPath("$.amount", is(new BigDecimal("100.00").doubleValue())))
        .andExpect(jsonPath("$.payerId", is(uuid.toString())))
        .andExpect(jsonPath("$.id", notNullValue()));
    }


    @DisplayName("Pesquisa por ID deve retornar a consulta com sucesso")
    @Test
    void consultaPorID() throws Exception {
        //Arrange
        var payment = Payment.builder()
                .paymentSource(PaymentSource.CREDIT_CARD)
                .status(PaymentStatus.PENDING)
                .amount(new BigDecimal("652.63"))
                .payerId(UUID.randomUUID())
                .build();

        //Act
        var saved = paymentRepository.save(payment);

        //Assertion
        mockMvc.perform(get("/api/payments/{paymentId}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(saved.getId().intValue())))
                .andExpect(jsonPath("$.payerId",  is(saved.getPayerId().toString())))
                .andExpect(jsonPath("$.paymentSource", is(saved.getPaymentSource().toString())))
                .andExpect(jsonPath("$.amount", is(saved.getAmount().doubleValue())))
                .andExpect(jsonPath("$.status", is(saved.getStatus().toString())));
    }

    @DisplayName("Consulta por ID quando não existente deve retornar 404")
    @Test
    void consultaPorIDNotFound() throws Exception {
        mockMvc.perform(get("/api/payments/{paymentId}", 5558))
                .andExpect(status().isNotFound());
    }

    @Test
    void getPaymentsByPayerOk() throws Exception {
        var uuid = UUID.randomUUID();

        var payment = Payment.builder()
                .paymentSource(PaymentSource.CREDIT_CARD)
                .status(PaymentStatus.PENDING)
                .amount(new BigDecimal("100"))
                .payerId(uuid)
                .build();

        var payment2 = new Payment();
        BeanUtils.copyProperties(payment, payment2);
        payment2.setAmount(new BigDecimal("200"));

        var saved = paymentRepository.save(payment);
        var saved2 = paymentRepository.save(payment2);

        mockMvc.perform(get("/api/payments/payer/{payerId}", saved.getPayerId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder(saved.getId().intValue(), saved2.getId().intValue())))
                .andExpect(jsonPath("$[*].payerId",  everyItem(is(saved.getPayerId().toString()))))
                .andExpect(jsonPath("$[*].paymentSource", everyItem(is(saved.getPaymentSource().toString()))))
                .andExpect(jsonPath("$[*].amount", containsInAnyOrder(saved.getAmount().doubleValue(), saved2.getAmount().doubleValue())))
                .andExpect(jsonPath("$[*].status", everyItem(is(saved.getStatus().toString()))));
    }

}