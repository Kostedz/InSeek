package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.model.StatutValidation;
import com.lacouf.rsbjwt.model.utilisateur.Disciplines;
import com.lacouf.rsbjwt.repository.UtilisateurRepository;
import com.lacouf.rsbjwt.security.JwtAuthenticationEntryPoint;
import com.lacouf.rsbjwt.security.JwtTokenProvider;
import com.lacouf.rsbjwt.service.ApplicationStageService;
import com.lacouf.rsbjwt.service.DocumentService;
import com.lacouf.rsbjwt.service.SessionService;
import com.lacouf.rsbjwt.service.UtilisateurService;
import com.lacouf.rsbjwt.service.dto.OffreDeStageDTO;
import com.lacouf.rsbjwt.service.dto.SessionDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SessionController.class)
@Import(SessionControllerTest.MethodSecurityTestConfig.class)
@WithMockUser(authorities = "GESTIONNAIRE")
class SessionControllerTest {

    @TestConfiguration
    @EnableMethodSecurity
    static class MethodSecurityTestConfig {
    }

    private static final String SESSIONS_URL = "/gestionnaire/sessions";
    private static final String OFFERS_URL = "/gestionnaire/sessions/{sessionId}/offres";

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    SessionService sessionService;

    @MockitoBean
    DocumentService documentService;

    @MockitoBean
    ApplicationStageService applicationStageService;

    @MockitoBean
    JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    @MockitoBean
    UtilisateurRepository utilisateurRepository;

    @MockitoBean
    PasswordEncoder passwordEncoder;

    @MockitoBean
    UtilisateurService utilisateurService;

    private OffreDeStageDTO offre() {
        return new OffreDeStageDTO(
                17L, "offer.pdf", "employer@example.com", "Example Company",
                "Java intern", "Build backend features",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 8, 31),
                "Montreal", StatutValidation.EN_ATTENTE, null, 25.0,
                Disciplines.INFORMATIQUE, null, null, 1, null);
    }


    @Test
    @DisplayName("GET /gestionnaire/sessions retourne 200 et la liste des sessions")
    void getSessions_retourne200() throws Exception {
        when(sessionService.listerToutesLesSessions()).thenReturn(List.of(
                SessionDTO.builder().id("A26").name("Automne 2026").isCurrent(true).build(),
                SessionDTO.builder().id("E26").name("Été 2026").isCurrent(false).build()));

        mockMvc.perform(get(SESSIONS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("A26"))
                .andExpect(jsonPath("$[0].name").value("Automne 2026"))
                .andExpect(jsonPath("$[1].id").value("E26"));
    }

    @Test
    @WithMockUser(authorities = "ETUDIANT")
    @DisplayName("GET /gestionnaire/sessions avec un rôle autre que GESTIONNAIRE retourne 403")
    void getSessions_mauvaisRole_retourne403() throws Exception {
        mockMvc.perform(get(SESSIONS_URL))
                .andExpect(status().isForbidden());

        verify(sessionService, never()).listerToutesLesSessions();
    }


    @Test
    @DisplayName("GET /gestionnaire/sessions/{id}/offres retourne les offres de la session")
    void getOffersBySession_sessionPrecise_retourne200() throws Exception {
        when(documentService.findStagesBySession("A26")).thenReturn(List.of(offre()));

        mockMvc.perform(get(OFFERS_URL, "A26"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(documentService, never()).findAllOffreStageSummaries();
    }

    @Test
    @DisplayName("GET /gestionnaire/sessions/ALL/offres retourne toutes les offres")
    void getOffersBySession_all_retourneToutesLesOffres() throws Exception {
        when(documentService.findAllOffreStageSummaries()).thenReturn(List.of(offre(), offre()));

        mockMvc.perform(get(OFFERS_URL, "ALL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        verify(documentService, never()).findStagesBySession(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    @DisplayName("GET /gestionnaire/sessions/all/offres (minuscules) retourne aussi toutes les offres")
    void getOffersBySession_allMinuscules_retourneToutesLesOffres() throws Exception {
        when(documentService.findAllOffreStageSummaries()).thenReturn(List.of(offre()));

        mockMvc.perform(get(OFFERS_URL, "all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("GET /gestionnaire/sessions/{id}/offres retourne une liste vide si la session n'a aucune offre")
    void getOffersBySession_aucuneOffre_listeVide() throws Exception {
        when(documentService.findStagesBySession("H27")).thenReturn(List.of());

        mockMvc.perform(get(OFFERS_URL, "H27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(authorities = "EMPLOYEUR")
    @DisplayName("GET /gestionnaire/sessions/{id}/offres avec un rôle autre que GESTIONNAIRE retourne 403")
    void getOffersBySession_mauvaisRole_retourne403() throws Exception {
        mockMvc.perform(get(OFFERS_URL, "A26"))
                .andExpect(status().isForbidden());

        verify(documentService, never()).findStagesBySession(org.mockito.ArgumentMatchers.anyString());
    }
}