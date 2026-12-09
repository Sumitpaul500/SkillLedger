package com.skilledger.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "credit_accounts")
public class CreditAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    @JsonIgnore
    private User user;

    @Column(name = "available_credits", nullable = false)
    private Integer availableCredits = 0;

    @Column(name = "reserved_credits", nullable = false)
    private Integer reservedCredits = 0;

    @Version
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt = Instant.now();

    public CreditAccount() {}

    public CreditAccount(User user, Integer initialAvailableCredits) {
        this.user = user;
        this.availableCredits = initialAvailableCredits;
        this.reservedCredits = 0;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Integer getAvailableCredits() {
        return availableCredits;
    }

    public void setAvailableCredits(Integer availableCredits) {
        this.availableCredits = availableCredits;
    }

    public Integer getReservedCredits() {
        return reservedCredits;
    }

    public void setReservedCredits(Integer reservedCredits) {
        this.reservedCredits = reservedCredits;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
