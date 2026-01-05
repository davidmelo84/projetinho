// back/src/main/java/com/crypto/domain/valueobject/Percentage.java
package com.crypto.domain.valueobject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Value Object imutável representando percentuais
 */
public final class Percentage {
    
    public static final Percentage ZERO = new Percentage(BigDecimal.ZERO);
    public static final Percentage ONE_HUNDRED = new Percentage(BigDecimal.valueOf(100));
    
    private final BigDecimal value; // Armazenado como decimal (5% = 5.0)
    
    private Percentage(BigDecimal value) {
        if (value == null) {
            throw new IllegalArgumentException("Percentage value cannot be null");
        }
        this.value = value.setScale(4, RoundingMode.HALF_UP);
    }
    
    // Factory methods
    public static Percentage of(BigDecimal value) {
        return new Percentage(value);
    }
    
    public static Percentage of(double value) {
        return new Percentage(BigDecimal.valueOf(value));
    }
    
    /**
     * Calcula percentual a partir de dois valores monetários
     * Formula: ((newValue - oldValue) / oldValue) * 100
     */
    public static Percentage calculate(Money newValue, Money oldValue) {
        if (oldValue.isZero()) {
            return ZERO;
        }
        
        BigDecimal difference = newValue.getAmount().subtract(oldValue.getAmount());
        BigDecimal percentage = difference
            .divide(oldValue.getAmount(), 4, RoundingMode.HALF_UP)
            .multiply(BigDecimal.valueOf(100));
        
        return new Percentage(percentage);
    }
    
    /**
     * Calcula percentual a partir de razão (ex: 0.05 = 5%)
     */
    public static Percentage fromRatio(BigDecimal ratio) {
        return new Percentage(ratio.multiply(BigDecimal.valueOf(100)));
    }
    
    // Operações
    public Percentage add(Percentage other) {
        return new Percentage(this.value.add(other.value));
    }
    
    public Percentage subtract(Percentage other) {
        return new Percentage(this.value.subtract(other.value));
    }
    
    /**
     * Aplica o percentual a um valor monetário
     * Ex: 10% de $100 = $10
     */
    public Money applyTo(Money amount) {
        BigDecimal multiplier = value.divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
        return amount.multiply(multiplier);
    }
    
    /**
     * Aumenta um valor pelo percentual
     * Ex: $100 + 10% = $110
     */
    public Money increase(Money amount) {
        Money increase = applyTo(amount);
        return amount.add(increase);
    }
    
    /**
     * Diminui um valor pelo percentual
     * Ex: $100 - 10% = $90
     */
    public Money decrease(Money amount) {
        Money decrease = applyTo(amount);
        return amount.subtract(decrease);
    }
    
    // Comparações
    public boolean isGreaterThan(Percentage other) {
        return this.value.compareTo(other.value) > 0;
    }
    
    public boolean isLessThan(Percentage other) {
        return this.value.compareTo(other.value) < 0;
    }
    
    public boolean isPositive() {
        return this.value.compareTo(BigDecimal.ZERO) > 0;
    }
    
    public boolean isNegative() {
        return this.value.compareTo(BigDecimal.ZERO) < 0;
    }
    
    public boolean isZero() {
        return this.value.compareTo(BigDecimal.ZERO) == 0;
    }
    
    // Getters
    public BigDecimal getValue() {
        return value;
    }
    
    public double toDouble() {
        return value.doubleValue();
    }
    
    /**
     * Retorna como razão (ex: 5% = 0.05)
     */
    public BigDecimal toRatio() {
        return value.divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Percentage that = (Percentage) o;
        return value.compareTo(that.value) == 0;
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(value);
    }
    
    @Override
    public String toString() {
        return value.setScale(2, RoundingMode.HALF_UP).toString() + "%";
    }
}
