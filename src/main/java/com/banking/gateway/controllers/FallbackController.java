package com.banking.gateway.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @RequestMapping("/example")
    public Mono<ResponseEntity<Map<String, Object>>> exampleFallback(final ServerHttpRequest request) {
        //TODO: create a record to normalize the response
        return Mono.just(ResponseEntity.status(503).body(Map.of(
                "service", "example-service",
                "message", "Example service temporarily unavailable",
                "path", request.getPath().value(),
                "timestamp", Instant.now().toString()
        )));
    }
}
