package com.kumaran.expensesettlementsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kumaran.expensesettlementsystem.entity.Group;

public interface GroupRepository extends JpaRepository<Group, Long> {
}