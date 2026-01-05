// back/src/main/java/com/crypto/application/usecase/GetPortfolioUseCaseImpl.java
package com.crypto.application.usecase;

import com.crypto.domain.model.portfolio.Portfolio;
import com.crypto.domain.model.portfolio.Position;
import com.crypto.domain.port.in.GetPortfolioUseCase;
import com.crypto.domain.port.out.*;
import com.crypto.domain.valueobject.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementação do Use Case: Consultar Portfolio
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GetPortfolioUseCaseImpl implements GetPortfolioUseCase {
    
    private final PortfolioRepository portfolioRepository;
    private final CryptoPriceProvider priceProvider;
    private final UserRepository userRepository;
    
    @Override
    @Transactional(readOnly = true)
    public GetPortfolioResult execute(GetPortfolioQuery query) {
        log.debug("Getting portfolio for user: {}", query.userId());
        
        // 1. Validar usuário
        userRepository.findById(query.userId())
            .orElseThrow(() -> new UserNotFoundException(query.userId()));
        
        // 2. Buscar portfolio
        Portfolio portfolio = portfolioRepository
            .findByUserId(query.userId())
            .orElse(createEmptyPortfolio(query.userId()));
        
        // 3. Se vazio, retornar resultado vazio
        if (portfolio.isEmpty()) {
            return createEmptyResult(portfolio);
        }
        
        // 4. Buscar preços atuais de todas as moedas do portfolio
        Set<CoinSymbol> symbols = portfolio.getPositions().stream()
            .map(Position::getCoinSymbol)
            .collect(Collectors.toSet());
        
        Map<CoinSymbol, Money> currentPrices = priceProvider.getCurrentPrices(symbols);
        
        // 5. Mapear posições para views
        List<PositionView> positionViews = portfolio.getPositions().stream()
            .map(position -> mapToPositionView(position, currentPrices))
            .sorted((a, b) -> b.currentValue().getAmount()
                .compareTo(a.currentValue().getAmount())) // Ordenar por valor atual DESC
            .toList();
        
        // 6. Calcular totais
        Money totalInvested = portfolio.calculateTotalInvested();
        Money totalCurrentValue = portfolio.calculateTotalValue(currentPrices);
        Money totalProfitLoss = portfolio.calculateTotalProfitLoss(currentPrices);
        Percentage totalProfitLossPercentage = portfolio.calculateTotalProfitLossPercentage(currentPrices);
        
        log.debug("Portfolio retrieved: {} positions, Total Value: {}, P/L: {}",
            positionViews.size(), totalCurrentValue, totalProfitLoss);
        
        return new GetPortfolioResult(
            portfolio.getId(),
            query.userId(),
            positionViews,
            totalInvested,
            totalCurrentValue,
            totalProfitLoss,
            totalProfitLossPercentage
        );
    }
    
    private PositionView mapToPositionView(Position position, Map<CoinSymbol, Money> currentPrices) {
        Money currentPrice = currentPrices.getOrDefault(
            position.getCoinSymbol(),
            position.getAveragePrice() // Fallback se não tiver preço atual
        );
        
        Money currentValue = position.calculateCurrentValue(currentPrice);
        Money profitLoss = position.calculateProfitLoss(currentPrice);
        Percentage profitLossPercentage = position.calculateProfitLossPercentage(currentPrice);
        
        return new PositionView(
            position.getCoinSymbol(),
            position.getCoinSymbol().toString(), // TODO: buscar nome completo
            position.getQuantity(),
            position.getAveragePrice(),
            currentPrice,
            position.getTotalInvested(),
            currentValue,
            profitLoss,
            profitLossPercentage
        );
    }
    
    private Portfolio createEmptyPortfolio(UserId userId) {
        return Portfolio.create(userId);
    }
    
    private GetPortfolioResult createEmptyResult(Portfolio portfolio) {
        return new GetPortfolioResult(
            portfolio.getId(),
            portfolio.getUserId(),
            Collections.emptyList(),
            Money.ZERO,
            Money.ZERO,
            Money.ZERO,
            Percentage.ZERO
        );
    }
}
