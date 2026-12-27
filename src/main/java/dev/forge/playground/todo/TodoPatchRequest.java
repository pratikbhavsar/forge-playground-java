package dev.forge.playground.todo;

import jakarta.validation.constraints.Size;

/** Body of PATCH /todos/{id}. */
public record TodoPatchRequest(
        @NullOrNotBlank
        @Size(max = 200)
        String title,
        Boolean done,
        Priority priority) {

    public TodoPatchRequest(String title, Boolean done) {
        this(title, done, null);
    }
}
