package com.kumaran.expensesettlementsystem.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kumaran.expensesettlementsystem.dto.AddExpenseRequest;
import com.kumaran.expensesettlementsystem.dto.ExpenseResponse;
import com.kumaran.expensesettlementsystem.entity.Expense;
import com.kumaran.expensesettlementsystem.entity.ExpenseSplit;
import com.kumaran.expensesettlementsystem.entity.Group;
import com.kumaran.expensesettlementsystem.entity.User;
import com.kumaran.expensesettlementsystem.repository.ExpenseRepository;
import com.kumaran.expensesettlementsystem.repository.ExpenseSplitRepository;
import com.kumaran.expensesettlementsystem.repository.GroupMemberRepository;
import com.kumaran.expensesettlementsystem.repository.GroupRepository;
import com.kumaran.expensesettlementsystem.repository.UserRepository;
import com.kumaran.expensesettlementsystem.security.SecurityUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository expenseSplitRepository;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final SecurityUtil securityUtil;

    public ExpenseResponse addExpense(Long groupId, AddExpenseRequest request) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found"));

        User currentUser = securityUtil.getCurrentUser();

        groupMemberRepository.findByGroupIdAndUserId(groupId, currentUser.getId())
                .orElseThrow(() -> new RuntimeException("You are not a member of this group"));

        validateSplits(groupId, request);

        Expense expense = Expense.builder()
                .group(group)
                .paidBy(currentUser)
                .description(request.getDescription())
                .totalAmount(request.getTotalAmount())
                .build();

        expense = expenseRepository.save(expense);

        List<ExpenseSplit> splits = buildSplits(expense, request);
        expenseSplitRepository.saveAll(splits);

        return toExpenseResponse(expense, splits);
    }

    public List<ExpenseResponse> getGroupExpenses(Long groupId) {
        List<Expense> expenses = expenseRepository.findByGroupId(groupId);

        return expenses.stream()
                .map(e -> toExpenseResponse(e, expenseSplitRepository.findByExpenseId(e.getId())))
                .collect(Collectors.toList());
    }

    @Transactional
    public void deleteExpense(Long groupId, Long expenseId) {
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new RuntimeException("Expense not found"));

        if (!expense.getGroup().getId().equals(groupId)) {
            throw new RuntimeException("Expense does not belong to this group");
        }

        User currentUser = securityUtil.getCurrentUser();
        Group group = expense.getGroup();

        requirePayerOrOwner(expense, group, currentUser);

        expenseSplitRepository.deleteByExpenseId(expenseId);
        expenseRepository.delete(expense);
    }

    @Transactional
    public ExpenseResponse updateExpense(Long groupId, Long expenseId, AddExpenseRequest request) {
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new RuntimeException("Expense not found"));

        if (!expense.getGroup().getId().equals(groupId)) {
            throw new RuntimeException("Expense does not belong to this group");
        }

        User currentUser = securityUtil.getCurrentUser();
        Group group = expense.getGroup();

        requirePayerOrOwner(expense, group, currentUser);

        validateSplits(groupId, request);

        expense.setDescription(request.getDescription());
        expense.setTotalAmount(request.getTotalAmount());
        expense = expenseRepository.save(expense);

        expenseSplitRepository.deleteByExpenseId(expenseId);

        List<ExpenseSplit> splits = buildSplits(expense, request);
        expenseSplitRepository.saveAll(splits);

        return toExpenseResponse(expense, splits);
    }

    private void requirePayerOrOwner(Expense expense, Group group, User currentUser) {
        boolean isPayer = expense.getPaidBy().getId().equals(currentUser.getId());
        boolean isOwner = group.getOwner().getId().equals(currentUser.getId());

        if (!isPayer && !isOwner) {
            throw new RuntimeException("Only the payer or group owner can modify this expense");
        }
    }

    private void validateSplits(Long groupId, AddExpenseRequest request) {
        BigDecimal splitSum = request.getSplits().stream()
                .map(AddExpenseRequest.SplitItem::getShareAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (splitSum.compareTo(request.getTotalAmount()) != 0) {
            throw new RuntimeException(
                    "Split amounts (" + splitSum + ") must add up to the total amount (" + request.getTotalAmount() + ")"
            );
        }

        for (AddExpenseRequest.SplitItem item : request.getSplits()) {
            groupMemberRepository.findByGroupIdAndUserId(groupId, item.getUserId())
                    .orElseThrow(() -> new RuntimeException(
                            "User id " + item.getUserId() + " is not a member of this group"));
        }
    }

    private List<ExpenseSplit> buildSplits(Expense expense, AddExpenseRequest request) {
        return request.getSplits().stream()
                .map(item -> {
                    User splitUser = userRepository.findById(item.getUserId())
                            .orElseThrow(() -> new RuntimeException("User not found"));

                    return ExpenseSplit.builder()
                            .expense(expense)
                            .user(splitUser)
                            .shareAmount(item.getShareAmount())
                            .build();
                })
                .collect(Collectors.toList());
    }

    private ExpenseResponse toExpenseResponse(Expense expense, List<ExpenseSplit> splits) {
        List<ExpenseResponse.SplitResponse> splitResponses = splits.stream()
                .map(s -> new ExpenseResponse.SplitResponse(
                        s.getUser().getId(),
                        s.getUser().getName(),
                        s.getShareAmount()
                ))
                .collect(Collectors.toList());

        return new ExpenseResponse(
                expense.getId(),
                expense.getDescription(),
                expense.getTotalAmount(),
                expense.getPaidBy().getId(),
                expense.getPaidBy().getName(),
                expense.getCreatedAt(),
                splitResponses
        );
    }
}