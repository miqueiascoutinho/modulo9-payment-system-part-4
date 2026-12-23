package com.eliasnogueira.paymentservice.unit.validator;

import com.eliasnogueira.paymentservice.exceptions.PaymentLimitException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static com.eliasnogueira.paymentservice.validator.PaymentLimitValidator.isWithinLimit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


class PaymentLimitValidatorTest {

    @Test
    void isWithinLimitDeveRetornarFalseQuandoAmountNulo() {
        assertThat(isWithinLimit(null))
                .isFalse();
    }

    @ParameterizedTest
    @CsvSource({"0","-0.01","-5","-5.00"})
    void isWithinLimitDeveRetornarPaymentLimitExceptionQuandoAmountMenorIgualZero(BigDecimal amount) {
        assertThatThrownBy(() -> isWithinLimit(amount))
                .withFailMessage("Amount must be greater than zero")
                .isInstanceOf(PaymentLimitException.class);
    }

    @DisplayName("Retorna true (com limite) quando o amount for maior que zero e menor igual a 2000")
    @ParameterizedTest
    @CsvSource({"2000","0.01","1999.99"})
    void isWithinLimitRetornaTemLimitQuandoAmountMenorDoisMil(BigDecimal amount) {
        assertThat(isWithinLimit(amount))
                .isTrue();
    }

    @DisplayName("Retorna false (sem limite) quando o amount for maior que 2000")
    @ParameterizedTest
    @CsvSource({"2000.01","10000.6"})
    void isWithinLimitRetornaFalseQuandoAmountMaiorDoisMil(BigDecimal amount) {
        assertThat(isWithinLimit(amount))
                .isFalse();
    }

}