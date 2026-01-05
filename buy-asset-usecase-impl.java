// back/src/main/java/com/crypto/application/usecase/BuyAssetUseCaseImpl.java
package com.crypto.application.usecase;

import com.crypto.domain.model.portfolio.Portfolio;
import com.crypto.domain.port.in.BuyAssetUseCase;
import com.crypto.domain.port.out.*;
import com.crypto.domain.valueobject.TransactionId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static com.crypto.domain.port.in.GetTransactionHistoryUseCase.TransactionType;

/**
 * Implementação do Use Case: Comprar Ativo
 * 
 * Responsabilidades:
 * 1. Buscar ou criar portfolio
 * 2. Executar compra (delegar para domínio)
 * 3. Registrar transação
 * 4. Persistir mudanças
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BuyAssetUseCaseImpl implements BuyAssetUseCase {
    
    private final PortfolioRepository portfolioRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    
    @Override
    @Transactional
    public BuyAssetResult execute(BuyAssetCommand command) {
        log.info("Executing BuyAsset for user: {}, coin: {}, quantity: {}",
            command.userId(), command.coinSymbol(), command.quantity());
        
        // 1. Validar usuário existe
        userRepository.findById(command.userId())
            .orElseThrow(() -> new UserNotFoundException(command.userId()));
        
        // 2. Buscar ou criar portfolio
        Portfolio portfolio = portfolioRepository
            .findByUserId(command.userId())
            .orElseGet(() -> Portfolio.create(command.userId()));
        
        // 3. Executar compra (lógica no domínio)
        portfolio.buyAsset(
            command.coinSymbol(),
            command.quantity(),
            command.pricePerUnit()
        );
        
        // 4. Salvar portfolio
        Portfolio savedPortfolio = portfolioRepository.save(portfolio);
        
        // 5. Registrar transação
        TransactionId transactionId = TransactionId.generate();
        TransactionRepository.TransactionRecord transaction = 
            new TransactionRepository.TransactionRecord(
                transactionId,
                command.userId(),
                savedPortfolio.getId(),
                command.coinSymbol(),
                command.coinName(),
                TransactionType.BUY,
                command.quantity(),
                command.pricePerUnit(),
                command.calculateTotalValue(),
                command.notes(),
                LocalDateTime.now(),
                LocalDateTime.now()
            );
        
        transactionRepository.save(transaction);
        
        // 6. Buscar posição atualizada
        var position = savedPortfolio.getPosition(command.coinSymbol())
            .orElseThrow(() -> new IllegalStateException("Position not found after buy"));
        
        // 7. Retornar resultado
        log.info("BuyAsset executed successfully. Transaction ID: {}", transactionId);
        
        return new BuyAssetResult(
            transactionId,
            savedPortfolio.getId(),
            command.coinSymbol(),
            position.getQuantity(),
            position.getAveragePrice(),
            position.getTotalInvested(),
            command.calculateTotalValue()
        );
    }
}

// Exceção customizada
class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(com.crypto.domain.valueobject.UserId userId) {
        super("User not found: " + userId);
    }
}
