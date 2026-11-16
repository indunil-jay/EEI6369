package eei6369.service;

import eei6369.dto.CreateTodoRequest;
import eei6369.dto.TodoResponse;
import eei6369.dto.UpdateTodoRequest;
import eei6369.exception.ResourceNotFoundException;
import eei6369.model.Todo;
import eei6369.model.User;
import eei6369.repository.TodoRepository;
import eei6369.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TodoService {

    private final TodoRepository todoRepository;
    private final UserRepository userRepository;

    public TodoService(TodoRepository todoRepository, UserRepository userRepository) {
        this.todoRepository = todoRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public TodoResponse createTodo(CreateTodoRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + request.getUserId()));

        Todo todo = new Todo(
                request.getTitle(),
                request.getDescription(),
                false,
                user
        );

        Todo savedTodo = todoRepository.save(todo);
        return mapToResponse(savedTodo);
    }

    @Transactional(readOnly = true)
    public java.util.List<TodoResponse> getTodos(Long userId, Boolean completed) {
        java.util.List<Todo> todos;

        if (userId != null && completed != null) {
            todos = todoRepository.findByUserIdAndCompleted(userId, completed);
        } else if (userId != null) {
            todos = todoRepository.findByUserId(userId);
        } else if (completed != null) {
            todos = todoRepository.findByCompleted(completed);
        } else {
            todos = todoRepository.findAll();
        }

        return todos.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TodoResponse getTodoById(Long id) {
        return todoRepository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Todo not found with id: " + id));
    }

    @Transactional
    public TodoResponse updateTodo(Long id, UpdateTodoRequest request) {
        Todo todo = todoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Todo not found with id: " + id));

        todo.setTitle(request.getTitle());
        todo.setDescription(request.getDescription());
        if (request.getCompleted() != null) {
            todo.setCompleted(request.getCompleted());
        }

        Todo updatedTodo = todoRepository.save(todo);
        return mapToResponse(updatedTodo);
    }

    @Transactional
    public void deleteTodo(Long id) {
        Todo todo = todoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Todo not found with id: " + id));

        todoRepository.delete(todo);
    }

    private TodoResponse mapToResponse(Todo todo) {
        return new TodoResponse(
                todo.getId(),
                todo.getTitle(),
                todo.getDescription(),
                todo.isCompleted(),
                todo.getUser().getId(),
                todo.getCreatedAt(),
                todo.getUpdatedAt()
        );
    }
}
