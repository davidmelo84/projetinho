// back/src/main/java/com/crypto/adapter/out/persistence/PortfolioJpaAdapter.java
package com.crypto.adapter.out.persistence;

import com.crypto.domain.model.portfolio.Portfolio;
import com.crypto.domain.model.portfolio.Position;
import com.crypto.domain.port.out.PortfolioRepository;
import com.crypto.domain.valueobject.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Adapter JPA para persistência de Portfolio
 * Converte entre o modelo de domínio e entidades JPA
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PortfolioJpaAdapter implements PortfolioRepository {
    
    private final PortfolioJpaRepository jpaRepository;
    private final PositionJpaRepository positionRepository;
    
    @Override
    public Portfolio save(Portfolio portfolio) {
        log.debug("💾 Salvando portfolio: {}", portfolio.getId());
        
        // 1. Salvar ou atualizar a entidade Portfolio
        PortfolioEntity entity = toEntity(portfolio);
        PortfolioEntity saved = jpaRepository.save(entity);
        
        // 2. Salvar as posições
        positionRepository.deleteByPortfolioId(saved.getId());
        
        portfolio.getPositions().forEach(position -> {
            PositionEntity posEntity = toPositionEntity(position, saved.getId());
            positionRepository.save(posEntity);
        });
        
        return toDomain(saved);
    }
    
    @Override
    public Optional<Portfolio> findById(PortfolioId id) {
        log.debug("🔍 Buscando portfolio: {}", id);
        
        return jpaRepository.findById(id.toLong())
            .map(this::toDomain);
    }
    
    @Override
    public Optional<Portfolio> findByUserId(UserId userId) {
        log.debug("🔍 Buscando portfolio do usuário: {}", userId);
        
        return jpaRepository.findByUserId(userId.toLong())
            .map(this::toDomain);
    }
    
    @Override
    public void delete(PortfolioId id) {
        log.debug("🗑️ Removendo portfolio: {}", id);
        
        jpaRepository.deleteById(id.toLong());
        positionRepository.deleteByPortfolioId(id.toLong());
    }
    
    @Override
    public boolean existsByUserId(UserId userId) {
        return jpaRepository.existsByUserId(userId.toLong());
    }
    
    // ========================================
    // CONVERSÕES: Domain ↔ Entity
    // ========================================
    
    private PortfolioEntity toEntity(Portfolio portfolio) {
        PortfolioEntity entity = new PortfolioEntity();
        
        if (portfolio.getId() != null) {
            entity.setId(portfolio.getId().toLong());
        }
        
        entity.setUserId(portfolio.getUserId().toLong());
        entity.setCreatedAt(portfolio.getCreatedAt());
        entity.setUpdatedAt(portfolio.getUpdatedAt());
        
        return entity;
    }
    
    private PositionEntity toPositionEntity(Position position, Long portfolioId) {
        PositionEntity entity = new PositionEntity();
        
        entity.setPortfolioId(portfolioId);
        entity.setCoinSymbol(position.getCoinSymbol().getValue());
        entity.setQuantity(position.getQuantity().getValue());
        entity.setAveragePrice(position.getAveragePrice().getAmount());
        entity.setTotalInvested(position.getTotalInvested().getAmount());
        
        return entity;
    }
    
    private Portfolio toDomain(PortfolioEntity entity) {
        // Buscar posições
        List<PositionEntity> positionEntities = 
            positionRepository.findByPortfolioId(entity.getId());
        
        Map<CoinSymbol, Position> positions = positionEntities.stream()
            .map(this::toPositionDomain)
            .collect(Collectors.toMap(
                Position::getCoinSymbol,
                pos -> pos
            ));
        
        return Portfolio.reconstitute(
            PortfolioId.of(entity.getId()),
            UserId.of(entity.getUserId()),
            positions,
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
    
    private Position toPositionDomain(PositionEntity entity) {
        return Position.reconstitute(
            CoinSymbol.of(entity.getCoinSymbol()),
            Quantity.of(entity.getQuantity()),
            Money.of(entity.getAveragePrice()),
            Money.of(entity.getTotalInvested())
        );
    }
}

// ========================================
// ENTIDADES JPA (Anêmicas)
// ========================================

@Entity
@Table(name = "portfolios")
@Data
@NoArgsConstructor
class PortfolioEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "user_id", nullable = false)
    private Long userId;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

@Entity
@Table(name = "positions")
@Data
@NoArgsConstructor
class PositionEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "portfolio_id", nullable = false)
    private Long portfolioId;
    
    @Column(name = "coin_symbol", nullable = false)
    private String coinSymbol;
    
    @Column(name = "quantity", nullable = false, precision = 19, scale = 8)
    private BigDecimal quantity;
    
    @Column(name = "average_price", nullable = false, precision = 19, scale = 8)
    private BigDecimal averagePrice;
    
    @Column(name = "total_invested", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalInvested;
}

// ========================================
// SPRING DATA REPOSITORIES
// ========================================

interface PortfolioJpaRepository extends JpaRepository<PortfolioEntity, Long> {
    Optional<PortfolioEntity> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
}

interface PositionJpaRepository extends JpaRepository<PositionEntity, Long> {
    List<PositionEntity> findByPortfolioId(Long portfolioId);
    void deleteByPortfolioId(Long portfolioId);
}