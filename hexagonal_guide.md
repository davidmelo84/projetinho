# 🏗️ Guia de Refatoração - Arquitetura Hexagonal

## 📋 Índice
- [Visão Geral](#visão-geral)
- [Estrutura Implementada](#estrutura-implementada)
- [Como Usar](#como-usar)
- [Próximos Passos](#próximos-passos)
- [Benefícios](#benefícios)

---

## 🎯 Visão Geral

Esta refatoração transforma o módulo de **Portfolio** para seguir a **Arquitetura Hexagonal** (Ports & Adapters).

### O que foi feito até agora:

✅ **Domain Layer** (camada interna - regras de negócio)
- Value Objects (Money, Percentage, Quantity, CoinSymbol)
- Typed IDs (UserId, PortfolioId, TransactionId, Email)
- Entidade Position (imutável)
- Agregado Portfolio (com lógica de negócio)

✅ **Ports** (interfaces que definem contratos)
- **Input Ports** (Use Cases): BuyAssetUseCase, SellAssetUseCase, GetPortfolioUseCase
- **Output Ports**: PortfolioRepository, TransactionRepository, CryptoPriceProvider

✅ **Application Layer** (orquestração)
- Implementações dos Use Cases

✅ **Adapters** (camada externa - infraestrutura)
- PortfolioJpaAdapter (persistência)
- TransactionJpaAdapter (persistência)
- CoinGeckoPriceAdapter (API externa)
- PortfolioControllerV2 (REST API)

✅ **Database Migration**
- Script SQL para criar novas tabelas

---

## 📁 Estrutura Implementada

```
back/src/main/java/com/crypto/
│
├── 📦 domain/                          # ❤️ DOMÍNIO (núcleo)
│   ├── model/
│   │   └── portfolio/
│   │       ├── Portfolio.java          # Agregado raiz
│   │       └── Position.java           # Entidade
│   │
│   ├── valueobject/                    # Value Objects
│   │   ├── Money.java
│   │   ├── Percentage.java
│   │   ├── Quantity.java
│   │   ├── CoinSymbol.java
│   │   ├── UserId.java
│   │   ├── PortfolioId.java
│   │   ├── TransactionId.java
│   │   └── Email.java
│   │
│   └── port/                           # 🔌 PORTAS
│       ├── in/                         # Entrada (Use Cases)
│       │   ├── BuyAssetUseCase.java
│       │   ├── SellAssetUseCase.java
│       │   ├── GetPortfolioUseCase.java
│       │   └── GetTransactionHistoryUseCase.java
│       │
│       └── out/                        # Saída (Repositórios)
│           ├── PortfolioRepository.java
│           ├── TransactionRepository.java
│           ├── CryptoPriceProvider.java
│           └── UserRepository.java
│
├── 📦 application/                      # 🎯 APLICAÇÃO
│   └── usecase/
│       ├── BuyAssetUseCaseImpl.java
│       ├── SellAssetUseCaseImpl.java
│       ├── GetPortfolioUseCaseImpl.java
│       └── GetTransactionHistoryUseCaseImpl.java
│
├── 📦 adapter/                          # 🔧 ADAPTADORES
│   ├── in/                             # Entrada (Controllers)
│   │   └── rest/
│   │       └── PortfolioControllerV2.java
│   │
│   └── out/                            # Saída (Persistência, APIs)
│       ├── persistence/
│       │   ├── PortfolioJpaAdapter.java
│       │   ├── TransactionJpaAdapter.java
│       │   ├── PortfolioEntity.java
│       │   ├── PositionEntity.java
│       │   └── TransactionEntity.java
│       │
│       └── crypto/
│           └── CoinGeckoPriceAdapter.java
```

---

## 🚀 Como Usar

### 1️⃣ Aplicar a Migration

Execute a migration para criar as novas tabelas:

```bash
./mvnw flyway:migrate
```

Isso criará as tabelas `portfolios` e `positions`.

### 2️⃣ Usar a Nova API

O novo controller está disponível em `/api/v2/portfolio`:

#### Obter Portfolio
```bash
GET /api/v2/portfolio
Authorization: Bearer {token}
```

Resposta:
```json
{
  "portfolioId": "abc123",
  "userId": "user1",
  "positions": [
    {
      "coinSymbol": "BTC",
      "quantity": 0.5,
      "averagePrice": 45000.00,
      "currentPrice": 50000.00,
      "profitLoss": 2500.00,
      "profitLossPercentage": 11.11
    }
  ],
  "totalInvested": 22500.00,
  "totalCurrentValue": 25000.00,
  "totalProfitLoss": 2500.00
}
```

#### Comprar Ativo
```bash
POST /api/v2/portfolio/buy
Authorization: Bearer {token}
Content-Type: application/json

{
  "coinSymbol": "BTC",
  "coinName": "Bitcoin",
  "quantity": 0.1,
  "pricePerUnit": 50000.00,
  "notes": "Compra inicial"
}
```

#### Vender Ativo
```bash
POST /api/v2/portfolio/sell
Authorization: Bearer {token}
Content-Type: application/json

{
  "coinSymbol": "BTC",
  "coinName": "Bitcoin",
  "quantity": 0.05,
  "pricePerUnit": 52000.00,
  "notes": "Realização parcial"
}
```

### 3️⃣ Convivência com Sistema Antigo

O sistema antigo (`/api/portfolio`) continua funcionando. O novo sistema está em `/api/v2/portfolio`.

**Migração gradual recomendada:**
1. ✅ Usar `/api/v2` em novas features
2. 🔄 Migrar endpoints antigos gradualmente
3. ❌ Deprecar `/api/v1` após testes completos

---

## 📋 Próximos Passos

### 🔴 Alta Prioridade

1. **Testes Unitários**
   ```bash
   # Criar testes para:
   - Portfolio.java (regras de negócio)
   - Position.java (cálculos)
   - Value Objects (validações)
   - Use Cases (orquestração)
   ```

2. **Testes de Integração**
   ```bash
   # Testar:
   - PortfolioJpaAdapter
   - TransactionJpaAdapter
   - PortfolioControllerV2 (end-to-end)
   ```

3. **Implementar Outros Agregados**
   - `AlertRule` → AlertRuleAggregate
   - `TradingBot` → TradingBotAggregate

### 🟡 Média Prioridade

4. **Domain Events**
   ```java
   // Eventos de domínio:
   - AssetPurchased
   - AssetSold
   - PositionClosed
   ```

5. **Validators**
   ```java
   // Validações mais ricas no domínio:
   - MoneyValidator
   - QuantityValidator
   - CoinSymbolValidator
   ```

6. **Queries Otimizadas**
   - Implementar CQRS para consultas pesadas
   - Usar projeções específicas

### 🟢 Baixa Prioridade

7. **Documentação Completa**
   - Diagramas de arquitetura
   - ADRs (Architecture Decision Records)

8. **Monitoramento**
   - Métricas de domínio
   - Logs estruturados

---

## ✨ Benefícios da Arquitetura Hexagonal

### 1. **Independência de Frameworks**
- O domínio não conhece JPA, Spring ou HTTP
- Pode trocar PostgreSQL por MongoDB sem alterar regras de negócio

### 2. **Testabilidade**
```java
// Testar domínio puro (SEM mocks)
@Test
void shouldCalculateProfitLossCorrectly() {
    Portfolio portfolio = Portfolio.create(UserId.of("user1"));
    
    portfolio.buyAsset(
        CoinSymbol.of("BTC"),
        Quantity.of("0.5"),
        Money.of("45000")
    );
    
    Money profitLoss = portfolio.sellAsset(
        CoinSymbol.of("BTC"),
        Quantity.of("0.5"),
        Money.of("50000")
    );
    
    assertThat(profitLoss).isEqualTo(Money.of("2500"));
}
```

### 3. **Expressividade**
```java
// Antes (anêmico)
BigDecimal total = quantity.multiply(price);

// Depois (rico)
Money totalInvested = pricePerUnit.multiply(quantity.getValue());
```

### 4. **Segurança de Tipos**
```java
// Antes (String perigoso)
String userId = "123";

// Depois (tipo específico)
UserId userId = UserId.of("123");
```

### 5. **Manutenibilidade**
- Regras de negócio centralizadas no domínio
- Mudanças isoladas em cada camada
- Código autodocumentado

---

## 🎓 Conceitos-Chave

### Agregado
- **Portfolio** é o agregado raiz
- **Position** é entidade interna
- Sempre acesse Position através de Portfolio

### Value Objects
- Imutáveis
- Definidos por seus valores (não têm ID)
- Podem ter comportamento (Money.add(), Percentage.calculate())

### Ports & Adapters
- **Port**: Interface (contrato)
- **Adapter**: Implementação (tecnologia específica)

### Use Cases
- Orquestram o fluxo
- **NÃO têm lógica de negócio**
- Delegam para o domínio

---

## 🤔 FAQ

**P: Posso usar a API antiga ainda?**  
R: Sim! `/api/portfolio` continua funcionando. Migre gradualmente.

**P: Como testo o domínio?**  
R: Testes unitários puros, sem Spring, sem mocks.

**P: E se precisar de transação?**  
R: Use `@Transactional` no Use Case (Application Layer).

**P: Value Objects podem ter métodos?**  
R: Sim! `Money.add()`, `Percentage.calculate()`, etc.

**P: Posso ter JPA no domínio?**  
R: **NÃO**. Use entidades JPA apenas nos adapters.

---

## 📚 Referências

- [Hexagonal Architecture (Alistair Cockburn)](https://alistair.cockburn.us/hexagonal-architecture/)
- [Domain-Driven Design (Eric Evans)](https://www.domainlanguage.com/ddd/)
- [Clean Architecture (Robert C. Martin)](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)

---

**✅ Refatoração em andamento** | Última atualização: Janeiro 2026