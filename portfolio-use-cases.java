// back/src/main/java/com/crypto/domain/port/in/BuyAssetUseCase.java
package com.crypto.domain.port.in;

import com.crypto.domain.valueobject.*;

/**
 * Use Case: Comprar um ativo
 */
public interface BuyAssetUseCase {
    
    BuyAssetResult execute(BuyAssetCommand command);
    
    /**
     * Command (entrada imutável)
     */
    record BuyAssetCommand(
        UserId userId,
        CoinSymbol coinSymbol,
        String coinName,
        Quantity quantity,
        Money pricePerUnit,
        String notes
    ) {
        public BuyAssetCommand {
            if (userId == null) {
                throw new IllegalArgumentException("userId is required");
            }
            if (coinSymbol == null) {
                throw new IllegalArgumentException("coinSymbol is required");
            }
            if (coinName == null || coinName.isBlank()) {
                throw new IllegalArgumentException("coinName is required");
            }
            if (quantity == null || quantity.isZero()) {
                throw new IllegalArgumentException("quantity must be greater than zero");
            }
            if (pricePerUnit == null || !pricePerUnit.isPositive()) {
                throw new IllegalArgumentException("pricePerUnit must be positive");
            }
        }
        
        public Money calculateTotalValue() {
            return pricePerUnit.multiply(quantity.getValue());
        }
    }
    
    /**
     * Result (saída)
     */
    record BuyAssetResult(
        TransactionId transactionId,
        PortfolioId portfolioId,
        CoinSymbol coinSymbol,
        Quantity newTotalQuantity,
        Money newAveragePrice,
        Money newTotalInvested,
        Money transactionTotal
    ) {}
}

// back/src/main/java/com/crypto/domain/port/in/SellAssetUseCase.java
package com.crypto.domain.port.in;

import com.crypto.domain.valueobject.*;

/**
 * Use Case: Vender um ativo
 */
public interface SellAssetUseCase {
    
    SellAssetResult execute(SellAssetCommand command);
    
    record SellAssetCommand(
        UserId userId,
        CoinSymbol coinSymbol,
        String coinName,
        Quantity quantity,
        Money pricePerUnit,
        String notes
    ) {
        public SellAssetCommand {
            if (userId == null) {
                throw new IllegalArgumentException("userId is required");
            }
            if (coinSymbol == null) {
                throw new IllegalArgumentException("coinSymbol is required");
            }
            if (coinName == null || coinName.isBlank()) {
                throw new IllegalArgumentException("coinName is required");
            }
            if (quantity == null || quantity.isZero()) {
                throw new IllegalArgumentException("quantity must be greater than zero");
            }
            if (pricePerUnit == null || !pricePerUnit.isPositive()) {
                throw new IllegalArgumentException("pricePerUnit must be positive");
            }
        }
        
        public Money calculateTotalValue() {
            return pricePerUnit.multiply(quantity.getValue());
        }
    }
    
    record SellAssetResult(
        TransactionId transactionId,
        PortfolioId portfolioId,
        CoinSymbol coinSymbol,
        Quantity remainingQuantity,
        Money profitLoss,
        Percentage profitLossPercentage,
        Money transactionTotal,
        boolean positionClosed
    ) {}
}

// back/src/main/java/com/crypto/domain/port/in/GetPortfolioUseCase.java
package com.crypto.domain.port.in;

import com.crypto.domain.valueobject.*;
import java.util.List;

/**
 * Use Case: Consultar portfolio do usuário
 */
public interface GetPortfolioUseCase {
    
    GetPortfolioResult execute(GetPortfolioQuery query);
    
    record GetPortfolioQuery(UserId userId) {
        public GetPortfolioQuery {
            if (userId == null) {
                throw new IllegalArgumentException("userId is required");
            }
        }
    }
    
    record GetPortfolioResult(
        PortfolioId portfolioId,
        UserId userId,
        List<PositionView> positions,
        Money totalInvested,
        Money totalCurrentValue,
        Money totalProfitLoss,
        Percentage totalProfitLossPercentage
    ) {}
    
    record PositionView(
        CoinSymbol coinSymbol,
        String coinName,
        Quantity quantity,
        Money averagePrice,
        Money currentPrice,
        Money totalInvested,
        Money currentValue,
        Money profitLoss,
        Percentage profitLossPercentage
    ) {}
}

// back/src/main/java/com/crypto/domain/port/in/GetTransactionHistoryUseCase.java
package com.crypto.domain.port.in;

import com.crypto.domain.valueobject.*;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Use Case: Consultar histórico de transações
 */
public interface GetTransactionHistoryUseCase {
    
    List<TransactionView> execute(GetTransactionHistoryQuery query);
    
    record GetTransactionHistoryQuery(
        UserId userId,
        CoinSymbol filterByCoin,
        TransactionType filterByType,
        int page,
        int size
    ) {
        public GetTransactionHistoryQuery {
            if (userId == null) {
                throw new IllegalArgumentException("userId is required");
            }
            if (page < 0) {
                throw new IllegalArgumentException("page must be >= 0");
            }
            if (size < 1 || size > 100) {
                throw new IllegalArgumentException("size must be between 1 and 100");
            }
        }
        
        // Construtor simplificado
        public GetTransactionHistoryQuery(UserId userId) {
            this(userId, null, null, 0, 20);
        }
    }
    
    record TransactionView(
        TransactionId transactionId,
        CoinSymbol coinSymbol,
        String coinName,
        TransactionType type,
        Quantity quantity,
        Money pricePerUnit,
        Money totalValue,
        String notes,
        LocalDateTime executedAt
    ) {}
    
    enum TransactionType {
        BUY, SELL
    }
}
