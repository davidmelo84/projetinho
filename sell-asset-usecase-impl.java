// back/src/main/java/com/crypto/application/usecase/SellAssetUseCaseImpl.java
package com.crypto.application.usecase;

import com.crypto.domain.model.portfolio.Portfolio;
import com.crypto.domain.port.in.SellAssetUseCase;
import com.crypto.domain.port.out.*;
import com.crypto.domain.valueobject.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static com.crypto.domain.port.in.GetTransactionHistoryUseCase.TransactionType;

/**
 * Implementação do Use Case: Vender Ativo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SellAssetUseCaseImpl implements SellAssetUseCase {
    
    private final PortfolioRepository portfolioRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    
    @Override
    @Transactional
    public SellAssetResult execute(SellAssetCommand command) {
        log.info("Executing SellAsset for user: {}, coin: {}, quantity: {}",
            command.userId(), command.coinSymbol(), command.quantity());
        
        // 1. Validar usuário
        userRepository.findById(command.userId())
            .orElseThrow(() -> new UserNotFoundException(command.userId()));
        
        // 2. Buscar portfolio
        Portfolio portfolio = portfolioRepository
            .findByUserId(command.userId())
            .orElseThrow(() -> new PortfolioNotFoundException(command.userId()));
        
        // 3. Verificar se tem a posição
        var positionBefore = portfolio.getPosition(command.coinSymbol())
            .orElseThrow(() -> new PositionNotFoundException(command.coinSymbol()));
        
        // 4. Executar venda (lógica no domínio)
        Money profitLoss = portfolio.sellAsset(
            command.coinSymbol(),
            command.quantity(),
            command.pricePerUnit()
        );
        
        // 5. Verificar se fechou a posição
        boolean positionClosed = !portfolio.hasPosition(command.coinSymbol());
        
        // 6. Calcular percentual de lucro/prejuízo
        Percentage profitLossPercentage = Percentage.calculate(
            command.pricePerUnit(),
            positionBefore.getAveragePrice()
        );
        
        // 7. Salvar portfolio
        Portfolio savedPortfolio = portfolioRepository.save(portfolio);
        
        // 8. Registrar transação
        TransactionId transactionId = TransactionId.generate();
        TransactionRepository.TransactionRecord transaction = 
            new TransactionRepository.TransactionRecord(
                transactionId,
                command.userId(),
                savedPortfolio.getId(),
                command.coinSymbol(),
                command.coinName(),
                TransactionType.SELL,
                command.quantity(),
                command.pricePerUnit(),
                command.calculateTotalValue(),
                command.notes(),
                LocalDateTime.now(),
                LocalDateTime.now()
            );
        
        transactionRepository.save(transaction);
        
        // 9. Quantidade restante
        Quantity remainingQuantity = positionClosed 
            ? Quantity.ZERO 
            : savedPortfolio.getPosition(command.coinSymbol()).get().getQuantity();
        
        log.info("SellAsset executed successfully. Transaction ID: {}, Profit/Loss: {}, Position closed: {}",
            transactionId, profitLoss, positionClosed);
        
        return new SellAssetResult(
            transactionId,
            savedPortfolio.getId(),
            command.coinSymbol(),
            remainingQuantity,
            profitLoss,
            profitLossPercentage,
            command.calculateTotalValue(),
            positionClosed
        );
    }
}

class PortfolioNotFoundException extends RuntimeException {
    public PortfolioNotFoundException(UserId userId) {
        super("Portfolio not found for user: " + userId);
    }
}

class PositionNotFoundException extends RuntimeException {
    public PositionNotFoundException(CoinSymbol symbol) {
        super("Position not found for coin: " + symbol);
    }
}
