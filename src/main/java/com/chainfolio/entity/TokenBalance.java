package com.chainfolio.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "token_balance")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
@ToString(exclude = "snapshot")
public class TokenBalance {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "snapshot_id", nullable = false)
    private PortfolioSnapshot snapshot;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Column(nullable = false, length = 42)
    private String contract;

    @Column(nullable = false, precision = 38, scale = 18)
    private BigDecimal balance;

    @Column(name = "price_usd", precision = 20, scale = 6)
    private BigDecimal priceUsd;

    @Column(name = "value_usd", precision = 20, scale = 6)
    private BigDecimal valueUsd;
}
