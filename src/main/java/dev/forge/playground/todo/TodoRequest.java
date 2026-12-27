package dev.forge.playground.todo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /todos and PUT /todos/{id}. */
public record TodoRequest(
        @NotBlank @Size(max = 200) String title,
        Boolean done,
        Priority priority) {

    public TodoRequest {
        if (done == null) {
            done = false;
        }
        if (priority == null) {
            priority = Priority.MEDIUM;
        }
    }

    public TodoRequest(String title, Boolean done) {
        this(title, done, Priority.MEDIUM);
    }
}
