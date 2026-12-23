package com.eliasnogueira.paymentservice.integration.repository;

import com.eliasnogueira.paymentservice.model.Payment;
import com.eliasnogueira.paymentservice.model.enums.PaymentSource;
import com.eliasnogueira.paymentservice.model.enums.PaymentStatus;
import com.eliasnogueira.paymentservice.repository.PaymentRepository;
import jakarta.persistence.Query;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@DataJpaTest
class PaymentDataIntegrationTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private TestEntityManager testEntityManager;

    @Test
    void shouldSumPaymentsByPayerId() {
        var uuid = UUID.randomUUID();
        var firstPayment = Payment.builder().payerId(uuid).paymentSource(PaymentSource.PIX).amount(new BigDecimal(51)).status(PaymentStatus.PENDING).build();
        var secondPayment = Payment.builder().payerId(uuid).paymentSource(PaymentSource.PIX).amount(new BigDecimal("351.99")).status(PaymentStatus.PENDING).build();

        paymentRepository.saveAll(List.of(firstPayment, secondPayment));

        BigDecimal total = paymentRepository.sumPaymentsByPayerIdAndDate(uuid, LocalDateTime.now().minusDays(1), LocalDateTime.now());

        Assertions.assertThat(total)
                .usingComparator(BigDecimal::compareTo)
                .isEqualTo(new BigDecimal("402.99"));
    }



    @Test
    void shouldNotSumPaymentsFromDifferentDays() {
        var uuid = UUID.randomUUID();
        var firstPayment = Payment.builder().payerId(uuid).paymentSource(PaymentSource.PIX).amount(new BigDecimal("516.96")).status(PaymentStatus.PENDING).build();
        var secondPayment = Payment.builder().payerId(uuid).paymentSource(PaymentSource.PIX).amount(new BigDecimal("351.99")).status(PaymentStatus.PENDING).build();

        var saved1 = paymentRepository.save(firstPayment);
        var saved2 = paymentRepository.save(secondPayment);

        testEntityManager.flush();

       testEntityManager.getEntityManager()
                .createQuery("UPDATE Payment p SET p.createdAt = :createdAt WHERE p.id = :id")
                .setParameter("createdAt", LocalDateTime.now().minusDays(2))
                .setParameter("id", saved1.getId())
               .executeUpdate();

        testEntityManager.clear();

        BigDecimal total = paymentRepository.sumPaymentsByPayerIdAndDate(uuid, LocalDateTime.now().minusDays(1).plusHours(5), LocalDateTime.now());

        Assertions.assertThat(total)
                .usingComparator(BigDecimal::compareTo)
                .isEqualTo(saved2.getAmount());
    }
}
