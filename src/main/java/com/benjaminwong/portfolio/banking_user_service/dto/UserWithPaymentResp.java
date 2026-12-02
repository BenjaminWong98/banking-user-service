package com.benjaminwong.portfolio.banking_user_service.dto;

import java.util.List;

public record UserWithPaymentResp(Long id, String name, String email, List<PaymentResp> transactions) {
}
