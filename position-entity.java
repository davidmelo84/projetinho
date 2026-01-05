// back/src/main/java/com/crypto/domain/model/portfolio/Position.java
package com.crypto.domain.model.portfolio;

import com.crypto.domain.valueobject.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Entidade representando uma posição em um ativo específico
 * Parte do agregado Portfolio
 * Imutável - operações retornam novas instâncias
 */
public class Position {
    
    private final CoinSymbol coinSymbol;
    private final Quantity quantity;
    private final Money averagePrice;
    private final Money totalInvested;
    
    // Construtor privado
    private Position(CoinSymbol coinSymbol, Quantity quantity, Money averagePrice, Money totalInvested) {
        this.coinSymbol = coinSymbol;
        this.quantity = quantity;
        this.averagePrice = averagePrice;
        this.totalInvested = totalInvested;
    }
    
    // ========================================
    // FACTORY METHODS
    // ========================================
    
    /**
     * Cria nova posição inicial
     */
    public static Position createNew(CoinSymbol symbol, Quantity quantity, Money pricePerUnit) {
        Money totalInvested = pricePerUnit.multiply(quantity.getValue());
        return new Position(symbol, quantity, pricePerUnit, totalInvested);
    }
    
    /**
     * Reconstitui posição existente (para carregar do banco)
     */
    public static Position reconstitute(
        CoinSymbol symbol,
        Quantity quantity,
        Money averagePrice,
        Money totalInvested
    ) {
        return new Position(symbol, quantity, averagePrice, totalInvested);
    }
    
    // ========================================
    // OPERAÇÕES (IMUTÁVEIS)
    // ========================================
    
    /**
     * Aumenta a posição com nova compra
     * Recalcula preço médio ponderado
     */
    public Position increasePosition(Quantity additionalQuantity, Money newPricePerUnit) {
        // Novo total investido
        Money additionalInvestment = newPricePerUnit.multiply(additionalQuantity.getValue());
        Money newTotalInvested = this.totalInvested.add(additionalInvestment);
        
        // Nova quantidade total
        Quantity newTotalQuantity = this.quantity.add(additionalQuantity);
        
        // Novo preço médio ponderado
        Money newAveragePrice = newTotalInvested.divide(newTotalQuantity.getValue());
        
        return new Position(this.coinSymbol, newTotalQuantity, newAveragePrice, newTotalInvested);
    }
    
    /**
     * Diminui a posição com venda
     * Mantém preço médio, reduz proporcionalmente o investimento total
     */
    public Position decreasePosition(Quantity quantityToSell) {
        if (quantityToSell.isGreaterThan(this.quantity)) {
            throw new IllegalArgumentException(
                "Cannot sell more than available. Have: " + this.quantity + ", Selling: " + quantityToSell
            );
        }
        
        // Nova quantidade
        Quantity newQuantity = this.quantity.subtract(quantityToSell);
        
        // Calcular percentual vendido
        BigDecimal percentageSold = quantityToSell.getValue()
            .divide(this.quantity.getValue(), 8, RoundingMode.HALF_UP);
        
        // Reduzir investimento total proporcionalmente
        Money investmentSold = this.totalInvested.multiply(percentageSold);
        Money newTotalInvested = this.totalInvested.subtract(investmentSold);
        
        // Preço médio permanece o mesmo
        return new Position(this.coinSymbol, newQuantity, this.averagePrice, newTotalInvested);
    }
    
    // ========================================
    // CÁLCULOS
    // ========================================
    
    /**
     * Calcula valor atual da posição com preço atual
     */
    public Money calculateCurrentValue(Money currentPrice) {
        return currentPrice.multiply(this.quantity.getValue());
    }
    
    /**
     * Calcula lucro/prejuízo absoluto
     */
    public Money calculateProfitLoss(Money currentPrice) {
        Money currentValue = calculateCurrentValue(currentPrice);
        return currentValue.subtract(this.totalInvested);
    }
    
    /**
     * Calcula percentual de lucro/prejuízo
     */
    public Percentage calculateProfitLossPercentage(Money currentPrice) {
        Money currentValue = calculateCurrentValue(currentPrice);
        return Percentage.calculate(currentValue, this.totalInvested);
    }
    
    /**
     * Verifica se posição está vazia (sem quantidade)
     */
    public boolean isEmpty() {
        return this.quantity.isZero();
    }
    
    /**
     * Verifica se está em lucro com preço atual
     */
    public boolean isInProfit(Money currentPrice) {
        return currentPrice.isGreaterThan(this.averagePrice);
    }
    
    /**
     * Verifica se está em prejuízo com preço atual
     */
    public boolean isInLoss(Money currentPrice) {
        return currentPrice.isLessThan(this.averagePrice);
    }
    
    // ========================================
    // GETTERS
    // ========================================
    
    public CoinSymbol getCoinSymbol() {
        return coinSymbol;
    }
    
    public Quantity getQuantity() {
        return quantity;
    }
    
    public Money getAveragePrice() {
        return averagePrice;
    }
    
    public Money getTotalInvested() {
        return totalInvested;
    }
    
    // ========================================
    // OBJECT METHODS
    // ========================================
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Position position = (Position) o;
        return coinSymbol.equals(position.coinSymbol);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(coinSymbol);
    }
    
    @Override
    public String toString() {
        return String.format(
            "Position{symbol=%s, quantity=%s, avgPrice=%s, invested=%s}",
            coinSymbol, quantity, averagePrice, totalInvested
        );
    }
}
