// back/src/main/java/com/crypto/adapter/in/rest/PortfolioControllerV2.java
package com.crypto.adapter.in.rest;

import com.crypto.domain.port.in.*;
import com.crypto.domain.valueobject.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Controller REST adaptado para arquitetura hexagonal
 * Delega TUDO para Use Cases, não tem lógica de negócio
 * 
 * NOTA: Mantido PortfolioController original intacto para compatibilidade
 * Este controller pode substituir gradualmente o antigo
 */
@Slf4j
@RestController
@RequestMapping("/api/v2/portfolio")
@RequiredArgsConstructor
public class PortfolioControllerV2 {
    
    // Use Cases (portas de entrada)
    private final BuyAssetUseCase buyAssetUseCase;
    private final SellAssetUseCase sellAssetUseCase;
    private final GetPortfolioUseCase getPortfolioUseCase;
    
    /**
     * GET /api/v2/portfolio
     * Retorna portfolio completo do usuário autenticado
     */
    @GetMapping
    public ResponseEntity<GetPortfolioResponse> getPortfolio(Authentication auth) {
        try {
            String username = auth.getName();
            UserId userId = UserId.of(username);
            
            // Executar use case
            var query = new GetPortfolioUseCase.GetPortfolioQuery(userId);
            var result = getPortfolioUseCase.execute(query);
            
            // Mapear para DTO de resposta
            var response = mapToGetPortfolioResponse(result);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("Error getting portfolio", e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * POST /api/v2/portfolio/buy
     * Compra um ativo
     */
    @PostMapping("/buy")
    public ResponseEntity<BuyAssetResponse> buyAsset(
        @RequestBody BuyAssetRequest request,
        Authentication auth
    ) {
        try {
            String username = auth.getName();
            
            // Converter DTO → Command
            var command = new BuyAssetUseCase.BuyAssetCommand(
                UserId.of(username),
                CoinSymbol.of(request.coinSymbol()),
                request.coinName(),
                Quantity.of(request.quantity()),
                Money.of(request.pricePerUnit()),
                request.notes()
            );
            
            // Executar use case
            var result = buyAssetUseCase.execute(command);
            
            // Converter Result → DTO de resposta
            var response = new BuyAssetResponse(
                result.transactionId().getValue(),
                result.portfolioId().getValue(),
                result.coinSymbol().getValue(),
                result.newTotalQuantity().getValue(),
                result.newAveragePrice().getAmount(),
                result.newTotalInvested().getAmount(),
                result.transactionTotal().getAmount()
            );
            
            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            log.warn("Invalid buy request: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error buying asset", e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * POST /api/v2/portfolio/sell
     * Vende um ativo
     */
    @PostMapping("/sell")
    public ResponseEntity<SellAssetResponse> sellAsset(
        @RequestBody SellAssetRequest request,
        Authentication auth
    ) {
        try {
            String username = auth.getName();
            
            var command = new SellAssetUseCase.SellAssetCommand(
                UserId.of(username),
                CoinSymbol.of(request.coinSymbol()),
                request.coinName(),
                Quantity.of(request.quantity()),
                Money.of(request.pricePerUnit()),
                request.notes()
            );
            
            var result = sellAssetUseCase.execute(command);
            
            var response = new SellAssetResponse(
                result.transactionId().getValue(),
                result.portfolioId().getValue(),
                result.coinSymbol().getValue(),
                result.remainingQuantity().getValue(),
                result.profitLoss().getAmount(),
                result.profitLossPercentage().getValue(),
                result.transactionTotal().getAmount(),
                result.positionClosed()
            );
            
            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            log.warn("Invalid sell request: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error selling asset", e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    // ========================================
    // DTOs (Request/Response)
    // ========================================
    
    record BuyAssetRequest(
        String coinSymbol,
        String coinName,
        BigDecimal quantity,
        BigDecimal pricePerUnit,
        String notes
    ) {}
    
    record BuyAssetResponse(
        String transactionId,
        String portfolioId,
        String coinSymbol,
        BigDecimal newTotalQuantity,
        BigDecimal newAveragePrice,
        BigDecimal newTotalInvested,
        BigDecimal transactionTotal
    ) {}
    
    record SellAssetRequest(
        String coinSymbol,
        String coinName,
        BigDecimal quantity,
        BigDecimal pricePerUnit,
        String notes
    ) {}
    
    record SellAssetResponse(
        String transactionId,
        String portfolioId,
        String coinSymbol,
        BigDecimal remainingQuantity,
        BigDecimal profitLoss,
        BigDecimal profitLossPercentage,
        BigDecimal transactionTotal,
        boolean positionClosed
    ) {}
    
    record GetPortfolioResponse(
        String portfolioId,
        String userId,
        List<PositionDto> positions,
        BigDecimal totalInvested,
        BigDecimal totalCurrentValue,
        BigDecimal totalProfitLoss,
        BigDecimal totalProfitLossPercentage
    ) {}
    
    record PositionDto(
        String coinSymbol,
        String coinName,
        BigDecimal quantity,
        BigDecimal averagePrice,
        BigDecimal currentPrice,
        BigDecimal totalInvested,
        BigDecimal currentValue,
        BigDecimal profitLoss,
        BigDecimal profitLossPercentage
    ) {}
    
    // ========================================
    // Mappers
    // ========================================
    
    private GetPortfolioResponse mapToGetPortfolioResponse(GetPortfolioUseCase.GetPortfolioResult result) {
        List<PositionDto> positions = result.positions().stream()
            .map(pos -> new PositionDto(
                pos.coinSymbol().getValue(),
                pos.coinName(),
                pos.quantity().getValue(),
                pos.averagePrice().getAmount(),
                pos.currentPrice().getAmount(),
                pos.totalInvested().getAmount(),
                pos.currentValue().getAmount(),
                pos.profitLoss().getAmount(),
                pos.profitLossPercentage().getValue()
            ))
            .toList();
        
        return new GetPortfolioResponse(
            result.portfolioId().getValue(),
            result.userId().getValue(),
            positions,
            result.totalInvested().getAmount(),
            result.totalCurrentValue().getAmount(),
            result.totalProfitLoss().getAmount(),
            result.totalProfitLossPercentage().getValue()
        );
    }
}
