package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.presentation.notification.SseController;
import com.lacouf.rsbjwt.repository.UtilisateurRepository;
import com.lacouf.rsbjwt.security.JwtTokenProvider;
import com.lacouf.rsbjwt.service.DocumentService;
import com.lacouf.rsbjwt.service.SseService;
import com.lacouf.rsbjwt.service.UtilisateurService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;


import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SseController.class)
class SseControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    SseService sseService;

    @MockitoBean
    UtilisateurService utilisateurService;

    @MockitoBean
    DocumentService documentService;

    @MockitoBean
    UtilisateurRepository utilisateurRepository;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @DisplayName("Connects to event stream")
    void connects_to_event_stream() throws Exception {
        when(sseService.streamNotifications()).thenReturn(new SseEmitter());

        mockMvc.perform(get("/notifications"))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted());

        then(sseService).should().streamNotifications();
    }

    @Test
    @DisplayName("Connects with a valid token and streams for that user")
    void connects_with_valid_token() throws Exception {
        when(jwtTokenProvider.getEmailFromJWT("valid-token")).thenReturn("alice@mail.com");
        when(sseService.streamNotifications("alice@mail.com")).thenReturn(new SseEmitter());

        mockMvc.perform(get("/notifications").param("token", "valid-token"))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted());

        then(sseService).should().streamNotifications("alice@mail.com");
        then(sseService).should(never()).streamNotifications();
    }

    @Test
    @DisplayName("Connects anonymously when the token is blank")
    void connects_anonymously_with_blank_token() throws Exception {
        when(sseService.streamNotifications()).thenReturn(new SseEmitter());

        mockMvc.perform(get("/notifications").param("token", "   "))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted());

        then(sseService).should().streamNotifications();
        then(jwtTokenProvider).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Connects anonymously when the token is invalid")
    void connects_anonymously_with_invalid_token() throws Exception {
        when(jwtTokenProvider.getEmailFromJWT("bad-token"))
                .thenThrow(new RuntimeException("Invalid JWT"));
        when(sseService.streamNotifications()).thenReturn(new SseEmitter());

        mockMvc.perform(get("/notifications").param("token", "bad-token"))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted());

        then(sseService).should().streamNotifications();
        then(sseService).should(never()).streamNotifications(anyString());
    }
}
