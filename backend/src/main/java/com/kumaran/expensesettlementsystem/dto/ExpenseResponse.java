package com.kumaran.expensesettlementsystem.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseResponse {

    private Long id;
    private String description;
    private BigDecimal totalAmount;
    private Long paidByUserId;
    private String paidByName;
    private LocalDateTime createdAt;
    private List<SplitResponse> splits;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SplitResponse {
        private Long userId;
        private String userName;
        private BigDecimal shareAmount;
    }
}