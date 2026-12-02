package com.benjaminwong.portfolio.banking_user_service.controller;

import com.benjaminwong.portfolio.banking_user_service.dto.UserCreateReq;
import com.benjaminwong.portfolio.banking_user_service.dto.UserPaymentReq;
import com.benjaminwong.portfolio.banking_user_service.dto.UserWithPaymentResp;
import com.benjaminwong.portfolio.banking_user_service.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService service;

    @GetMapping
    public Flux<User> getAll() {
        return service.getAllUsers();
    }

    @GetMapping("{id}")
    public Mono<UserWithPaymentResp> getById(@PathVariable Long id) {
        return service.getUserById(id);
    }

    @GetMapping("details")
    public Mono<List<UserWithPaymentResp>> getUsers(@RequestParam int page) {
        return service.getUsersWithPayments(page);
    }

    @PostMapping("create")
    public Mono<User> create(@RequestBody UserCreateReq req) {
        return service.createUser(req);
    }

    @DeleteMapping("{id}")
    public Mono<User> delete(@PathVariable Long id) {
        return service.deleteUser(id);
    }

    @PostMapping("/pay")
    public Mono<String> pay(@RequestBody UserPaymentReq req) {
        return service.createUserAndPay(req);
    }
}
