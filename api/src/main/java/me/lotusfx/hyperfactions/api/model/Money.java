package me.lotusfx.hyperfactions.api.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Exact money value with a fixed scale of two. Never use floating point for balances.
 */
public final class Money implements Comparable<Money> {
    public static final int SCALE = 2;

    private final BigDecimal amount;
    private final String currency;

    private Money(final BigDecimal amount, final String currency) {
        this.amount = amount.setScale(SCALE, RoundingMode.HALF_UP);
        this.currency = Objects.requireNonNull(currency, "currency");
    }

    public static Money of(final BigDecimal amount, final String currency) {
        return new Money(Objects.requireNonNull(amount, "amount"), currency);
    }

    public static Money of(final double amount, final String currency) {
        return new Money(BigDecimal.valueOf(amount), currency);
    }

    public static Money zero(final String currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public double doubleValue() {
        return amount.doubleValue();
    }

    public Money add(final Money other) {
        assertCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money subtract(final Money other) {
        assertCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }

    public Money multiply(final BigDecimal factor) {
        return new Money(amount.multiply(factor), currency);
    }

    public Money negate() {
        return new Money(amount.negate(), currency);
    }

    public Money abs() {
        return new Money(amount.abs(), currency);
    }

    public boolean isZero() {
        return amount.compareTo(BigDecimal.ZERO) == 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    public boolean isNegative() {
        return amount.signum() < 0;
    }

    private void assertCurrency(final Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("currency mismatch: " + currency + " vs " + other.currency);
        }
    }

    @Override
    public int compareTo(final Money other) {
        assertCurrency(other);
        return amount.compareTo(other.amount);
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Money)) {
            return false;
        }
        final Money that = (Money) other;
        return amount.compareTo(that.amount) == 0 && currency.equals(that.currency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(amount.stripTrailingZeros(), currency);
    }

    @Override
    public String toString() {
        return amount.toPlainString() + ' ' + currency;
    }
}
