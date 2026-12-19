package com.example.order_checkout.dto;

import jakarta.validation.constraints.*;

public record CreateOrderRequest(
        @NotBlank String productId,
        @NotBlank String merchantId,
        @NotNull @Min(1) @Max(10) Integer quantity,
        @NotBlank @Email String customerEmail,
        @NotBlank String customerName,
        @NotBlank @Pattern(regexp = "^\\+?[0-9]{10,15}$") String customerPhone,
        @NotBlank String shipLine1,
        String shipLine2,
        @NotBlank String shipCity,
        @NotBlank String shipState,
        @NotBlank @Pattern(regexp = "^[0-9]{6}$") String shipPincode
) {}
