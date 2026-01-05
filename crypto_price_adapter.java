// back/src/main/java/com/crypto/adapter/out/crypto/CoinGeckoPriceAdapter.java
package com.crypto.adapter.out.crypto;

import com.crypto.domain.port.out.CryptoPriceProvider;
import com.crypto.domain.valueobject.*;
import com.crypto.service.CoinGeckoApiService;
import com.crypto.model.CryptoCurrency;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Adapter que conecta o domínio ao CoinGecko
 * Converte entre DTOs externos e Value Objects do domínio
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CoinGeckoPriceAdapter implements CryptoPriceProvider {
    
    private final CoinGeckoApiService coinGeckoService;
    
    @Override
    public Money getCurrentPrice(CoinSymbol symbol) {
        log.debug("🔍 Buscando preço de: {}", symbol);
        
        try {
            String coinId = mapSymbolToCoinId(symbol);
            
            Optional<CryptoCurrency> crypto = coinGeckoService.getPrice(coinId);
            
            return crypto
                .map(c -> Money.of(c.getCurrentPrice()))
                .orElse(Money.ZERO);
                
        } catch (Exception e) {
            log.error("❌ Erro ao buscar preço de {}: {}", symbol, e.getMessage());
            return Money.ZERO;
        }
    }
    
    @Override
    public Map<CoinSymbol, Money> getCurrentPrices(Set<CoinSymbol> symbols) {
        log.debug("🔍 Buscando preços de {} moedas", symbols.size());
        
        try {
            // Converter símbolos para coinIds
            List<String> coinIds = symbols.stream()
                .map(this::mapSymbolToCoinId)
                .collect(Collectors.toList());
            
            // Buscar do CoinGecko
            List<CryptoCurrency> cryptos = coinGeckoService.getPricesByIds(coinIds);
            
            // Converter para Map<CoinSymbol, Money>
            return cryptos.stream()
                .collect(Collectors.toMap(
                    c -> CoinSymbol.of(c.getSymbol()),
                    c -> Money.of(c.getCurrentPrice())
                ));
                
        } catch (Exception e) {
            log.error("❌ Erro ao buscar múltiplos preços: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }
    
    @Override
    public Map<CoinSymbol, Money> getAllAvailablePrices() {
        log.debug("🔍 Buscando todos os preços disponíveis");
        
        try {
            List<CryptoCurrency> cryptos = coinGeckoService.getAllPrices();
            
            return cryptos.stream()
                .collect(Collectors.toMap(
                    c -> CoinSymbol.of(c.getSymbol()),
                    c -> Money.of(c.getCurrentPrice())
                ));
                
        } catch (Exception e) {
            log.error("❌ Erro ao buscar todos os preços: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }
    
    @Override
    public boolean isAvailable(CoinSymbol symbol) {
        try {
            String coinId = mapSymbolToCoinId(symbol);
            return coinGeckoService.getPrice(coinId).isPresent();
        } catch (Exception e) {
            return false;
        }
    }
    
    // ========================================
    // MAPEAMENTO SÍMBOLO → COIN ID
    // ========================================
    
    private String mapSymbolToCoinId(CoinSymbol symbol) {
        // Mapeamento dos símbolos mais comuns
        Map<String, String> symbolMap = Map.ofEntries(
            Map.entry("BTC", "bitcoin"),
            Map.entry("ETH", "ethereum"),
            Map.entry("ADA", "cardano"),
            Map.entry("DOT", "polkadot"),
            Map.entry("LINK", "chainlink"),
            Map.entry("SOL", "solana"),
            Map.entry("AVAX", "avalanche-2"),
            Map.entry("MATIC", "matic-network"),
            Map.entry("LTC", "litecoin"),
            Map.entry("BCH", "bitcoin-cash"),
            Map.entry("XRP", "ripple"),
            Map.entry("DOGE", "dogecoin"),
            Map.entry("BNB", "binancecoin")
        );
        
        String symbolStr = symbol.getValue().toUpperCase();
        return symbolMap.getOrDefault(symbolStr, symbolStr.toLowerCase());
    }
}