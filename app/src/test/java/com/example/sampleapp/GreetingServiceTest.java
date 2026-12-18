package com.example.sampleapp;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GreetingServiceTest {

    private final GreetingService service = new GreetingService();

    @Test
    void greetsByName() {
        assertThat(service.greet("Esha")).isEqualTo("Hello, Esha!");
    }

    @Test
    void trimsName() {
        assertThat(service.greet("  Esha ")).isEqualTo("Hello, Esha!");
    }

    @Test
    void fallsBackToWorld() {
        assertThat(service.greet(null)).isEqualTo("Hello, world!");
        assertThat(service.greet(" ")).isEqualTo("Hello, world!");
    }
}
