package eei6369.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import eei6369.dto.CreateTodoRequest;
import eei6369.dto.TodoResponse;
import eei6369.exception.ResourceNotFoundException;
import eei6369.service.TodoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TodoController.class)
public class TodoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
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
}
