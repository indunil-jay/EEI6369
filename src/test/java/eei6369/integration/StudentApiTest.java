package eei6369.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import eei6369.dto.StudentRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StudentApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private final StudentRequest nimal =
            new StudentRequest("S001", "Nimal Perera", "nimal@example.com", "BSE");
    private final StudentRequest kamala =
            new StudentRequest("S002", "Kamala Silva", "kamala@example.com", "BSE");

    private MockHttpServletRequestBuilder withBody(MockHttpServletRequestBuilder builder, StudentRequest body)
            throws Exception {
        return builder.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private long register(StudentRequest request) throws Exception {
        String json = mockMvc.perform(withBody(post("/api/students"), request))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    @Test
    void studentCanBeRegisteredReadAmendedAndWithdrawn() throws Exception {
        long id = register(nimal);

        mockMvc.perform(get("/api/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].registrationNumber").value("S001"));
        mockMvc.perform(get("/api/students/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nimal Perera"));

        StudentRequest amended = new StudentRequest("S001", "Nimal K. Perera", "nimal@example.com", "BSE");
        mockMvc.perform(withBody(put("/api/students/" + id), amended))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nimal K. Perera"));

        mockMvc.perform(delete("/api/students/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/students/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void registrationNumberAndEmailMustStayUnique() throws Exception {
        register(nimal);
        long kamalaId = register(kamala);

        StudentRequest sameNumber = new StudentRequest("S001", "Other", "other@example.com", "BSE");
        StudentRequest sameEmail = new StudentRequest("S003", "Other", "nimal@example.com", "BSE");

        mockMvc.perform(withBody(post("/api/students"), sameNumber)).andExpect(status().isConflict());
        mockMvc.perform(withBody(post("/api/students"), sameEmail)).andExpect(status().isConflict());
        mockMvc.perform(withBody(put("/api/students/" + kamalaId), sameNumber)).andExpect(status().isConflict());
        mockMvc.perform(withBody(put("/api/students/" + kamalaId), sameEmail)).andExpect(status().isConflict());
    }

    @Test
    void invalidAndUnknownStudentsAreRejected() throws Exception {
        StudentRequest blank = new StudentRequest("", "", "not-an-email", "");

        mockMvc.perform(withBody(post("/api/students"), blank))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.email").exists());
        mockMvc.perform(withBody(put("/api/students/999"), nimal)).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/students/999")).andExpect(status().isNotFound());
    }

    @Test
    void healthProbeReportsOnlyDatabaseStatus() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"status\":\"UP\",\"components\":{\"db\":{\"status\":\"UP\"}}}", true));
    }
}
