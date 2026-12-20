package com.eliasnogueira.paymentservice.service;

import com.eliasnogueira.paymentservice.dto.PaymentRequest;
import com.eliasnogueira.paymentservice.dto.PaymentResponse;
import com.eliasnogueira.paymentservice.model.enums.PaymentSource;
import com.eliasnogueira.paymentservice.model.enums.PaymentStatus;
import com.eliasnogueira.paymentservice.repository.PaymentRepository;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private PaymentService sut;

    @Test
    void shouldCreatePayment() {
        //Arrange
        PaymentRequest paymentRequest = PaymentRequest.builder()
                .payerId(UUID.randomUUID())
                .paymentSource(PaymentSource.CREDIT_CARD)
                .amount(new BigDecimal("1500"))
                .build();

        when(paymentRepository.sumPaymentsByPayerIdAndDate(any(), any(), any()))
                .thenReturn(new BigDecimal("200"));

        when(paymentRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        //Act
        var result = sut.createPayment(paymentRequest);

        Assertions.assertThat(result)
                .isNotNull()
                .isInstanceOf(PaymentResponse.class)
                        .isEqualTo(PaymentResponse.builder()
                                .payerId(paymentRequest.getPayerId())
                                .paymentSource(paymentRequest.getPaymentSource())
                                .status(PaymentStatus.PENDING)
                                .amount(paymentRequest.getAmount()).build());

        //Assertions
        verify(paymentRepository, times(1)).sumPaymentsByPayerIdAndDate(any(), any(), any());
        verify(paymentRepository, times(1)).save(any());
        System.out.println(result);
    }

}