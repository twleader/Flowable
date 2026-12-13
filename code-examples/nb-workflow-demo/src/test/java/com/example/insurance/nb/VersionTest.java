package com.example.insurance.nb;

import org.flowable.engine.ProcessEngine;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VersionTest {
    @Test
    void runtimeUsesFlowable8() {
        assertEquals(25, Runtime.version().feature());
        assertEquals("8.0.0", ProcessEngine.class.getPackage().getImplementationVersion());
        assertEquals("4.1.3", SpringBootVersion.getVersion());
    }
}
