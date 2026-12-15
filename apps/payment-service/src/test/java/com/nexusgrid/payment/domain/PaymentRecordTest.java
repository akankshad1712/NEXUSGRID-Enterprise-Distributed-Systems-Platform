package com.nexusgrid.payment.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentRecordTest {

    private static final UUID ORDER_ID    = UUID.randomUUID();
    private static final String CUST      = "customer-1";
    private static final String IDEM_KEY  = "test-key";

    @Test
    void normalAmount_isApproved() {
        var r = PaymentRecord.simulate(ORDER_ID, CUST, new BigDecimal("49.99"), IDEM_KEY);
        assertThat(r.isApproved()).isTrue();
        assertThat(r.getStatus()).isEqualTo(PaymentStatus.APPROVED);
    }

    @Test
    void overLimitAmount_isDeclined() {
        var r = PaymentRecord.simulate(ORDER_ID, CUST, new BigDecimal("1000.00"), IDEM_KEY);
        assertThat(r.isApproved()).isFalse();
        assertThat(r.getStatus()).isEqualTo(PaymentStatus.DECLINED);
        assertThat(r.getFailureReason()).isNotBlank();
    }

    @Test
    void wholeNumberAmount_isDeclined() {
        // Amounts ending in .00 trigger decline for testing
        var r = PaymentRecord.simulate(ORDER_ID, CUST, new BigDecimal("50.00"), IDEM_KEY);
        assertThat(r.isApproved()).isFalse();
    }

    @Test
    void paymentHasOrderId() {
        var r = PaymentRecord.simulate(ORDER_ID, CUST, new BigDecimal("29.99"), IDEM_KEY);
        assertThat(r.getOrderId()).isEqualTo(ORDER_ID);
    }

    @Test
    void simulateAssignsNewUUID() {
        var r1 = PaymentRecord.simulate(ORDER_ID, CUST, new BigDecimal("9.99"), "k1");
        var r2 = PaymentRecord.simulate(UUID.randomUUID(), CUST, new BigDecimal("9.99"), "k2");
        assertThat(r1.getId()).isNotEqualTo(r2.getId());
    }
}
