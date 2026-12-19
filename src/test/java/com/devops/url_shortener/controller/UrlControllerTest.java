package com.devops.url_shortener.controller;

import com.devops.url_shortener.entity.Url;
import com.devops.url_shortener.exception.GlobalExceptionHandler;
import com.devops.url_shortener.service.UrlService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UrlControllerTest {

    @Mock
    private UrlService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        UrlController controller = new UrlController(service);
        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createsUrlAndReturnsCreatedResponse() throws Exception {
        Url url = new Url("https://example.com", "AbCd12");
        when(service.createShortUrl("https://example.com")).thenReturn(url);

        mockMvc.perform(post("/api/urls")
                        .contentType(APPLICATION_JSON)
                        .content("{\"originalUrl\":\"https://example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/AbCd12"))
                .andExpect(jsonPath("$.originalUrl").value("https://example.com"))
                .andExpect(jsonPath("$.shortCode").value("AbCd12"))
                .andExpect(jsonPath("$.shortUrl").value("http://localhost/AbCd12"));
    }

    @Test
    void rejectsBlankOriginalUrl() throws Exception {
        mockMvc.perform(post("/api/urls")
                        .contentType(APPLICATION_JSON)
                        .content("{\"originalUrl\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$").value("Original URL cannot be empty"));

        verifyNoInteractions(service);
    }

    @Test
    void redirectsKnownCode() throws Exception {
        Url url = new Url("https://example.com", "AbCd12");
        when(service.findByCode("AbCd12")).thenReturn(Optional.of(url));

        mockMvc.perform(get("/AbCd12"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com"));
    }

    @Test
    void returnsNotFoundForUnknownCode() throws Exception {
        when(service.findByCode("missing")).thenReturn(Optional.empty());

        mockMvc.perform(get("/missing"))
                .andExpect(status().isNotFound());
    }
}
