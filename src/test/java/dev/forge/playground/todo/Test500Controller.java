package dev.forge.playground.todo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class Test500Controller {

    @GetMapping("/test-500-error")
    public void throwUnhandledError() {
        throw new RuntimeException("Simulated unhandled exception for testing 500 RFC 9457 response");
    }
}
