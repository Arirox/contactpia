package com.contactpia.contact;

import com.contactpia.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ContactControllerIT extends AbstractIntegrationTest {

    @Autowired
    private ObjectMapper objectMapper;

    private String signupAndToken(String email) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password123\",\"displayName\":\"User\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("accessToken").asText();
    }

    private String auth(String token) {
        return "Bearer " + token;
    }

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/contacts")).andExpect(status().isUnauthorized());
    }

    @Test
    void crudAndSearchFlow() throws Exception {
        String token = signupAndToken("owner@example.com");

        String createBody = mockMvc.perform(post("/api/v1/contacts")
                        .header("Authorization", auth(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Bob Smith","email":"bob@acme.com","phone":"555-1234",
                                 "company":"Acme","tags":["work","vip"]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Bob Smith"))
                .andExpect(jsonPath("$.tags", hasSize(2)))
                .andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(createBody).get("id").asText();

        // get by id
        mockMvc.perform(get("/api/v1/contacts/" + id).header("Authorization", auth(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("bob@acme.com"));

        // search by term
        mockMvc.perform(get("/api/v1/contacts?search=acme").header("Authorization", auth(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements").value(1));

        // tag filter (AND)
        mockMvc.perform(get("/api/v1/contacts?tag=work&tag=vip").header("Authorization", auth(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));
        mockMvc.perform(get("/api/v1/contacts?tag=work&tag=missing").header("Authorization", auth(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        // favorite toggle
        mockMvc.perform(patch("/api/v1/contacts/" + id + "/favorite?value=true")
                        .header("Authorization", auth(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorite").value(true));

        // update
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/v1/contacts/" + id)
                        .header("Authorization", auth(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Bob S.","email":"bob@acme.com"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Bob S."));

        // delete
        mockMvc.perform(delete("/api/v1/contacts/" + id).header("Authorization", auth(token)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/contacts/" + id).header("Authorization", auth(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void contactsAreIsolatedPerUser() throws Exception {
        String alice = signupAndToken("alice2@example.com");
        String bob = signupAndToken("bob2@example.com");

        String createBody = mockMvc.perform(post("/api/v1/contacts")
                        .header("Authorization", auth(alice))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Alice Contact"}"""))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(createBody).get("id").asText();

        // Bob cannot see or fetch Alice's contact (404, not 403, to avoid leaking existence)
        mockMvc.perform(get("/api/v1/contacts/" + id).header("Authorization", auth(bob)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/contacts").header("Authorization", auth(bob)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void validationRejectsBlankName() throws Exception {
        String token = signupAndToken("val@example.com");
        mockMvc.perform(post("/api/v1/contacts")
                        .header("Authorization", auth(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"not-an-email"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }
}
