package com.benjaminwong.portfolio.banking_user_service.service;

import com.benjaminwong.portfolio.banking_user_service.dto.PaymentBatchReq;
import com.benjaminwong.portfolio.banking_user_service.dto.PaymentBatchResp;
import com.benjaminwong.portfolio.banking_user_service.dto.PaymentReq;
import com.benjaminwong.portfolio.banking_user_service.dto.PaymentResp;
import com.benjaminwong.portfolio.common.core.base.ApiResponse;
import com.benjaminwong.portfolio.common.core.base.ServiceId;
import com.benjaminwong.portfolio.common.core.exception.ExternalServiceException;
import com.benjaminwong.portfolio.common.resilience.ResiliencePolicies;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Component
public class PaymentClient {

    private static final ServiceId TARGET = ServiceId.PAYMENT_SERVICE;
    private static final ParameterizedTypeReference<ApiResponse<PaymentResp>> PAYMENT = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<ApiResponse<List<PaymentBatchResp>>> HISTORY = new ParameterizedTypeReference<>() {};
    private final WebClient webClient;
    private final ResiliencePolicies resilience;

    public PaymentClient(WebClient.Builder builder, ResiliencePolicies resilience,
                         @Value("${banking.clients.payment-service.base-url}") String baseUrl) {
        this.webClient = builder.baseUrl(baseUrl).build();
        this.resilience = resilience;
    }

    public Mono<PaymentResp> callPayment(PaymentReq request) {

        return resilience.execute(TARGET.getValue(), () -> post("/", request, PAYMENT))
                .onErrorMap(CallNotPermittedException.class, error -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, null, error))
                .doOnError(error -> log.warn("Payment write failed: target={}, error={}", TARGET.getValue(), error.getClass().getSimpleName()));
    }

    public Mono<List<PaymentBatchResp>> getPayments(List<String> userIds) {

        return resilience.executeIdempotent(TARGET.getValue(), () -> post("/by-users", new PaymentBatchReq(userIds), HISTORY),
                        error -> error instanceof WebClientRequestException
                                || error instanceof WebClientResponseException response && response.getStatusCode().is5xxServerError())
                .onErrorMap(CallNotPermittedException.class, error -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, null, error))
                .doOnError(error -> log.warn("Payment history lookup failed: target={}, error={}", TARGET.getValue(), error.getClass().getSimpleName()));
    }

    private <T> Mono<T> post(String path, Object request, ParameterizedTypeReference<ApiResponse<T>> type) {
        return webClient.post().uri(path).bodyValue(request)
                .retrieve()
                .bodyToMono(type)
                .flatMap(response -> Mono.justOrEmpty(response.data()))
                .switchIfEmpty(Mono.error(new ExternalServiceException(TARGET, "HTTP-502", "Missing payment response data")));
    }
}
