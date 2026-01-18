package com.banking.gateway.filters;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class LoggingGlobalFilter implements GlobalFilter, Ordered {
    private static final Logger log = LoggerFactory.getLogger(LoggingGlobalFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        Instant start = Instant.now();

        String method = exchange.getRequest().getMethod().name();
        String path = exchange.getRequest().getURI().getPath();
        String query = Optional.ofNullable(exchange.getRequest().getURI().getQuery()).orElse("");
        String client = Optional.ofNullable(exchange.getRequest().getRemoteAddress())
                .map(Object::toString).orElse("unknown");

        log.info("[GATEWAY-IN] {} {}?{} from={} headers={} ",
                method, path, query, client, exchange.getRequest().getHeaders().toSingleValueMap());

        // route and resolved target URL (might be present after route resolution)
        Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
        Object reqUrls = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);

        if (route != null) {
            log.debug("[GATEWAY] matched route id={} uri={}", route.getId(), route.getUri());
        }
        if (reqUrls != null) {
            log.debug("[GATEWAY] resolved target urls={}", reqUrls);
        }

        return chain.filter(exchange)
                .doOnError(ex -> {
                    log.error(
                            "[GATEWAY-ERROR] {} {} err={}",
                            method,
                            path,
                            ex.getMessage(),
                            ex
                    );
                })
                .doFinally(signalType -> {
                    Instant end = Instant.now();
                    long ms = Duration.between(start, end).toMillis();

                    Integer status = exchange.getResponse().getStatusCode() != null
                            ? exchange.getResponse().getStatusCode().value()
                            : null;

                    @SuppressWarnings("unchecked")
                    List<URI> urls =
                            exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);

                    String target =
                            (urls != null && !urls.isEmpty()) ? urls.get(0).toString() : "n/a";

                    log.info(
                            "[GATEWAY-OUT] {} {} -> target={} status={} timeMs={} signal={}",
                            method,
                            path,
                            target,
                            status,
                            ms,
                            signalType
                    );
                });
    }

    @Override
    public int getOrder() {
        // run early but after things that populate route attributes (DEFAULT_ORDER is -1)
        return -50;
    }
}
