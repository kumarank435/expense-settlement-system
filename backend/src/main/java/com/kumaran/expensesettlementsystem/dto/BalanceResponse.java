package com.kumaran.expensesettlementsystem.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BalanceResponse {

    private Long userId;
    private String userName;
    private BigDecimal netBalance;
}