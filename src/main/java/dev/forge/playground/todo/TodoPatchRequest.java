package dev.forge.playground.todo;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of PATCH /todos/{id}. */
public record TodoPatchRequest(
        @Pattern(regexp = ".*\\S.*")
        @Size(max = 200)
        String title,
        Boolean done) {
}
