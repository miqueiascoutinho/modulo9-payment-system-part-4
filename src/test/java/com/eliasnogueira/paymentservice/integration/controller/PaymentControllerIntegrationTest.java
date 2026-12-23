package com.eliasnogueira.paymentservice.integration.controller;

import com.eliasnogueira.paymentservice.dto.PaymentResponse;
import com.eliasnogueira.paymentservice.model.Payment;
import com.eliasnogueira.paymentservice.model.enums.PaymentSource;
import com.eliasnogueira.paymentservice.model.enums.PaymentStatus;
import com.eliasnogueira.paymentservice.repository.PaymentRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.MediaType;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class PaymentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PaymentRepository paymentRepository;

    private static final ObjectMapper MAPPER = new ObjectMapper();


    @DisplayName("Cria pagamento com sucesso quando o valor do pagamento está dentro do limite diário")
    @Test
    void createPaymentOk() throws Exception {
        var payment = getPayment("1900");
        paymentRepository.save(payment);
        var uuid = payment.getPayerId();

        var request = String.format(Locale.US, """
                {
                    "payerId": "%s",
                    "paymentSource": "%s",
                    "amount": %.2f
                }
                """, uuid, PaymentSource.CREDIT_CARD, new BigDecimal("100.00"));


        var apiResponseStr = mockMvc.perform(
                        post("/api/payments")
                                .contentType(MediaType.APPLICATION_JSON.toString())
                                .content(request)
                ).andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentSource", is(PaymentSource.CREDIT_CARD.toString())))
                .andExpect(jsonPath("$.status", is(PaymentStatus.PENDING.toString())))
                .andExpect(jsonPath("$.amount", is(new BigDecimal("100.00").doubleValue())))
                .andExpect(jsonPath("$.payerId", is(uuid.toString())))
                .andExpect(jsonPath("$.id", notNullValue()))
                //Incluído posteriormente para realizar os assertions de forma diferente
                .andReturn().getResponse().getContentAsString();


        var paymentResponse = MAPPER.readValue(apiResponseStr, PaymentResponse.class);

        assertThat(paymentResponse).isNotNull()
                .satisfies(r -> assertThat(r.getId()).isNotNull().isPositive())
                .satisfies(r -> assertThat(r.getAmount()).isEqualByComparingTo("100.00"))
                .returns(PaymentSource.CREDIT_CARD, PaymentResponse::getPaymentSource)
                .returns(PaymentStatus.PENDING, PaymentResponse::getStatus)
                .returns(uuid, PaymentResponse::getPayerId);
    }

    @DisplayName("Criação de pagamento com limite diário excedido deve apresentar erro")
    @Test
    void createPaymentNOkPorLimiteExcedido() throws Exception {

        var payment = getPayment("1900");
        paymentRepository.save(payment);
        var uuid = payment.getPayerId();

        var request = String.format(Locale.US, """
                {
                    "payerId": "%s",
                    "paymentSource": "%s",
                    "amount": %.2f
                }
                """, uuid, PaymentSource.CREDIT_CARD, new BigDecimal("100.01"));

        mockMvc.perform(
                        post("/api/payments")
                                .contentType(MediaType.APPLICATION_JSON.toString())
                                .content(request)
                ).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Daily payment limit exceeded for source: CREDIT_CARD")));
    }


    @DisplayName("Pesquisa por ID deve retornar a consulta com sucesso")
    @Test
    void consultaPorID() throws Exception {
        //Arrange
        var payment = getPayment("652.63");

        //Act
        var saved = paymentRepository.save(payment);

        //Assertion
        mockMvc.perform(get("/api/payments/{paymentId}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(saved.getId().intValue())))
                .andExpect(jsonPath("$.payerId", is(saved.getPayerId().toString())))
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

    @DisplayName("Retorna com sucesso a lista de pagamentos realizada para o pagador")
    @Test
    void getPaymentsByPayerOk() throws Exception {
        var payment = getPayment("100");
        var payment2 = new Payment();
        BeanUtils.copyProperties(payment, payment2);
        payment2.setAmount(new BigDecimal("200"));

        var saved = paymentRepository.save(payment);
        var saved2 = paymentRepository.save(payment2);

        //outro pagamento
        var other = getPayment("300");
        other.setPayerId(UUID.randomUUID());
        paymentRepository.save(other);

        //act
        var responseApiStr = mockMvc.perform(get("/api/payments/payer/{payerId}", saved.getPayerId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder(saved.getId().intValue(), saved2.getId().intValue())))
                .andExpect(jsonPath("$[*].payerId", everyItem(is(saved.getPayerId().toString()))))
                .andExpect(jsonPath("$[*].paymentSource", everyItem(is(saved.getPaymentSource().toString()))))
                .andExpect(jsonPath("$[*].amount", containsInAnyOrder(saved.getAmount().doubleValue(), saved2.getAmount().doubleValue())))
                .andExpect(jsonPath("$[*].status", everyItem(is(saved.getStatus().toString()))))
                .andReturn().getResponse().getContentAsString();

        List<PaymentResponse> responseObj = MAPPER.readValue(responseApiStr,
                new TypeReference<>() {
                });

        // quais pagamentos vieram
        assertThat(responseObj)
                .hasSize(2)
                .extracting(PaymentResponse::getId)
                .containsExactlyInAnyOrder(saved.getId(), saved2.getId());

        // campos comuns a todos
        assertThat(responseObj).allSatisfy(r -> assertThat(r)
                .returns(saved.getPayerId(), PaymentResponse::getPayerId)
                .returns(saved.getPaymentSource(), PaymentResponse::getPaymentSource)
                .returns(PaymentStatus.PENDING, PaymentResponse::getStatus));

        // o que muda entre eles, ignorando a escala do BigDecimal
        assertThat(responseObj)
                .extracting(PaymentResponse::getAmount)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactlyInAnyOrder(saved.getAmount(), saved2.getAmount());
    }

    @DisplayName("Atualiza com sucesso o status do pagamento de PENDING para PAID")
    @Test
    void updatePaymentForStatusPaid() throws Exception {
        var payment = getPayment("58.69");
        var saved = paymentRepository.save(payment);

        mockMvc.perform(
                        put("/api/payments/{paymentId}", saved.getId())
                                .contentType(MediaType.APPLICATION_JSON.toString())
                                .content("""
                                        {"status": "PAID"}
                                        """)
                ).andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(saved.getId().intValue())))
                .andExpect(jsonPath("$.paymentSource", is(saved.getPaymentSource().toString())))
                .andExpect(jsonPath("$.amount", is(saved.getAmount().doubleValue())))
                .andExpect(jsonPath("payerId", is(saved.getPayerId().toString())))
                .andExpect(jsonPath("$.status", is(PaymentStatus.PAID.toString())));
    }

    private static Payment getPayment(String value) {
        return Payment.builder()
                .paymentSource(PaymentSource.CREDIT_CARD)
                .status(PaymentStatus.PENDING)
                .amount(new BigDecimal(value))
                .payerId(UUID.randomUUID())
                .build();
    }
}