package com.benjaminwong.portfolio.banking_user_service.service;

import com.benjaminwong.portfolio.banking_user_service.dto.PaymentBatchReq;
import com.benjaminwong.portfolio.banking_user_service.dto.PaymentBatchResp;
import com.benjaminwong.portfolio.banking_user_service.dto.PaymentReq;
import com.benjaminwong.portfolio.banking_user_service.dto.PaymentResp;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentClient {

    private final WebClient webClient;

    public Mono<PaymentResp> callPayment(PaymentReq request) {

        return webClient.post()
                .uri("http://localhost:8080/transaction") // Payment Service URL
                .bodyValue(request)
                .retrieve()
                .bodyToMono(PaymentResp.class);
    }

    public Mono<List<PaymentBatchResp>> getPayments(List<String> userIds) {

        return webClient.post()
                .uri("http://localhost:8080/transaction/by-users")
                .bodyValue(new PaymentBatchReq(userIds))
                .retrieve()
                .bodyToFlux(PaymentBatchResp.class)
                .collectList();
    }
}
