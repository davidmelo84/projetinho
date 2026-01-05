-- back/src/main/resources/db/migration/V18__create_hexagonal_tables.sql
-- ============================================
-- MIGRAÇÃO PARA ARQUITETURA HEXAGONAL
-- Cria novas tabelas separando Portfolio de Positions
-- ============================================

-- 1️⃣ CRIAR TABELA PORTFOLIOS (agregado raiz)
CREATE TABLE IF NOT EXISTS portfolios (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_portfolios_user FOREIGN KEY (user_id) 
        REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uk_portfolios_user UNIQUE (user_id)
);

-- 2️⃣ CRIAR TABELA POSITIONS (entidade dentro do agregado)
CREATE TABLE IF NOT EXISTS positions (
    id BIGSERIAL PRIMARY KEY,
    portfolio_id BIGINT NOT NULL,
    coin_symbol VARCHAR(10) NOT NULL,
    quantity NUMERIC(19, 8) NOT NULL DEFAULT 0,
    average_price NUMERIC(19, 8) NOT NULL DEFAULT 0,
    total_invested NUMERIC(19, 2) NOT NULL DEFAULT 0,
    
    CONSTRAINT fk_positions_portfolio FOREIGN KEY (portfolio_id) 
        REFERENCES portfolios(id) ON DELETE CASCADE,
    CONSTRAINT uk_positions_portfolio_coin UNIQUE (portfolio_id, coin_symbol),
    CONSTRAINT chk_positions_quantity_positive CHECK (quantity >= 0)
);

-- 3️⃣ MIGRAR DADOS EXISTENTES (se tabela 'portfolio' antiga existir)
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.tables 
        WHERE table_name = 'portfolio'
    ) THEN
        -- Migrar portfolios únicos por usuário
        INSERT INTO portfolios (user_id, created_at, updated_at)
        SELECT DISTINCT 
            user_id,
            MIN(created_at) as created_at,
            MAX(updated_at) as updated_at
        FROM portfolio
        GROUP BY user_id
        ON CONFLICT (user_id) DO NOTHING;
        
        -- Migrar posições
        INSERT INTO positions (
            portfolio_id, 
            coin_symbol, 
            quantity, 
            average_price, 
            total_invested
        )
        SELECT 
            p_new.id,
            p_old.coin_symbol,
            p_old.quantity,
            p_old.average_buy_price,
            p_old.total_invested
        FROM portfolio p_old
        INNER JOIN portfolios p_new ON p_old.user_id = p_new.user_id
        WHERE p_old.quantity > 0
        ON CONFLICT (portfolio_id, coin_symbol) DO NOTHING;
        
        RAISE NOTICE '✅ Dados migrados da tabela antiga "portfolio"';
    ELSE
        RAISE NOTICE 'ℹ️  Tabela antiga "portfolio" não existe - skip migration';
    END IF;
END $$;

-- 4️⃣ CRIAR ÍNDICES PARA PERFORMANCE
CREATE INDEX IF NOT EXISTS idx_portfolios_user_id 
    ON portfolios(user_id);

CREATE INDEX IF NOT EXISTS idx_positions_portfolio_id 
    ON positions(portfolio_id);

CREATE INDEX IF NOT EXISTS idx_positions_coin_symbol 
    ON positions(coin_symbol);

CREATE INDEX IF NOT EXISTS idx_positions_portfolio_coin 
    ON positions(portfolio_id, coin_symbol);

-- 5️⃣ ATUALIZAR TABELA TRANSACTIONS (se necessário)
-- Garantir que existe coluna portfolio_id
ALTER TABLE transactions 
    ADD COLUMN IF NOT EXISTS portfolio_id BIGINT;

-- Tentar popular portfolio_id baseado em user_id
UPDATE transactions t
SET portfolio_id = p.id
FROM portfolios p
WHERE t.user_id = p.user_id
  AND t.portfolio_id IS NULL;

-- 6️⃣ COMENTÁRIOS PARA DOCUMENTAÇÃO
COMMENT ON TABLE portfolios IS 
    'Agregado raiz - Portfolio do usuário (Hexagonal Architecture)';

COMMENT ON TABLE positions IS 
    'Entidade - Posições em criptomoedas (parte do agregado Portfolio)';

COMMENT ON COLUMN positions.quantity IS 
    'Quantidade total da moeda (em unidades da cripto)';

COMMENT ON COLUMN positions.average_price IS 
    'Preço médio de compra (calculado automaticamente)';

COMMENT ON COLUMN positions.total_invested IS 
    'Valor total investido nesta posição (em USD)';

-- 7️⃣ LOG DE SUCESSO
DO $$
BEGIN
    RAISE NOTICE '━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━';
    RAISE NOTICE '✅ Migration V18 concluída - Arquitetura Hexagonal';
    RAISE NOTICE '   📊 Tabelas criadas: portfolios, positions';
    RAISE NOTICE '   📈 Índices otimizados criados';
    RAISE NOTICE '   ✨ Dados migrados (se aplicável)';
    RAISE NOTICE '━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━';
END $$;