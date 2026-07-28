package com.kumaran.expensesettlementsystem.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class AddExpenseRequest {

    @NotBlank(message = "Description is required")
    private String description;

    @NotNull(message = "Total amount is required")
    @Positive(message = "Total amount must be positive")
    private BigDecimal totalAmount;

    @NotEmpty(message = "At least one split is required")
    @Valid
    private List<SplitItem> splits;

    @Data
    public static class SplitItem {

        @NotNull(message = "User id is required")
        private Long userId;

        @NotNull(message = "Share amount is required")
        @Positive(message = "Share amount must be positive")
        private BigDecimal shareAmount;
    }
}