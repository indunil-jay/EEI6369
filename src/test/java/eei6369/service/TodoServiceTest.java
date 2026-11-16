package eei6369.service;

import eei6369.dto.CreateTodoRequest;
import eei6369.dto.TodoResponse;
import eei6369.dto.UpdateTodoRequest;
import eei6369.exception.ResourceNotFoundException;
import eei6369.model.Todo;
import eei6369.model.User;
import eei6369.repository.TodoRepository;
import eei6369.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TodoService Unit Tests")
public class TodoServiceTest {

    @Mock
    private TodoRepository todoRepository;

    @Mock
    private UserRepository userRepository;

    private TodoService todoService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        todoService = new TodoService(todoRepository, userRepository);
        sampleUser = new User("user@example.com", "HashedSecret123!");
        sampleUser.setId(1L);
    }

    @Test
    @DisplayName("createTodo: should associate with user and save todo when user exists")
    void createTodo_WhenUserExists_SuccessfullySavesTodo() {
        // Arrange
        CreateTodoRequest request = new CreateTodoRequest("Buy milk", "2% organic milk", 1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));
        when(todoRepository.save(any(Todo.class))).thenAnswer(invocation -> {
            Todo todoToSave = invocation.getArgument(0);
            todoToSave.setId(100L);
            return todoToSave;
        });

        // Act
        TodoResponse response = todoService.createTodo(request);

        // Assert
        assertNotNull(response);
        assertEquals(100L, response.id());
        assertEquals("Buy milk", response.title());
        assertEquals("2% organic milk", response.description());
        assertFalse(response.completed());
        assertEquals(1L, response.userId());

        verify(todoRepository, times(1)).save(argThat(t ->
                t.getTitle().equals("Buy milk") &&
                t.getUser().getId().equals(1L) &&
                !t.isCompleted()
        ));
    }

    @Test
    @DisplayName("createTodo: should throw ResourceNotFoundException when user is not found")
    void createTodo_WhenUserDoesNotExist_ThrowsResourceNotFoundException() {
        // Arrange
        CreateTodoRequest request = new CreateTodoRequest("Buy milk", "2% organic milk", 999L);
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> todoService.createTodo(request)
        );

        assertEquals("User not found with id: 999", exception.getMessage());
        verify(todoRepository, never()).save(any(Todo.class));
    }

    @Test
    @DisplayName("getTodos: should call findByUserIdAndCompleted when both filters are provided")
    void getTodos_WithUserIdAndCompleted_CallsFilteredRepositoryMethod() {
        // Arrange
        Todo todo = new Todo("Task 1", "Desc", true, sampleUser);
        todo.setId(10L);
        when(todoRepository.findByUserIdAndCompleted(1L, true)).thenReturn(List.of(todo));

        // Act
        List<TodoResponse> result = todoService.getTodos(1L, true);

        // Assert
        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).id());
        assertTrue(result.get(0).completed());
        verify(todoRepository, times(1)).findByUserIdAndCompleted(1L, true);
    }

    @Test
    @DisplayName("getTodos: should call findByUserId when only userId filter is provided")
    void getTodos_WithUserIdOnly_CallsFindByUserId() {
        // Arrange
        Todo todo = new Todo("Task 1", "Desc", false, sampleUser);
        todo.setId(11L);
        when(todoRepository.findByUserId(1L)).thenReturn(List.of(todo));

        // Act
        List<TodoResponse> result = todoService.getTodos(1L, null);

        // Assert
        assertEquals(1, result.size());
        assertEquals(11L, result.get(0).id());
        verify(todoRepository, times(1)).findByUserId(1L);
    }

    @Test
    @DisplayName("getTodos: should call findByCompleted when only completed filter is provided")
    void getTodos_WithCompletedOnly_CallsFindByCompleted() {
        // Arrange
        Todo todo = new Todo("Task 1", "Desc", true, sampleUser);
        todo.setId(12L);
        when(todoRepository.findByCompleted(true)).thenReturn(List.of(todo));

        // Act
        List<TodoResponse> result = todoService.getTodos(null, true);

        // Assert
        assertEquals(1, result.size());
        assertEquals(12L, result.get(0).id());
        verify(todoRepository, times(1)).findByCompleted(true);
    }

    @Test
    @DisplayName("getTodos: should call findAll when no filters are provided")
    void getTodos_WithNoFilters_CallsFindAll() {
        // Arrange
        Todo todo = new Todo("Task 1", "Desc", false, sampleUser);
        todo.setId(13L);
        when(todoRepository.findAll()).thenReturn(List.of(todo));

        // Act
        List<TodoResponse> result = todoService.getTodos(null, null);

        // Assert
        assertEquals(1, result.size());
        assertEquals(13L, result.get(0).id());
        verify(todoRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("getTodoById: should return TodoResponse when todo exists")
    void getTodoById_WhenFound_ReturnsTodoResponse() {
        // Arrange
        Todo todo = new Todo("Existing task", "Details", false, sampleUser);
        todo.setId(5L);
        when(todoRepository.findById(5L)).thenReturn(Optional.of(todo));

        // Act
        TodoResponse response = todoService.getTodoById(5L);

        // Assert
        assertNotNull(response);
        assertEquals(5L, response.id());
        assertEquals("Existing task", response.title());
    }

    @Test
    @DisplayName("getTodoById: should throw ResourceNotFoundException when todo is not found")
    void getTodoById_WhenNotFound_ThrowsResourceNotFoundException() {
        // Arrange
        when(todoRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> todoService.getTodoById(999L)
        );

        assertEquals("Todo not found with id: 999", exception.getMessage());
    }

    @Test
    @DisplayName("updateTodo: should update fields and save when todo exists")
    void updateTodo_WhenFound_UpdatesFieldsAndSaves() {
        // Arrange
        Todo existingTodo = new Todo("Old Title", "Old Desc", false, sampleUser);
        existingTodo.setId(20L);

        when(todoRepository.findById(20L)).thenReturn(Optional.of(existingTodo));
        when(todoRepository.save(any(Todo.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateTodoRequest request = new UpdateTodoRequest("New Title", "New Desc", true);

        // Act
        TodoResponse response = todoService.updateTodo(20L, request);

        // Assert
        assertNotNull(response);
        assertEquals("New Title", response.title());
        assertEquals("New Desc", response.description());
        assertTrue(response.completed());

        verify(todoRepository, times(1)).save(argThat(t ->
                t.getTitle().equals("New Title") &&
                t.getDescription().equals("New Desc") &&
                t.isCompleted()
        ));
    }

    @Test
    @DisplayName("updateTodo: should throw ResourceNotFoundException when todo is not found")
    void updateTodo_WhenNotFound_ThrowsResourceNotFoundException() {
        // Arrange
        when(todoRepository.findById(999L)).thenReturn(Optional.empty());
        UpdateTodoRequest request = new UpdateTodoRequest("Title", "Desc", true);

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> todoService.updateTodo(999L, request)
        );

        verify(todoRepository, never()).save(any(Todo.class));
    }

    @Test
    @DisplayName("deleteTodo: should delete entity when todo exists")
    void deleteTodo_WhenFound_DeletesEntity() {
        // Arrange
        Todo existingTodo = new Todo("To be deleted", "Desc", false, sampleUser);
        existingTodo.setId(30L);
        when(todoRepository.findById(30L)).thenReturn(Optional.of(existingTodo));

        // Act
        todoService.deleteTodo(30L);

        // Assert
        verify(todoRepository, times(1)).delete(existingTodo);
    }

    @Test
    @DisplayName("deleteTodo: should throw ResourceNotFoundException when todo is not found")
    void deleteTodo_WhenNotFound_ThrowsResourceNotFoundException() {
        // Arrange
        when(todoRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> todoService.deleteTodo(999L)
        );

        assertEquals("Todo not found with id: 999", exception.getMessage());
        verify(todoRepository, never()).delete(any(Todo.class));
    }
}
