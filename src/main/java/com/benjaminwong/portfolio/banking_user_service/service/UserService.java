package com.benjaminwong.portfolio.banking_user_service.service;

import com.benjaminwong.portfolio.banking_user_service.dto.*;
import com.benjaminwong.portfolio.entity.UserEntity;
import com.benjaminwong.portfolio.banking_user_service.repository.UserRepository;
import com.benjaminwong.portfolio.common.observability.TraceLogs;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository repository;
    private final PaymentClient paymentClient;

    public Flux<UserEntity> getAllUsers() {
        return TraceLogs.info(log, "Fetching all users from database")
                .thenMany(repository.findAll()
                        .doOnComplete(() -> log.info("Successfully fetched all users")));
    }

    public Mono<UserWithPaymentResp> getUserById(Long id) {
        return TraceLogs.info(log, "Fetching user by id: {}", id)
                .then(repository.findById(id)
                        .switchIfEmpty(Mono.defer(() -> {
                            log.warn("User not found with id: {}", id);
                            return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND));
                        }))
                        .flatMap(user -> {
                            log.info("User found: {}, calling Payment Service", user.id());

                            return paymentClient.getPayments(List.of(user.id().toString()))
                                    .flatMap(payments -> TraceLogs.info(log,
                                                    "Payment response received for userId={}", user.id())
                                            .thenReturn(payments))
                                    .flatMap(payments -> TraceLogs.info(log,
                                                    "Mapping user + payment response for userId={}", user.id())
                                            .thenReturn(new UserWithPaymentResp(
                                                    user.id(),
                                                    user.username(),
                                                    user.email(),
                                                    payments.isEmpty() ? List.of() : payments.getFirst().payments())));
                        })
                        .flatMap(response -> TraceLogs.info(log, "Successfully built user-with-payment response")
                                .thenReturn(response)));
    }

    public Mono<List<UserWithPaymentResp>> getUsersWithPayments(int page) {
        int size = 10;
        if (page < 0 || page > Integer.MAX_VALUE / size) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST));
        }
        int offset = page * size;

        return TraceLogs.info(log, "Fetching users with payments, page={}", page)
                .then(repository.findPaginated(offset, size)
                        .collectList()
                        .doOnNext(users -> log.info("Fetched {} users from DB", users.size()))
                        .flatMap(users -> {

                            List<String> userIds = users.stream()
                                    .map(u -> u.id().toString())
                                    .toList();

                            log.info("Calling Payment Service for {} users", userIds.size());

                            if (userIds.isEmpty()) return Mono.just(List.<UserWithPaymentResp>of());
                            return paymentClient.getPayments(userIds)
                                    .flatMap(payments -> TraceLogs.info(log,
                                                    "Payment batch response received, mapping results")
                                            .thenReturn(payments))
                                    .flatMap(payments -> {

                                        Map<String, List<PaymentResp>> paymentMap =
                                                payments.stream()
                                                        .collect(Collectors.toMap(
                                                                PaymentBatchResp::userIds,
                                                                PaymentBatchResp::payments
                                                        ));

                                        return TraceLogs.info(log, "Mapping final response for users")
                                                .thenReturn(users.stream()
                                                        .map(user -> new UserWithPaymentResp(
                                                                user.id(),
                                                                user.username(),
                                                                user.email(),
                                                                paymentMap.getOrDefault(user.id().toString(), List.of())
                                                        ))
                                                        .toList());
                                    });
                        })
                        .flatMap(response -> TraceLogs.info(log, "Successfully built paginated user-payment response")
                                .thenReturn(response)));
    }

    @Transactional
    public Mono<UserEntity> createUser(UserCreateReq req) {
        return TraceLogs.info(log, "Creating new user with email: {}", req.email())
                .then(repository.save(new UserEntity(null, req.name(), null, req.email()))
                        .doOnSuccess(saved -> log.info("User created successfully with id={}", saved.id()))
                        .doOnError(e -> log.error("Failed to create user: {}", e.getMessage())));
    }

    @Transactional
    public Mono<UserEntity> deleteUser(Long id) {
        return TraceLogs.info(log, "Deleting user with id={}", id)
                .then(repository.findById(id)
                        .flatMap(user -> repository.delete(user) // Delete the actual entity
                                .then(Mono.just(user)))          // After delete, return the user
                        .doOnSuccess(user -> {
                            if (user != null) {
                                log.info("User deleted successfully id={}", id);
                            }
                        })
                        .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND))));
    }

    public Mono<String> createUserAndPay(UserPaymentReq req) {
        PaymentReq request = new PaymentReq(req.userId(), req.amount());

        return TraceLogs.info(log, "Creating payment request for userId={} amount={}", req.userId(), req.amount())
                .then(paymentClient.callPayment(request))
                .flatMap(response -> TraceLogs.info(log,
                                "Payment response received: transactionId={}, status={}",
                                response.transactionId(), response.status())
                        .thenReturn("Payment Status: " + response.status()
                                + ", Transaction ID: " + response.transactionId()));
    }
}
