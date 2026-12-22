package com.example.parceldelivery.service;

import java.util.concurrent.Callable;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/** Defer each blocking JPA call until subscription and isolate it from Reactor timer threads. */
final class DbReads {
    private DbReads() {}

    static <T> Mono<T> run(Callable<T> read) {
        return Mono.fromCallable(read).subscribeOn(Schedulers.boundedElastic());
    }
}
