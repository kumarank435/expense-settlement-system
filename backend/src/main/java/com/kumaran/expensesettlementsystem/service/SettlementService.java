package com.kumaran.expensesettlementsystem.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.kumaran.expensesettlementsystem.dto.BalanceResponse;
import com.kumaran.expensesettlementsystem.dto.SettlementResponse;
import com.kumaran.expensesettlementsystem.entity.Expense;
import com.kumaran.expensesettlementsystem.entity.ExpenseSplit;
import com.kumaran.expensesettlementsystem.entity.User;
import com.kumaran.expensesettlementsystem.repository.ExpenseRepository;
import com.kumaran.expensesettlementsystem.repository.ExpenseSplitRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SettlementService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository expenseSplitRepository;

    public List<BalanceResponse> calculateBalances(Long groupId) {
        Map<User, BigDecimal> netBalance = computeNetBalances(groupId);

        return netBalance.entrySet().stream()
                .map(e -> new BalanceResponse(e.getKey().getId(), e.getKey().getName(), e.getValue()))
                .sorted((a, b) -> b.getNetBalance().compareTo(a.getNetBalance()))
                .collect(Collectors.toList());
    }

    public List<SettlementResponse> calculateSettlement(Long groupId) {
        Map<User, BigDecimal> netBalance = computeNetBalances(groupId);

        PriorityQueue<Map.Entry<User, BigDecimal>> creditors =
                new PriorityQueue<>((a, b) -> b.getValue().compareTo(a.getValue()));
        PriorityQueue<Map.Entry<User, BigDecimal>> debtors =
                new PriorityQueue<>((a, b) -> a.getValue().compareTo(b.getValue()));

        for (Map.Entry<User, BigDecimal> entry : netBalance.entrySet()) {
            if (entry.getValue().compareTo(BigDecimal.ZERO) > 0) {
                creditors.add(entry);
            } else if (entry.getValue().compareTo(BigDecimal.ZERO) < 0) {
                debtors.add(entry);
            }
        }

        List<SettlementResponse> settlements = new ArrayList<>();

        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Map.Entry<User, BigDecimal> creditor = creditors.poll();
            Map.Entry<User, BigDecimal> debtor = debtors.poll();

            BigDecimal creditAmount = creditor.getValue();
            BigDecimal debtAmount = debtor.getValue().abs();

            BigDecimal settledAmount = creditAmount.min(debtAmount);

            settlements.add(new SettlementResponse(
                    debtor.getKey().getId(),
                    debtor.getKey().getName(),
                    creditor.getKey().getId(),
                    creditor.getKey().getName(),
                    settledAmount
            ));

            BigDecimal remainingCredit = creditAmount.subtract(settledAmount);
            BigDecimal remainingDebt = debtAmount.subtract(settledAmount);

            if (remainingCredit.compareTo(BigDecimal.ZERO) > 0) {
                creditors.add(Map.entry(creditor.getKey(), remainingCredit));
            }
            if (remainingDebt.compareTo(BigDecimal.ZERO) > 0) {
                debtors.add(Map.entry(debtor.getKey(), remainingDebt.negate()));
            }
        }

        return settlements;
    }

    private Map<User, BigDecimal> computeNetBalances(Long groupId) {
        List<Expense> expenses = expenseRepository.findByGroupId(groupId);

        Map<User, BigDecimal> netBalance = new HashMap<>();

        for (Expense expense : expenses) {
            User payer = expense.getPaidBy();
            netBalance.merge(payer, expense.getTotalAmount(), BigDecimal::add);

            List<ExpenseSplit> splits = expenseSplitRepository.findByExpenseId(expense.getId());
            for (ExpenseSplit split : splits) {
                netBalance.merge(split.getUser(), split.getShareAmount().negate(), BigDecimal::add);
            }
        }

        return netBalance;
    }
}