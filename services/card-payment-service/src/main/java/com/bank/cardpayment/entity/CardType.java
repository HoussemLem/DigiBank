package com.bank.cardpayment.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "card_types")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class CardType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true)
    private String name;

    @NotNull @PositiveOrZero
    private BigDecimal annualFee;

    @NotNull @PositiveOrZero
    private BigDecimal defaultDailyLimit;

    @NotNull @PositiveOrZero
    private BigDecimal defaultMonthlyLimit;
}