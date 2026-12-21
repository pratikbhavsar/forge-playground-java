package dev.forge.playground.todo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /todos and PUT /todos/{id}. */
public record TodoRequest(
        @NotBlank @Size(max = 200) String title,
        Boolean done) {

    public TodoRequest {
        if (done == null) {
            done = false;
        }
    }
}
