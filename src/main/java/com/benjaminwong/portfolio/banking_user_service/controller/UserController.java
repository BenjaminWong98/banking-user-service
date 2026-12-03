package com.benjaminwong.portfolio.banking_user_service.controller;

import com.benjaminwong.portfolio.banking_user_service.dto.UserCreateReq;
import com.benjaminwong.portfolio.banking_user_service.dto.UserPaymentReq;
import com.benjaminwong.portfolio.banking_user_service.dto.UserWithPaymentResp;
import com.benjaminwong.portfolio.banking_user_service.dto.UserView;
import com.benjaminwong.portfolio.banking_user_service.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService service;

    @GetMapping
    public Mono<List<UserView>> getAll() {
        return service.getAllUsers().map(UserView::from).collectList();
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
    public Mono<UserView> create(@RequestBody UserCreateReq req) {
        return service.createUser(req).map(UserView::from);
    }

    @DeleteMapping("{id}")
    public Mono<UserView> delete(@PathVariable Long id) {
        return service.deleteUser(id).map(UserView::from);
    }

    @PostMapping("/pay")
    public Mono<String> pay(@RequestBody UserPaymentReq req) {
        return service.createUserAndPay(req);
    }
}
