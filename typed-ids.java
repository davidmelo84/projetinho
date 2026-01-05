// back/src/main/java/com/crypto/domain/valueobject/UserId.java
package com.crypto.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

/**
 * Value Object tipado para ID de usuário
 * Previne confusão entre diferentes tipos de IDs
 */
public final class UserId {
    
    private final String value;
    
    private UserId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("UserId cannot be null or empty");
        }
        this.value = value.trim();
    }
    
    public static UserId of(String value) {
        return new UserId(value);
    }
    
    public static UserId of(Long id) {
        return new UserId(String.valueOf(id));
    }
    
    public static UserId generate() {
        return new UserId(UUID.randomUUID().toString());
    }
    
    public String getValue() {
        return value;
    }
    
    public Long toLong() {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("UserId is not numeric: " + value);
        }
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserId userId = (UserId) o;
        return value.equals(userId.value);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(value);
    }
    
    @Override
    public String toString() {
        return value;
    }
}

// back/src/main/java/com/crypto/domain/valueobject/PortfolioId.java
package com.crypto.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public final class PortfolioId {
    
    private final String value;
    
    private PortfolioId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("PortfolioId cannot be null or empty");
        }
        this.value = value.trim();
    }
    
    public static PortfolioId of(String value) {
        return new PortfolioId(value);
    }
    
    public static PortfolioId of(Long id) {
        return new PortfolioId(String.valueOf(id));
    }
    
    public static PortfolioId generate() {
        return new PortfolioId(UUID.randomUUID().toString());
    }
    
    public String getValue() {
        return value;
    }
    
    public Long toLong() {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("PortfolioId is not numeric: " + value);
        }
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PortfolioId that = (PortfolioId) o;
        return value.equals(that.value);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(value);
    }
    
    @Override
    public String toString() {
        return value;
    }
}

// back/src/main/java/com/crypto/domain/valueobject/TransactionId.java
package com.crypto.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public final class TransactionId {
    
    private final String value;
    
    private TransactionId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("TransactionId cannot be null or empty");
        }
        this.value = value.trim();
    }
    
    public static TransactionId of(String value) {
        return new TransactionId(value);
    }
    
    public static TransactionId of(Long id) {
        return new TransactionId(String.valueOf(id));
    }
    
    public static TransactionId generate() {
        return new TransactionId(UUID.randomUUID().toString());
    }
    
    public String getValue() {
        return value;
    }
    
    public Long toLong() {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("TransactionId is not numeric: " + value);
        }
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TransactionId that = (TransactionId) o;
        return value.equals(that.value);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(value);
    }
    
    @Override
    public String toString() {
        return value;
    }
}

// back/src/main/java/com/crypto/domain/valueobject/Email.java
package com.crypto.domain.valueobject;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Value Object imutável representando emails
 * Valida formato
 */
public final class Email {
    
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );
    
    private final String value;
    
    private Email(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Email cannot be null or empty");
        }
        
        String normalized = value.trim().toLowerCase();
        
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Invalid email format: " + value);
        }
        
        this.value = normalized;
    }
    
    public static Email of(String value) {
        return new Email(value);
    }
    
    public String getValue() {
        return value;
    }
    
    /**
     * Mascara o email para logs
     * Ex: user@example.com -> u***@example.com
     */
    public String masked() {
        int atIndex = value.indexOf('@');
        if (atIndex <= 1) {
            return value.charAt(0) + "***@" + value.substring(atIndex + 1);
        }
        return value.charAt(0) + "***@" + value.substring(atIndex + 1);
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Email email = (Email) o;
        return value.equals(email.value);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(value);
    }
    
    @Override
    public String toString() {
        return value;
    }
}
