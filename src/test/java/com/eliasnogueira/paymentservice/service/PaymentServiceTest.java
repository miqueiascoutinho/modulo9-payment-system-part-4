package com.eliasnogueira.paymentservice.service;

import com.eliasnogueira.paymentservice.dto.PaymentRequest;
import com.eliasnogueira.paymentservice.dto.PaymentResponse;
import com.eliasnogueira.paymentservice.dto.PaymentUpdateRequest;
import com.eliasnogueira.paymentservice.exceptions.PaymentLimitException;
import com.eliasnogueira.paymentservice.exceptions.PaymentNotFoundException;
import com.eliasnogueira.paymentservice.model.Payment;
import com.eliasnogueira.paymentservice.model.enums.PaymentSource;
import com.eliasnogueira.paymentservice.model.enums.PaymentStatus;
import com.eliasnogueira.paymentservice.repository.PaymentRepository;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private PaymentService sut;

    @DisplayName("Deve criar o pagamento quando o valor do limite diário + valor do pagamento for inferior a 2000.00")
    @ParameterizedTest
    @CsvSource({"1500,500", "2000,0", "500,1200", "2000,"})
    void createPaymenAbaixoLimiteDiario(BigDecimal amount, BigDecimal limit) {
        //Arrange
        PaymentRequest paymentRequest = getPaymentRequest(amount);

        when(paymentRepository.sumPaymentsByPayerIdAndDate(any(), any(), any()))
                .thenReturn(limit);

        when(paymentRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        //Act
        var result = sut.createPayment(paymentRequest);

        //Assertions
        assertThat(result)
                .isNotNull()
                .isInstanceOf(PaymentResponse.class)
                .isEqualTo(preparaPaymentResponse(paymentRequest));

        verify(paymentRepository, times(1)).sumPaymentsByPayerIdAndDate(any(), any(), any());
        verify(paymentRepository, times(1)).save(any());
    }


    @DisplayName("Deve retornar PaymentLimitException quando a soma do amont e limite disponivel for superior a 2000.00")
    @ParameterizedTest
    @CsvSource({"1500.01,500", "2000.01,0", "500,1500.01", "1000,2000.01", "2000.01,"})
    void createPaymenAcimaLimiteDiario(BigDecimal amount, BigDecimal limit) {
        //Arrange
        PaymentRequest paymentRequest = getPaymentRequest(amount);

        when(paymentRepository.sumPaymentsByPayerIdAndDate(any(), any(), any()))
                .thenReturn(limit);


        //Act
        assertThatThrownBy(() -> sut.createPayment(paymentRequest))
                .withFailMessage("Daily payment limit exceeded for source: CREDIT_CARD")
                .isInstanceOf(PaymentLimitException.class);


        verify(paymentRepository, times(1)).sumPaymentsByPayerIdAndDate(any(), any(), any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve retornar PaymentNotFoundException quando o pagamento não existir no banco de dados")
    void updatePaymentPagamentoNaoEncontrado() {
        var paymentMock = mock(PaymentUpdateRequest.class);

        Assertions.assertThatThrownBy(() -> sut.updatePayment(1L, paymentMock))
                .withFailMessage("Payment not found with ID: 1")
                .isInstanceOf(PaymentNotFoundException.class);

        verify(paymentRepository, never()).save(any());

    }

    @Test
    @DisplayName("Deve atualizar o pedido com sucesso no banco de dados")
    void updatePaymentPagamentoEncontrado() {
        PaymentUpdateRequest paymentUpdateRequest = getPaymentUpdateRequest();
        Payment payment = getPayment();

        when(paymentRepository.findById(anyLong())).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any())).thenAnswer(i -> i.getArgument(0));


        PaymentResponse result = sut.updatePayment(1L, paymentUpdateRequest);

        //Forma 1
        assertThat(result)
                .returns(payment.getId(), PaymentResponse::getId)
                .returns(payment.getAmount(), PaymentResponse::getAmount)
                .returns(paymentUpdateRequest.getStatus(), PaymentResponse::getStatus)
                .returns(payment.getPaymentSource(), PaymentResponse::getPaymentSource);

        //Forma 2
        Assertions.assertThat(result)
                .usingRecursiveComparison()
                .ignoringExpectedNullFields()
                .isEqualTo(payment);

        verify(paymentRepository, times(1)).save(any());
    }

    private static Payment getPayment() {
        return new Payment(1L, UUID.randomUUID(), PaymentSource.CREDIT_CARD, BigDecimal.valueOf(150), PaymentStatus.PENDING, LocalDateTime.now());
    }

    private static PaymentUpdateRequest getPaymentUpdateRequest() {
        return PaymentUpdateRequest.builder()
                .status(PaymentStatus.PAID)
                .build();
    }


    private static PaymentRequest getPaymentRequest(BigDecimal amount) {
        return PaymentRequest.builder()
                .payerId(UUID.randomUUID())
                .paymentSource(PaymentSource.CREDIT_CARD)
                .amount(amount)
                .build();
    }

    private static PaymentResponse preparaPaymentResponse(PaymentRequest paymentRequest) {
        return PaymentResponse.builder()
                .payerId(paymentRequest.getPayerId())
                .paymentSource(paymentRequest.getPaymentSource())
                .status(PaymentStatus.PENDING)
                .amount(paymentRequest.getAmount()).build();
    }
}