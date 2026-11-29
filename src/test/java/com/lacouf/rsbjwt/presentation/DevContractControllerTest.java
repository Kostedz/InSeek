package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.presentation.dev.DevContractController;
import com.lacouf.rsbjwt.repository.UtilisateurRepository;
import com.lacouf.rsbjwt.security.JwtAuthenticationEntryPoint;
import com.lacouf.rsbjwt.security.JwtTokenProvider;
import com.lacouf.rsbjwt.service.ContratStageGenerator;
import com.lacouf.rsbjwt.service.DocumentService;
import com.lacouf.rsbjwt.service.UtilisateurService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DevContractController.class)
@ActiveProfiles("dev")
@Import(DevContractControllerTest.MethodSecurityTestConfig.class)
@WithMockUser(authorities = "ETUDIANT")
class DevContractControllerTest {

    @TestConfiguration
    @EnableMethodSecurity
    static class MethodSecurityTestConfig {
    }

    private static final String DEMO_PDF_URL = "/contracts/dev/demo-pdf";

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ContratStageGenerator contratStageGenerator;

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

    @MockitoBean
    DocumentService documentService;

    private ContratStageGenerator.ContratData donneesEnvoyeesAuGenerateur() throws Exception {
        ArgumentCaptor<ContratStageGenerator.ContratData> captor =
                ArgumentCaptor.forClass(ContratStageGenerator.ContratData.class);
        verify(contratStageGenerator).generate(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("GET /contracts/dev/demo-pdf retourne 200, le PDF et l'en-tête Content-Disposition")
    void getDemoContractPdf_retourne200() throws Exception {
        byte[] pdf = "%PDF-1.4 demo".getBytes();
        when(contratStageGenerator.generate(any(ContratStageGenerator.ContratData.class))).thenReturn(pdf);

        mockMvc.perform(get(DEMO_PDF_URL))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(pdf))
                .andExpect(header().string("Content-Disposition", "inline; filename=contrat-stage-demo.pdf"));
    }

    @Test
    @DisplayName("GET /contracts/dev/demo-pdf remplit les données de démonstration")
    void getDemoContractPdf_remplitDonneesDemo() throws Exception {
        when(contratStageGenerator.generate(any(ContratStageGenerator.ContratData.class)))
                .thenReturn(new byte[]{1});

        mockMvc.perform(get(DEMO_PDF_URL)).andExpect(status().isOk());

        ContratStageGenerator.ContratData data = donneesEnvoyeesAuGenerateur();
        assertEquals("DEMO-1", data.referenceContrat);
        assertEquals("Camille Gagnon", data.nomEtudiant);
        assertEquals("Alexandre Bouchard", data.nomEmployeur);
        assertEquals("Marc-André Fortin", data.nomGestionnaire);
        assertEquals("2026-11-02", data.dateDebut);
        assertEquals("2027-02-01", data.dateFin);
        assertEquals("35 h", data.heuresSemaine);
    }

    @Test
    @DisplayName("GET /contracts/dev/demo-pdf sans dates de signature utilise des chaînes vides")
    void getDemoContractPdf_sansDates_chainesVides() throws Exception {
        when(contratStageGenerator.generate(any(ContratStageGenerator.ContratData.class)))
                .thenReturn(new byte[]{1});

        mockMvc.perform(get(DEMO_PDF_URL)).andExpect(status().isOk());

        ContratStageGenerator.ContratData data = donneesEnvoyeesAuGenerateur();
        assertEquals("", data.dateSignatureEtudiant);
        assertEquals("", data.dateSignatureEmployeur);
        assertEquals("", data.dateSignatureGestionnaire);
    }

    @Test
    @DisplayName("GET /contracts/dev/demo-pdf avec des dates vides les traite comme absentes")
    void getDemoContractPdf_datesBlanches_chainesVides() throws Exception {
        when(contratStageGenerator.generate(any(ContratStageGenerator.ContratData.class)))
                .thenReturn(new byte[]{1});

        mockMvc.perform(get(DEMO_PDF_URL)
                        .param("studentSignedAt", "   ")
                        .param("employerSignedAt", ""))
                .andExpect(status().isOk());

        ContratStageGenerator.ContratData data = donneesEnvoyeesAuGenerateur();
        assertEquals("", data.dateSignatureEtudiant);
        assertEquals("", data.dateSignatureEmployeur);
    }

    @Test
    @DisplayName("GET /contracts/dev/demo-pdf remplace le 'T' des dates de signature par un espace")
    void getDemoContractPdf_avecDates_remplaceT() throws Exception {
        when(contratStageGenerator.generate(any(ContratStageGenerator.ContratData.class)))
                .thenReturn(new byte[]{1});

        mockMvc.perform(get(DEMO_PDF_URL)
                        .param("studentSignedAt", "2026-11-03T09:30")
                        .param("employerSignedAt", "2026-11-04T10:15")
                        .param("managerSignedAt", "2026-11-05T11:45"))
                .andExpect(status().isOk());

        ContratStageGenerator.ContratData data = donneesEnvoyeesAuGenerateur();
        assertEquals("2026-11-03 09:30", data.dateSignatureEtudiant);
        assertEquals("2026-11-04 10:15", data.dateSignatureEmployeur);
        assertEquals("2026-11-05 11:45", data.dateSignatureGestionnaire);
    }

    @Test
    @DisplayName("GET /contracts/dev/demo-pdf avec une erreur de génération retourne 500")
    void getDemoContractPdf_ioException_retourne500() throws Exception {
        when(contratStageGenerator.generate(any(ContratStageGenerator.ContratData.class)))
                .thenThrow(new IOException("Erreur de génération"));

        mockMvc.perform(get(DEMO_PDF_URL))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @WithMockUser(authorities = "EMPLOYEUR")
    @DisplayName("GET /contracts/dev/demo-pdf est accessible à un employeur")
    void getDemoContractPdf_employeur_retourne200() throws Exception {
        when(contratStageGenerator.generate(any(ContratStageGenerator.ContratData.class)))
                .thenReturn(new byte[]{1});

        mockMvc.perform(get(DEMO_PDF_URL)).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "GESTIONNAIRE")
    @DisplayName("GET /contracts/dev/demo-pdf est accessible à un gestionnaire")
    void getDemoContractPdf_gestionnaire_retourne200() throws Exception {
        when(contratStageGenerator.generate(any(ContratStageGenerator.ContratData.class)))
                .thenReturn(new byte[]{1});

        mockMvc.perform(get(DEMO_PDF_URL)).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "PROFESSEUR")
    @DisplayName("GET /contracts/dev/demo-pdf avec un rôle non autorisé retourne 403")
    void getDemoContractPdf_professeur_retourne403() throws Exception {
        mockMvc.perform(get(DEMO_PDF_URL))
                .andExpect(status().isForbidden());

        verify(contratStageGenerator, never()).generate(any());
    }
}