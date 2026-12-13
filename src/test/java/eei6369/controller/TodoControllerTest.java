package eei6369.controller;

import tools.jackson.databind.ObjectMapper;
import eei6369.dto.CreateTodoRequest;
import eei6369.dto.TodoResponse;
import eei6369.dto.UpdateTodoRequest;
import eei6369.exception.ResourceNotFoundException;
import eei6369.service.TodoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TodoController.class)
public class TodoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TodoService todoService;

    @Test
    public void createTodoSuccessReturnsCreated() throws Exception {
        CreateTodoRequest request = new CreateTodoRequest("Buy groceries", "Milk, Bread, Butter", 1L);
        TodoResponse response = new TodoResponse(
                1L,
                "Buy groceries",
                "Milk, Bread, Butter",
                false,
                1L,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(todoService.createTodo(any(CreateTodoRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("Buy groceries"))
                .andExpect(jsonPath("$.description").value("Milk, Bread, Butter"))
                .andExpect(jsonPath("$.completed").value(false))
                .andExpect(jsonPath("$.userId").value(1L));
    }

    @Test
    public void createTodoValidationFailureReturnsBadRequest() throws Exception {
        CreateTodoRequest invalidRequest = new CreateTodoRequest("", "Description", null);

        mockMvc.perform(post("/api/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.title").exists())
                .andExpect(jsonPath("$.validationErrors.userId").exists());
    }

    @Test
    public void createTodoUserNotFoundReturnsNotFound() throws Exception {
        CreateTodoRequest request = new CreateTodoRequest("Buy groceries", "Description", 999L);

        when(todoService.createTodo(any(CreateTodoRequest.class)))
                .thenThrow(new ResourceNotFoundException("User not found with id: 999"));

        mockMvc.perform(post("/api/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("User not found with id: 999"));
    }

    @Test
    public void getAllTodosReturnsList() throws Exception {
        TodoResponse todo1 = new TodoResponse(1L, "Task 1", "Desc 1", false, 1L, LocalDateTime.now(), LocalDateTime.now());
        TodoResponse todo2 = new TodoResponse(2L, "Task 2", "Desc 2", true, 1L, LocalDateTime.now(), LocalDateTime.now());

        when(todoService.getTodos(null, null)).thenReturn(List.of(todo1, todo2));

        mockMvc.perform(get("/api/todos")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Task 1"))
                .andExpect(jsonPath("$[1].title").value("Task 2"));
    }

    @Test
    public void getTodosFilteredByUserIdReturnsFilteredList() throws Exception {
        TodoResponse todo1 = new TodoResponse(1L, "Task 1", "Desc 1", false, 1L, LocalDateTime.now(), LocalDateTime.now());

        when(todoService.getTodos(1L, null)).thenReturn(List.of(todo1));

        mockMvc.perform(get("/api/todos?userId=1")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].userId").value(1L));
    }

    @Test
    public void getTodoByIdSuccessReturnsOk() throws Exception {
        TodoResponse response = new TodoResponse(
                1L,
                "Buy groceries",
                "Milk, Bread, Butter",
                false,
                1L,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(todoService.getTodoById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/todos/1")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("Buy groceries"))
                .andExpect(jsonPath("$.userId").value(1L));
    }

    @Test
    public void getTodoByIdNotFoundReturns404() throws Exception {
        when(todoService.getTodoById(999L))
                .thenThrow(new ResourceNotFoundException("Todo not found with id: 999"));

        mockMvc.perform(get("/api/todos/999")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Todo not found with id: 999"));
    }

    @Test
    public void updateTodoSuccessReturnsOk() throws Exception {
        UpdateTodoRequest request = new UpdateTodoRequest("Updated Title", "Updated Description", true);
        TodoResponse response = new TodoResponse(
                1L,
                "Updated Title",
                "Updated Description",
                true,
                1L,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(todoService.updateTodo(eq(1L), any(UpdateTodoRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/todos/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("Updated Title"))
                .andExpect(jsonPath("$.completed").value(true));
    }

    @Test
    public void updateTodoNotFoundReturns404() throws Exception {
        UpdateTodoRequest request = new UpdateTodoRequest("Title", "Description", true);

        when(todoService.updateTodo(eq(999L), any(UpdateTodoRequest.class)))
                .thenThrow(new ResourceNotFoundException("Todo not found with id: 999"));

        mockMvc.perform(put("/api/todos/999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Todo not found with id: 999"));
    }

    @Test
    public void updateTodoValidationFailureReturnsBadRequest() throws Exception {
        UpdateTodoRequest invalidRequest = new UpdateTodoRequest("", "Description", true);

        mockMvc.perform(put("/api/todos/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.title").exists());
    }

    @Test
    public void deleteTodoSuccessReturnsNoContent() throws Exception {
        doNothing().when(todoService).deleteTodo(1L);

        mockMvc.perform(delete("/api/todos/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    public void deleteTodoNotFoundReturns404() throws Exception {
        doThrow(new ResourceNotFoundException("Todo not found with id: 999"))
                .when(todoService).deleteTodo(999L);

        mockMvc.perform(delete("/api/todos/999")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Todo not found with id: 999"));
    }
}
