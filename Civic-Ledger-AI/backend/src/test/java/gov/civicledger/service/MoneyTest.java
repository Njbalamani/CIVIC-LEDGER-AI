package gov.civicledger.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoneyTest {

    @Test
    void nzReturnsZeroForNull() {
        assertEquals(BigDecimal.ZERO, Money.nz(null));
        assertEquals(new BigDecimal("12.5"), Money.nz(new BigDecimal("12.5")));
    }

    @Test
    void amountNormalisesScaleWithHalfUpRounding() {
        assertEquals(new BigDecimal("1.2346"), Money.amount(new BigDecimal("1.23455")));
        assertEquals(new BigDecimal("0.0000"), Money.amount(null));
        assertEquals(4, Money.amount(new BigDecimal("10")).scale());
    }

    @Test
    void percentComputesUtilisationSafely() {
        assertEquals(new BigDecimal("12.50"),
                Money.percent(new BigDecimal("25"), new BigDecimal("200")));
        assertEquals(new BigDecimal("0.00"), Money.percent(new BigDecimal("25"), BigDecimal.ZERO));
        assertEquals(new BigDecimal("0.00"), Money.percent(null, null));
        assertEquals(new BigDecimal("50.00"),
                Money.percent(new BigDecimal("50"), new BigDecimal("100")));
    }

    @Test
    void addTreatsNullsAsZero() {
        assertEquals(new BigDecimal("5"), Money.add(new BigDecimal("5"), null));
        assertEquals(new BigDecimal("8"), Money.add(null, new BigDecimal("8")));
        assertEquals(BigDecimal.ZERO, Money.add(null, null));
    }
}
