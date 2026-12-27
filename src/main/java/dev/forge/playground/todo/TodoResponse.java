package dev.forge.playground.todo;

/** What the API returns for a to-do. Keeps the JPA entity out of the HTTP contract. */
public record TodoResponse(Long id, String title, boolean done, Priority priority) {

    static TodoResponse from(Todo todo) {
        return new TodoResponse(todo.getId(), todo.getTitle(), todo.isDone(), todo.getPriority());
    }
}
