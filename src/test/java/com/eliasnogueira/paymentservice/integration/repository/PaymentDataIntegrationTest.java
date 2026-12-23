package com.eliasnogueira.paymentservice.integration.repository;

import com.eliasnogueira.paymentservice.model.Payment;
import com.eliasnogueira.paymentservice.model.enums.PaymentSource;
import com.eliasnogueira.paymentservice.model.enums.PaymentStatus;
import com.eliasnogueira.paymentservice.repository.PaymentRepository;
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
        var today = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        var now = LocalDateTime.now();
        var yesterday = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).minusDays(1);

        var uuid = UUID.randomUUID();
        var firstPayment = Payment.builder().payerId(uuid).paymentSource(PaymentSource.PIX).amount(new BigDecimal("516.96")).status(PaymentStatus.PENDING).build();
        var secondPayment = Payment.builder().payerId(uuid).paymentSource(PaymentSource.PIX).amount(new BigDecimal("351.99")).status(PaymentStatus.PENDING).build();

        var saved1 = paymentRepository.save(firstPayment);
        var saved2 = paymentRepository.save(secondPayment);

        testEntityManager.flush();



       testEntityManager.getEntityManager()
                .createQuery("UPDATE Payment p SET p.createdAt = :createdAt WHERE p.id = :id")
                .setParameter("createdAt", yesterday.plusHours(1))
                .setParameter("id", saved1.getId())
               .executeUpdate();

        testEntityManager.clear();

        BigDecimal total1 = paymentRepository.sumPaymentsByPayerIdAndDate(uuid, now, today);
        BigDecimal total2 = paymentRepository.sumPaymentsByPayerIdAndDate(uuid, yesterday, yesterday.plusHours(2));

        Assertions.assertThat(total1).isEqualByComparingTo(saved2.getAmount());
        Assertions.assertThat(total2).isEqualByComparingTo(saved1.getAmount());
    }
}
