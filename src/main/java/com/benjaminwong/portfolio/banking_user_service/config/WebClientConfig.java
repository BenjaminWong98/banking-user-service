package com.benjaminwong.portfolio.banking_user_service.config;

import io.micrometer.observation.ObservationRegistry;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.client.reactive.ClientHttpRequestDecorator;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

@Slf4j
@Configuration
public class WebClientConfig {

    @Bean
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }

    @Bean
    public WebClient webClient(WebClient.Builder builder, ObservationRegistry registry) {
        return builder
                .observationRegistry(registry)
                .filter(logClientExchange())
                .build();
    }

    private ExchangeFilterFunction logClientExchange() {
        return (request, next) -> {
            // 1. Log Request Body
            ClientRequest observedRequest = ClientRequest.from(request)
                    .body((outputMessage, context) -> {
                        // Intercept the output message to peek at the body being written
                        return request.body().insert(new ClientHttpRequestDecorator(outputMessage) {
                            @Override
                            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                                return super.writeWith(Flux.from(body).doOnNext(buffer -> {
                                    java.nio.ByteBuffer byteBuffer = buffer.asByteBuffer().asReadOnlyBuffer();
                                    byte[] bytes = new byte[byteBuffer.remaining()];
                                    byteBuffer.get(bytes);
                                    log.info("CLIENT REQUEST | {} {} | Body: {}",
                                            request.method(), request.url(), new String(bytes, StandardCharsets.UTF_8));
                                }));
                            }
                        }, context);
                    }).build();

            // 2. Log Response Status and Body
            return next.exchange(observedRequest).map(response -> {
                return response.mutate().body(content -> {
                    return content.doOnNext(dataBuffer -> {
                        java.nio.ByteBuffer byteBuffer = dataBuffer.asByteBuffer().asReadOnlyBuffer();
                        byte[] bytes = new byte[byteBuffer.remaining()];
                        byteBuffer.get(bytes);
                        log.info("CLIENT RESPONSE | Status: {} | Body: {}",
                                response.statusCode(), new String(bytes, StandardCharsets.UTF_8));
                    });
                }).build();
            });
        };
    }
}