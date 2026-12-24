package dev.forge.playground.todo;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestOptimisticLockingController {

    @GetMapping("/test-optimistic-locking")
    public void throwOptimisticLockingFailure() {
        throw new ObjectOptimisticLockingFailureException(Todo.class.getName(), 1L);
    }
}
