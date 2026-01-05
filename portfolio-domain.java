// back/src/main/java/com/crypto/domain/model/portfolio/Portfolio.java
package com.crypto.domain.model.portfolio;

import com.crypto.domain.valueobject.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Agregado raiz do Portfolio
 * Contém toda a lógica de negócio relacionada a compra/venda de ativos
 */
public class Portfolio {
    
    private final PortfolioId id;
    private final UserId userId;
    private final Map<CoinSymbol, Position> positions;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // Construtor privado - usar Factory Methods
    private Portfolio(PortfolioId id, UserId userId, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.positions = new HashMap<>();
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }
    
    // Factory Methods
    public static Portfolio create(UserId userId) {
        LocalDateTime now = LocalDateTime.now();
        return new Portfolio(PortfolioId.generate(), userId, now);
    }
    
    public static Portfolio reconstitute(
        PortfolioId id,
        UserId userId,
        Map<CoinSymbol, Position> positions,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
    ) {
        Portfolio portfolio = new Portfolio(id, userId, createdAt);
        portfolio.positions.putAll(positions);
        portfolio.updatedAt = updatedAt;
        return portfolio;
    }
    
    // ========================================
    // OPERAÇÕES DE NEGÓCIO
    // ========================================
    
    /**
     * Compra um ativo
     * Atualiza posição existente ou cria nova
     */
    public void buyAsset(CoinSymbol symbol, Quantity quantity, Money pricePerUnit) {
        validateBuyOperation(symbol, quantity, pricePerUnit);
        
        Position position = positions.get(symbol);
        
        if (position == null) {
            position = Position.createNew(symbol, quantity, pricePerUnit);
        } else {
            position = position.increasePosition(quantity, pricePerUnit);
        }
        
        positions.put(symbol, position);
        this.updatedAt = LocalDateTime.now();
    }
    
    /**
     * Vende um ativo
     * Aplica FIFO (First In, First Out) para cálculo de lucro/prejuízo
     */
    public Money sellAsset(CoinSymbol symbol, Quantity quantity, Money currentPrice) {
        validateSellOperation(symbol, quantity);
        
        Position position = positions.get(symbol);
        
        if (position == null) {
            throw new InsufficientBalanceException(
                "No position found for " + symbol
            );
        }
        
        if (position.getQuantity().isLessThan(quantity)) {
            throw new InsufficientBalanceException(
                String.format(
                    "Insufficient balance for %s. Have: %s, Need: %s",
                    symbol, position.getQuantity(), quantity
                )
            );
        }
        
        // Calcular lucro/prejuízo
        Money profitLoss = calculateProfitLoss(position, quantity, currentPrice);
        
        // Atualizar posição
        Position updatedPosition = position.decreasePosition(quantity);
        
        if (updatedPosition.isEmpty()) {
            positions.remove(symbol);
        } else {
            positions.put(symbol, updatedPosition);
        }
        
        this.updatedAt = LocalDateTime.now();
        
        return profitLoss;
    }
    
    /**
     * Calcula lucro/prejuízo de uma venda
     */
    private Money calculateProfitLoss(Position position, Quantity quantityToSell, Money currentPrice) {
        Money averageBuyPrice = position.getAveragePrice();
        Money costBasis = averageBuyPrice.multiply(quantityToSell.getValue());
        Money saleProceeds = currentPrice.multiply(quantityToSell.getValue());
        return saleProceeds.subtract(costBasis);
    }
    
    // ========================================
    // CONSULTAS
    // ========================================
    
    /**
     * Calcula valor total do portfolio com preços atuais
     */
    public Money calculateTotalValue(Map<CoinSymbol, Money> currentPrices) {
        return positions.values().stream()
            .map(position -> {
                Money currentPrice = currentPrices.get(position.getCoinSymbol());
                if (currentPrice == null) {
                    // Se não tiver preço atual, usar preço médio de compra
                    currentPrice = position.getAveragePrice();
                }
                return position.calculateCurrentValue(currentPrice);
            })
            .reduce(Money.ZERO, Money::add);
    }
    
    /**
     * Calcula valor total investido
     */
    public Money calculateTotalInvested() {
        return positions.values().stream()
            .map(Position::getTotalInvested)
            .reduce(Money.ZERO, Money::add);
    }
    
    /**
     * Calcula percentual de lucro/prejuízo total
     */
    public Percentage calculateTotalProfitLossPercentage(Map<CoinSymbol, Money> currentPrices) {
        Money totalValue = calculateTotalValue(currentPrices);
        Money totalInvested = calculateTotalInvested();
        return Percentage.calculate(totalValue, totalInvested);
    }
    
    /**
     * Calcula lucro/prejuízo total em dinheiro
     */
    public Money calculateTotalProfitLoss(Map<CoinSymbol, Money> currentPrices) {
        Money totalValue = calculateTotalValue(currentPrices);
        Money totalInvested = calculateTotalInvested();
        return totalValue.subtract(totalInvested);
    }
    
    /**
     * Verifica se possui uma moeda específica
     */
    public boolean hasPosition(CoinSymbol symbol) {
        return positions.containsKey(symbol);
    }
    
    /**
     * Retorna posição específica
     */
    public Optional<Position> getPosition(CoinSymbol symbol) {
        return Optional.ofNullable(positions.get(symbol));
    }
    
    /**
     * Verifica se portfolio está vazio
     */
    public boolean isEmpty() {
        return positions.isEmpty();
    }
    
    // ========================================
    // VALIDAÇÕES
    // ========================================
    
    private void validateBuyOperation(CoinSymbol symbol, Quantity quantity, Money pricePerUnit) {
        if (symbol == null) {
            throw new IllegalArgumentException("Coin symbol cannot be null");
        }
        if (quantity == null || quantity.isZero()) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        if (pricePerUnit == null || !pricePerUnit.isPositive()) {
            throw new IllegalArgumentException("Price per unit must be positive");
        }
    }
    
    private void validateSellOperation(CoinSymbol symbol, Quantity quantity) {
        if (symbol == null) {
            throw new IllegalArgumentException("Coin symbol cannot be null");
        }
        if (quantity == null || quantity.isZero()) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
    }
    
    // ========================================
    // GETTERS
    // ========================================
    
    public PortfolioId getId() {
        return id;
    }
    
    public UserId getUserId() {
        return userId;
    }
    
    public Collection<Position> getPositions() {
        return Collections.unmodifiableCollection(positions.values());
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Portfolio portfolio = (Portfolio) o;
        return id.equals(portfolio.id);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

// Exceção customizada
class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException(String message) {
        super(message);
    }
}
