package dev.sanaa.docmind.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void clean() {
        jdbc.execute("TRUNCATE TABLE documents");
        jdbc.execute("TRUNCATE TABLE vector_store");
    }

    @Test
    void metaReportsTheOfflineTestMode() throws Exception {
        mockMvc.perform(get("/api/meta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("test"))
                .andExpect(jsonPath("$.embedding").value("deterministic-hash"))
                .andExpect(jsonPath("$.generative").value(false));
    }

    @Test
    void sampleLibraryAnswersTheLeaveQuestionWithACitation() throws Exception {
        mockMvc.perform(post("/api/documents/samples"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loaded", hasSize(3)));

        mockMvc.perform(post("/api/documents/samples"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skipped", hasSize(3)));

        mockMvc.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"How many days of paid annual leave do full-time Atlas Forge employees receive?"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer", containsString("25 working days")))
                .andExpect(jsonPath("$.citations[0].documentName", containsString("hr-policy")))
                .andExpect(jsonPath("$.citations[0].snippet", containsString("25 working days")))
                .andExpect(jsonPath("$.generative").value(false));
    }

    @Test
    void streamIncludesTheCitationAndTheAnswer() throws Exception {
        mockMvc.perform(post("/api/documents/samples")).andExpect(status().isOk());

        MvcResult started = mockMvc.perform(post("/api/chat/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"What is the rate limit on the Atlas Forge platform API?"}
                                """))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(started))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("120 requests per minute")))
                .andExpect(content().string(containsString("platform-api")));
    }

    @Test
    void uploadTxtThenDeleteIt() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cafeteria.txt",
                "text/plain",
                "The Atlas Forge cafeteria closes at 15:00 on weekdays.".getBytes());

        MvcResult uploaded = mockMvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("cafeteria.txt"))
                .andExpect(jsonPath("$.chunkCount").value(1))
                .andReturn();

        JsonNode body = objectMapper.readTree(uploaded.getResponse().getContentAsString());
        String id = body.get("id").asText();

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"When does the Atlas Forge cafeteria close?"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer", containsString("15:00")))
                .andExpect(jsonPath("$.citations[0].documentName").value("cafeteria.txt"));

        mockMvc.perform(delete("/api/documents/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"When does the cafeteria close?"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer", containsString("No documents are indexed")));
    }

    @Test
    void rejectsAnUnsupportedUpload() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message", containsString("PDF")));
    }
}
