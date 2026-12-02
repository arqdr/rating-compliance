package ru.coursework.rating;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:rating-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class AssessmentFlowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcClient jdbc;

    private static final String REQUEST = """
            {
              "game":"Орбита", "build":"1.0", "profile":"google-pegi", "target":"12",
              "content":{"VIOLENCE":"STRONG","LANGUAGE":"NONE","FEAR":"NONE","GAMBLING":"NONE"},
              "chat":true, "purchases":false
            }
            """;

    @Test
    void createsExplainedResultAndReadsStoredSnapshot() throws Exception {
        MvcResult created = create(REQUEST).andExpect(status().isCreated())
                .andExpect(jsonPath("$.verdict").value("ABOVE_TARGET"))
                .andExpect(jsonPath("$.minimum.label").value("16"))
                .andExpect(jsonPath("$.findings[0].exceedsTarget").value(true))
                .andExpect(jsonPath("$.reviewReasons.length()").value(1))
                .andExpect(jsonPath("$.policyVersion").value(1))
                .andReturn();
        String id = json.readTree(created.getResponse().getContentAsByteArray()).get("id").asText();
        String location = "/api/assessments/" + id;
        assertEquals(location, created.getResponse().getHeader("Location"));
        mvc.perform(get(location)).andExpect(status().isOk())
                .andExpect(content().json(created.getResponse().getContentAsString()));
        mvc.perform(get("/history/" + id)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Превышает целевой рейтинг")));
        mvc.perform(get("/api/assessments")).andExpect(status().isOk())
                .andExpect(content().string(containsString(id)));
    }

    @Test
    void equalThresholdMatchesAndChatRequiresReview() throws Exception {
        String equal = REQUEST.replace("\"12\"", "\"16\"");
        create(equal).andExpect(status().isCreated()).andExpect(jsonPath("$.verdict").value("REVIEW"))
                .andExpect(jsonPath("$.findings[0].exceedsTarget").value(false));
        create(equal.replace("\"chat\":true", "\"chat\":false")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.verdict").value("MATCH"));
    }

    @Test
    void noDescriptorsUsesLowestGradeOfItsOwnProfile() throws Exception {
        create(REQUEST.replace("STRONG", "NONE").replace("google-pegi", "xbox-esrb")
                .replace("\"12\"", "\"E\"").replace("\"chat\":true", "\"chat\":false"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.minimum.label").value("E"))
                .andExpect(jsonPath("$.findings.length()").value(0));
    }

    @Test
    void rejectsInvalidInputWithoutPersisting() throws Exception {
        long before = count();
        create(REQUEST.replace("\"GAMBLING\":\"NONE\"", "\"GAMBLING\":null")).andExpect(status().isBadRequest());
        create(REQUEST.replace("google-pegi", "unknown")).andExpect(status().isBadRequest());
        create(REQUEST.replace("\"12\"", "\"E\"")).andExpect(status().isBadRequest());
        create(REQUEST.replace("\"chat\":true", "\"chat\":true,\"chat\":false")).andExpect(status().isBadRequest());
        create(REQUEST.replace("\"STRONG\"", "2")).andExpect(status().isBadRequest());
        assertEquals(before, count());
        mvc.perform(get("/api/assessments/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    @Test
    void rendersPagesAndValidatesAndRedirectsForm() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/profiles")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Google Play")));
        mvc.perform(get("/check").param("profile", "xbox-esrb")).andExpect(status().isOk())
                .andExpect(content().string(containsString("E10+")));
        mvc.perform(post("/check").param("profile", "xbox-esrb")).andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Укажите все признаки")));
        mvc.perform(post("/check").param("profile", "xbox-esrb").param("game", "Орбита").param("build", "1.1")
                .param("target", "E10+").param("VIOLENCE", "MILD").param("LANGUAGE", "NONE")
                .param("FEAR", "NONE").param("GAMBLING", "NONE").param("chat", "no").param("purchases", "no"))
                .andExpect(status().isSeeOther()).andExpect(redirectedUrlPattern("/history/*"));
        mvc.perform(get("/history")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Орбита")));
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void keepsSnapshotAfterNewPolicyVersionIsPublished() throws Exception {
        MvcResult old = create(REQUEST).andExpect(status().isCreated()).andReturn();
        String location = old.getResponse().getHeader("Location");
        jdbc.sql("""
                INSERT INTO policy (code, version, platform, region, source)
                SELECT code, 2, platform, region, source FROM policy WHERE code = 'google-pegi' AND version = 1
                """).update();
        jdbc.sql("""
                INSERT INTO grade (code, version, position, label)
                SELECT code, 2, position, label FROM grade WHERE code = 'google-pegi' AND version = 1
                """).update();
        jdbc.sql("""
                INSERT INTO rating_rule (code, version, descriptor, intensity, grade_position)
                SELECT code, 2, descriptor, intensity,
                       CASE WHEN descriptor = 'VIOLENCE' AND intensity = 'STRONG' THEN 2 ELSE grade_position END
                FROM rating_rule WHERE code = 'google-pegi' AND version = 1
                """).update();
        create(REQUEST).andExpect(status().isCreated())
                .andExpect(jsonPath("$.policyVersion").value(2))
                .andExpect(jsonPath("$.minimum.label").value("12"))
                .andExpect(jsonPath("$.verdict").value("REVIEW"));
        mvc.perform(get(location)).andExpect(status().isOk())
                .andExpect(content().json(old.getResponse().getContentAsString()));
    }

    private org.springframework.test.web.servlet.ResultActions create(String request) throws Exception {
        return mvc.perform(post("/api/assessments").contentType(MediaType.APPLICATION_JSON).content(request));
    }

    private long count() {
        return jdbc.sql("SELECT COUNT(*) FROM assessment").query(Long.class).single();
    }
}
