package dev.forge.playground.todo;

import java.util.List;

public record PagedTodoResponse(
        int page,
        int size,
        long totalElements,
        int totalPages,
        List<TodoResponse> items
) {
}
