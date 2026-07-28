package com.kumaran.expensesettlementsystem.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AddMemberRequest {

    @NotBlank(message = "Email is required")
    private String email;
}