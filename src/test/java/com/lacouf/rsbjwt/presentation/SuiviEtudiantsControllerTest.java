package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.exception.BadRequestException;
import com.lacouf.rsbjwt.exception.NotFoundException;
import com.lacouf.rsbjwt.model.StatutValidation;
import com.lacouf.rsbjwt.model.utilisateur.Disciplines;
import com.lacouf.rsbjwt.model.utilisateur.StatutRechercheEtudiant;
import com.lacouf.rsbjwt.repository.UtilisateurRepository;
import com.lacouf.rsbjwt.security.JwtAuthenticationEntryPoint;
import com.lacouf.rsbjwt.security.JwtTokenProvider;
import com.lacouf.rsbjwt.service.DocumentService;
import com.lacouf.rsbjwt.service.SuiviEtudiantsService;
import com.lacouf.rsbjwt.service.UtilisateurService;
import com.lacouf.rsbjwt.service.dto.ApplicationStageDTO;
import com.lacouf.rsbjwt.service.dto.StagiaireDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SuiviEtudiantsController.class)
class SuiviEtudiantsControllerTest {

    private static final String EMAIL_PROFESSEUR = "bob@mail.com";
    private static final Principal PROFESSEUR = () -> EMAIL_PROFESSEUR;

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    SuiviEtudiantsService suiviEtudiantsService;

    @MockitoBean
    JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    @MockitoBean
    UtilisateurRepository utilisateurRepository;

    @MockitoBean
    PasswordEncoder passwordEncoder;

    @MockitoBean
    DocumentService documentService;

    @MockitoBean
    UtilisateurService utilisateurService;

    private StagiaireDTO stagiaire() {
        return new StagiaireDTO(1L, "bib", "bib", "bib@a.com", Disciplines.INFORMATIQUE,
                StatutRechercheEtudiant.INTERNSHIP_FOUND, 7L, "Gagnon", "Bob");
    }

    private ApplicationStageDTO demande() {
        return new ApplicationStageDTO(10L, LocalDate.of(2026, 10, 1), null, null,
                StatutValidation.EN_ATTENTE, null, null, "", false);
    }


    @Test
    @DisplayName("GET /professeur/etudiants retourne 200 et les étudiants du professeur connecté")
    void listEtudiants_retourne200() throws Exception {
        when(suiviEtudiantsService.listEtudiantsDuProfesseur(EMAIL_PROFESSEUR))
                .thenReturn(List.of(stagiaire()));

        mockMvc.perform(get("/professeur/etudiants").principal(PROFESSEUR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("bib@a.com"))
                .andExpect(jsonPath("$[0].professeurId").value(7));
    }

    @Test
    @DisplayName("GET /professeur/etudiants retourne 200 et une liste vide s'il n'y a aucun étudiant")
    void listEtudiants_listeVide_retourne200() throws Exception {
        when(suiviEtudiantsService.listEtudiantsDuProfesseur(EMAIL_PROFESSEUR)).thenReturn(List.of());

        mockMvc.perform(get("/professeur/etudiants").principal(PROFESSEUR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }


    @Test
    @DisplayName("GET /professeur/etudiants/{session} retourne 200 et les étudiants de la session")
    void listEtudiantsParSession_retourne200() throws Exception {
        when(suiviEtudiantsService.listEtudiantsDuProfesseur(EMAIL_PROFESSEUR, "A26"))
                .thenReturn(List.of(stagiaire()));

        mockMvc.perform(get("/professeur/etudiants/A26").principal(PROFESSEUR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("bib@a.com"));
    }

    @Test
    @DisplayName("GET /professeur/etudiants/{session} retourne 200 et une liste vide si la session est vide")
    void listEtudiantsParSession_listeVide_retourne200() throws Exception {
        when(suiviEtudiantsService.listEtudiantsDuProfesseur(EMAIL_PROFESSEUR, "H27"))
                .thenReturn(List.of());

        mockMvc.perform(get("/professeur/etudiants/H27").principal(PROFESSEUR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }


    @Test
    @DisplayName("GET /professeur/etudiants/{id}/demandes retourne 200 et les demandes de stage")
    void listDemandes_retourne200() throws Exception {
        when(suiviEtudiantsService.listDemandesDeStage(EMAIL_PROFESSEUR, 1L))
                .thenReturn(List.of(demande()));

        mockMvc.perform(get("/professeur/etudiants/1/demandes").principal(PROFESSEUR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].statutValidation").value("EN_ATTENTE"));
    }

    @Test
    @DisplayName("GET /professeur/etudiants/{id}/demandes avec un étudiant introuvable retourne 404")
    void listDemandes_etudiantIntrouvable_retourne404() throws Exception {
        when(suiviEtudiantsService.listDemandesDeStage(EMAIL_PROFESSEUR, 99L))
                .thenThrow(new NotFoundException("Étudiant non trouvé"));

        mockMvc.perform(get("/professeur/etudiants/99/demandes").principal(PROFESSEUR))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /professeur/etudiants/{id}/demandes avec une requête invalide retourne 400")
    void listDemandes_requeteInvalide_retourne400() throws Exception {
        when(suiviEtudiantsService.listDemandesDeStage(EMAIL_PROFESSEUR, 1L))
                .thenThrow(new BadRequestException("Requête invalide"));

        mockMvc.perform(get("/professeur/etudiants/1/demandes").principal(PROFESSEUR))
                .andExpect(status().isBadRequest());
    }
}