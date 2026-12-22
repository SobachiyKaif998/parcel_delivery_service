package com.example.parceldelivery.config;

import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
public class BusinessOperationLock {
    // Оба модуля используют один монитор. Вложенные вызовы execute допустимы.
    public synchronized <T> T execute(Supplier<T> operation) {
        return operation.get();
    }
}
