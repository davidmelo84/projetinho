// back/src/main/java/com/crypto/domain/port/out/PortfolioRepository.java
package com.crypto.domain.port.out;

import com.crypto.domain.model.portfolio.Portfolio;
import com.crypto.domain.valueobject.*;
import java.util.Optional;

/**
 * Port de saída: Repositório de Portfolio
 * Implementação será feita por um adapter (JPA, MongoDB, etc)
 */
public interface PortfolioRepository {
    
    /**
     * Salva ou atualiza portfolio
     */
    Portfolio save(Portfolio portfolio);
    
    /**
     * Busca portfolio por ID
     */
    Optional<Portfolio> findById(PortfolioId id);
    
    /**
     * Busca portfolio por usuário
     */
    Optional<Portfolio> findByUserId(UserId userId);
    
    /**
     * Remove portfolio
     */
    void delete(PortfolioId id);
    
    /**
     * Verifica se usuário tem portfolio
     */
    boolean existsByUserId(UserId userId);
}

// back/src/main/java/com/crypto/domain/port/out/TransactionRepository.java
package com.crypto.domain.port.out;

import com.crypto.domain.port.in.GetTransactionHistoryUseCase.TransactionType;
import com.crypto.domain.valueobject.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Port de saída: Repositório de Transações
 */
public interface TransactionRepository {
    
    /**
     * Salva transação
     */
    TransactionRecord save(TransactionRecord transaction);
    
    /**
     * Busca transação por ID
     */
    Optional<TransactionRecord> findById(TransactionId id);
    
    /**
     * Lista transações do usuário
     */
    List<TransactionRecord> findByUserId(
        UserId userId, 
        int page, 
        int size
    );
    
    /**
     * Lista transações filtradas
     */
    List<TransactionRecord> findByUserIdAndFilters(
        UserId userId,
        CoinSymbol coinSymbol,
        TransactionType type,
        int page,
        int size
    );
    
    /**
     * Remove transação
     */
    void delete(TransactionId id);
    
    /**
     * Record representando uma transação (anêmico para persistência)
     */
    record TransactionRecord(
        TransactionId id,
        UserId userId,
        PortfolioId portfolioId,
        CoinSymbol coinSymbol,
        String coinName,
        TransactionType type,
        Quantity quantity,
        Money pricePerUnit,
        Money totalValue,
        String notes,
        LocalDateTime executedAt,
        LocalDateTime createdAt
    ) {}
}

// back/src/main/java/com/crypto/domain/port/out/CryptoPriceProvider.java
package com.crypto.domain.port.out;

import com.crypto.domain.valueobject.*;
import java.util.Map;
import java.util.Set;

/**
 * Port de saída: Provedor de preços de criptomoedas
 * Implementação será feita por adapters (CoinGecko, Binance, etc)
 */
public interface CryptoPriceProvider {
    
    /**
     * Obtém preço atual de uma moeda
     */
    Money getCurrentPrice(CoinSymbol symbol);
    
    /**
     * Obtém preços atuais de múltiplas moedas
     */
    Map<CoinSymbol, Money> getCurrentPrices(Set<CoinSymbol> symbols);
    
    /**
     * Obtém todas as moedas disponíveis com seus preços
     */
    Map<CoinSymbol, Money> getAllAvailablePrices();
    
    /**
     * Verifica se moeda está disponível
     */
    boolean isAvailable(CoinSymbol symbol);
}

// back/src/main/java/com/crypto/domain/port/out/UserRepository.java
package com.crypto.domain.port.out;

import com.crypto.domain.valueobject.*;
import java.util.Optional;

/**
 * Port de saída: Repositório de Usuários
 * Interface mínima necessária pelo domínio de Portfolio
 */
public interface UserRepository {
    
    /**
     * Busca usuário por ID
     */
    Optional<UserRecord> findById(UserId id);
    
    /**
     * Busca usuário por username
     */
    Optional<UserRecord> findByUsername(String username);
    
    /**
     * Verifica se usuário existe
     */
    boolean existsById(UserId id);
    
    /**
     * Record minimalista para o domínio
     */
    record UserRecord(
        UserId id,
        String username,
        Email email,
        boolean enabled
    ) {}
}
