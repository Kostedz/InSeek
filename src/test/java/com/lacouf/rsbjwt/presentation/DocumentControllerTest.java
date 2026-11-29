package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.exception.BadRequestException;
import com.lacouf.rsbjwt.exception.NotFoundException;
import com.lacouf.rsbjwt.model.utilisateur.Disciplines;
import com.lacouf.rsbjwt.presentation.document.DocumentController;
import com.lacouf.rsbjwt.repository.UtilisateurRepository;
import com.lacouf.rsbjwt.service.AuthService;
import com.lacouf.rsbjwt.service.DocumentService;
import com.lacouf.rsbjwt.service.UtilisateurService;
import com.lacouf.rsbjwt.service.dto.DocumentValidationDTO;
import com.lacouf.rsbjwt.service.dto.OffreDeStageDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DocumentController.class)
public class DocumentControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    DocumentController controller;

    @MockitoBean
    DocumentService documentService;

    @MockitoBean
    UtilisateurService utilisateurService;

    @MockitoBean
    UtilisateurRepository utilisateurRepository;

    @MockitoBean
    AuthService authService;

    private MockMultipartFile file;
    private MockMultipartFile formContent;
    private String jwt;

    @BeforeEach
    void setUp() {
        file = new MockMultipartFile(
                "file",
                "cv.pdf",
                "application/pdf",
                "Dummy CV content".getBytes()
        );

        formContent = new MockMultipartFile(
                "formContent",
                "",
                "application/json",
                "{\"type\":\"CV\"}".getBytes()
        );

        jwt = "test-jwt-token";
    }


    @Test
    @DisplayName("Upload document CV par POST /documents/upload - Success")
    void uploadDocument() throws Exception {
        when(documentService.saveDocument(
                any(MultipartFile.class),
                eq("{\"type\":\"CV\"}"),
                any(HttpServletRequest.class)
        )).thenReturn(null);

        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(true);

        mockMvc.perform(MockMvcRequestBuilders.multipart("/documents/upload")
                        .file(file)
                        .file(formContent)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Upload document OffreDeStage par POST /documents/upload - Success")
    void uploadOfferDocument() throws Exception {
        String offerForm = """
                {
                    "type": "OffreDeStage",
                    "nomEntreprise": "Example Company",
                    "position": "Développeur Java",
                    "descriptionPosition": "Développement d'une application Spring Boot",
                    "dateDebutStage": "2026-06-01",
                    "dateFinStage": "2026-08-31",
                    "adresseEntreprise": "Montréal",
                    "salaire": 25.0,
                    "targetDiscipline": "INFORMATIQUE"
                }
                """;
        MockMultipartFile offerFormContent = new MockMultipartFile(
                "formContent", "", "application/json", offerForm.getBytes());

        when(documentService.saveDocument(
                any(MultipartFile.class),
                eq(offerForm),
                any(HttpServletRequest.class)
        )).thenReturn(null);
        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(true);

        mockMvc.perform(MockMvcRequestBuilders.multipart("/documents/upload")
                        .file(file)
                        .file(offerFormContent)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Upload document CV par POST /documents/upload - BadRequestException")
    void uploadDocumentBadRequest() throws Exception {
        when(documentService.saveDocument(
                any(MultipartFile.class),
                eq("{\"type\":\"CV\"}"),
                any(HttpServletRequest.class)
        )).thenThrow(new BadRequestException("Invalid request"));

        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(true);

        mockMvc.perform(MockMvcRequestBuilders.multipart("/documents/upload")
                        .file(file)
                        .file(formContent)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Upload document CV par POST /documents/upload - NotFoundException")
    void uploadDocumentNotFound() throws Exception {
        when(documentService.saveDocument(
                any(MultipartFile.class),
                eq("{\"type\":\"CV\"}"),
                any(HttpServletRequest.class)
        )).thenThrow(new NotFoundException("Document not found"));

        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(true);

        mockMvc.perform(MockMvcRequestBuilders.multipart("/documents/upload")
                        .file(file)
                        .file(formContent)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Upload document CV par POST /documents/upload - IOException")
    void uploadDocumentIOException() throws Exception {
        when(documentService.saveDocument(
                any(MultipartFile.class),
                eq("{\"type\":\"CV\"}"),
                any(HttpServletRequest.class)
        )).thenThrow(new IOException("IO error"));

        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(true);

        mockMvc.perform(MockMvcRequestBuilders.multipart("/documents/upload")
                        .file(file)
                        .file(formContent)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isInternalServerError());

    }

    @Test
    @DisplayName("Upload document CV par POST /documents/upload - Invalid JWT")
    void uploadDocumentInvalidJwt() throws Exception {
        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(false);
        mockMvc.perform(MockMvcRequestBuilders.multipart("/documents/upload")
                        .file(file)
                        .file(formContent)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /documents/stage retourne 200 et toutes les offres")
    void findAllStages_retourne200() throws Exception {
        when(documentService.findAllOffreDeStage()).thenReturn(List.of(offerDto()));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/stage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("Get les stages par /documents/stages - Success")
    void getStagesSuccess() throws Exception {
        when(documentService.findStagesByDiscipline(any(HttpServletRequest.class)))
                .thenReturn(List.of(offerDto()));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/stages")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Get les stages par /documents/stages - NotFoundException")
    void getStagesNotFound() throws Exception {
        when(documentService.findStagesByDiscipline(any(HttpServletRequest.class)))
                .thenThrow(new NotFoundException("No utilisateurs found"));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/stages")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Get les stages par /documents/stages - BadRequestException")
    void getStagesBadRequest() throws Exception {
        when(documentService.findStagesByDiscipline(any(HttpServletRequest.class)))
                .thenThrow(new BadRequestException("Invalid request"));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/stages")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("getStudentCv() avec un CV retourne 200 et le CV")
    void getStudentCv_avecCv_retourne200() throws Exception {
        DocumentValidationDTO cv = mock(DocumentValidationDTO.class);
        when(documentService.findStudentCv(any(HttpServletRequest.class))).thenReturn(cv);

        ResponseEntity<DocumentValidationDTO> response = controller.getStudentCv(new MockHttpServletRequest());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(cv, response.getBody());
    }

    @Test
    @DisplayName("GET /documents/student/cv sans CV retourne 204")
    void getStudentCv_sansCv_retourne204() throws Exception {
        when(documentService.findStudentCv(any(HttpServletRequest.class))).thenReturn(null);

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/student/cv")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("GET /documents/student/cv avec une requête invalide retourne 400")
    void getStudentCv_badRequest_retourne400() throws Exception {
        when(documentService.findStudentCv(any(HttpServletRequest.class)))
                .thenThrow(new BadRequestException("Invalid request"));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/student/cv")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /documents/student/cv avec un étudiant introuvable retourne 404")
    void getStudentCv_notFound_retourne404() throws Exception {
        when(documentService.findStudentCv(any(HttpServletRequest.class)))
                .thenThrow(new NotFoundException("Étudiant non trouvé"));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/student/cv")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Lister les offres de l'employeur par GET /employeur/offres - Success")
    void listEmployerOffers() throws Exception {
        when(documentService.findOffersForEmployer(any(HttpServletRequest.class)))
                .thenReturn(List.of(offerDto()));

        mockMvc.perform(MockMvcRequestBuilders.get("/employeur/offres")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /employeur/offres avec une requête invalide retourne 400")
    void listEmployerOffers_badRequest_retourne400() throws Exception {
        when(documentService.findOffersForEmployer(any(HttpServletRequest.class)))
                .thenThrow(new BadRequestException("Invalid request"));

        mockMvc.perform(MockMvcRequestBuilders.get("/employeur/offres")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /employeur/offres avec un employeur introuvable retourne 404")
    void listEmployerOffers_notFound_retourne404() throws Exception {
        when(documentService.findOffersForEmployer(any(HttpServletRequest.class)))
                .thenThrow(new NotFoundException("Employeur non trouvé"));

        mockMvc.perform(MockMvcRequestBuilders.get("/employeur/offres")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNotFound());
    }


    @Test
    @DisplayName("PUT /employeur/offres/{id} avec un JWT invalide retourne 400")
    void updateEmployerOffer_jwtInvalide_retourne400() throws Exception {
        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(false);

        mockMvc.perform(MockMvcRequestBuilders.multipart("/employeur/offres/17")
                        .file(file)
                        .file(formContent)
                        .with(enPut())
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());

        verify(documentService, never()).saveEmployerOffer(any(), any(), any(), any());
    }

    @Test
    @DisplayName("PUT /employeur/offres/{id} sans fichier met à jour l'offre sans valider de fichier")
    void updateEmployerOffer_sansFichier_retourne200() throws Exception {
        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(true);
        when(documentService.saveEmployerOffer(any(), any(), any(), eq(17L))).thenReturn(offerDto());

        mockMvc.perform(MockMvcRequestBuilders.multipart("/employeur/offres/17")
                        .file(formContent)
                        .with(enPut())
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());

        verify(documentService, never()).validateFile(any());
    }

    @Test
    @DisplayName("PUT /employeur/offres/{id} avec un fichier vide met à jour l'offre sans valider de fichier")
    void updateEmployerOffer_fichierVide_retourne200() throws Exception {
        MockMultipartFile fichierVide = new MockMultipartFile(
                "file", "vide.pdf", "application/pdf", new byte[0]);
        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(true);
        when(documentService.saveEmployerOffer(any(), any(), any(), eq(17L))).thenReturn(offerDto());

        mockMvc.perform(MockMvcRequestBuilders.multipart("/employeur/offres/17")
                        .file(fichierVide)
                        .file(formContent)
                        .with(enPut())
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());

        verify(documentService, never()).validateFile(any());
    }

    @Test
    @DisplayName("PUT /employeur/offres/{id} avec une offre introuvable retourne 404")
    void updateEmployerOffer_notFound_retourne404() throws Exception {
        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(true);
        when(documentService.saveEmployerOffer(any(), any(), any(), eq(17L)))
                .thenThrow(new NotFoundException("Offre non trouvée"));

        mockMvc.perform(MockMvcRequestBuilders.multipart("/employeur/offres/17")
                        .file(file)
                        .file(formContent)
                        .with(enPut())
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT /employeur/offres/{id} avec des données invalides retourne 400")
    void updateEmployerOffer_badRequest_retourne400() throws Exception {
        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(true);
        when(documentService.saveEmployerOffer(any(), any(), any(), eq(17L)))
                .thenThrow(new BadRequestException("Invalid request"));

        mockMvc.perform(MockMvcRequestBuilders.multipart("/employeur/offres/17")
                        .file(file)
                        .file(formContent)
                        .with(enPut())
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /employeur/offres/{id} avec une erreur d'écriture retourne 500")
    void updateEmployerOffer_ioException_retourne500() throws Exception {
        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(true);
        when(documentService.saveEmployerOffer(any(), any(), any(), eq(17L)))
                .thenThrow(new IOException("IO error"));

        mockMvc.perform(MockMvcRequestBuilders.multipart("/employeur/offres/17")
                        .file(file)
                        .file(formContent)
                        .with(enPut())
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("Mettre à jour une offre par PUT /employeur/offres/{id} - Success")
    void updateEmployerOffer() throws Exception {
        String offerForm = """
                {
                    "type": "OffreDeStage",
                    "nomEntreprise": "Example Company",
                    "position": "Développeur Java",
                    "descriptionPosition": "Développement d'une application Spring Boot",
                    "dateDebutStage": "2026-06-01",
                    "dateFinStage": "2026-08-31",
                    "adresseEntreprise": "Montréal",
                    "salaire": 25.0,
                    "targetDiscipline": "INFORMATIQUE"
                }
                """;
        MockMultipartFile offerFormContent = new MockMultipartFile(
                "formContent", "", "application/json", offerForm.getBytes());

        when(documentService.saveEmployerOffer(any(MultipartFile.class), eq(offerForm), any(), eq(17L)))
                .thenReturn(offerDto());

        when(authService.validateJwt(any(HttpServletRequest.class))).thenReturn(true);

        mockMvc.perform(MockMvcRequestBuilders.multipart("/employeur/offres/17")
                        .file(file)
                        .file(offerFormContent)
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /documents/{id}/file retourne 200 et le PDF")
    void getDocumentFile_pdf_retourne200() throws Exception {
        byte[] data = "contenu pdf".getBytes();
        when(documentService.findDocumentFile(eq(5L), any(HttpServletRequest.class)))
                .thenReturn(new DocumentService.DocumentFile(data, "application/pdf"));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/5/file"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(data));
    }

    @Test
    @DisplayName("GET /documents/{id}/file sans contentType utilise application/pdf")
    void getDocumentFile_contentTypeNull_utilisePdf() throws Exception {
        byte[] data = "contenu".getBytes();
        when(documentService.findDocumentFile(eq(5L), any(HttpServletRequest.class)))
                .thenReturn(new DocumentService.DocumentFile(data, null));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/5/file"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(data));
    }

    @Test
    @DisplayName("GET /documents/{id}/file avec un contentType invalide garde application/pdf")
    void getDocumentFile_contentTypeInvalide_gardePdf() throws Exception {
        byte[] data = "contenu".getBytes();
        when(documentService.findDocumentFile(eq(5L), any(HttpServletRequest.class)))
                .thenReturn(new DocumentService.DocumentFile(data, "invalide"));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/5/file"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(data));
    }

    @Test
    @DisplayName("GET /documents/{id}/file avec un contentType valide non PDF le respecte")
    void getDocumentFile_contentTypeValideNonPdf_leRespecte() throws Exception {
        byte[] data = "contenu".getBytes();
        when(documentService.findDocumentFile(eq(5L), any(HttpServletRequest.class)))
                .thenReturn(new DocumentService.DocumentFile(data, "image/png"));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/5/file"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(data));
    }

    @Test
    @DisplayName("GET /documents/{id}/file avec des données null retourne 200 et un corps vide")
    void getDocumentFile_dataNull_corpsVide() throws Exception {
        when(documentService.findDocumentFile(eq(5L), any(HttpServletRequest.class)))
                .thenReturn(new DocumentService.DocumentFile(null, "application/pdf"));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/5/file"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[0]));
    }

    @Test
    @DisplayName("GET /documents/{id}/file avec une requête invalide retourne 400")
    void getDocumentFile_badRequest_retourne400() throws Exception {
        when(documentService.findDocumentFile(eq(5L), any(HttpServletRequest.class)))
                .thenThrow(new BadRequestException("Invalid request"));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/5/file"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /documents/{id}/file avec un document introuvable retourne 404")
    void getDocumentFile_notFound_retourne404() throws Exception {
        when(documentService.findDocumentFile(eq(99L), any(HttpServletRequest.class)))
                .thenThrow(new NotFoundException("Document non trouvé"));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/99/file"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("getOffreDeStageById() retourne l'offre du service")
    void getOffreDeStageById_retourneOffre() {
        OffreDeStageDTO offre = offerDto();
        when(documentService.findOffreDeStageById(17L)).thenReturn(offre);

        assertSame(offre, controller.getOffreDeStageById(17L));
    }

    @Test
    @DisplayName("getOffreDeStageByDiscipline() retourne les offres de la discipline")
    void getOffreDeStageByDiscipline_retourneOffres() {
        OffreDeStageDTO offre = offerDto();
        when(documentService.findOffreDeStageDiscipline(Disciplines.INFORMATIQUE))
                .thenReturn(List.of(offre));

        assertEquals(List.of(offre), controller.getOffreDeStageByDiscipline(Disciplines.INFORMATIQUE));
    }

    @Test
    @DisplayName("GET /documents/stage/compagine/{compagnie} retourne 200 et les offres de la compagnie")
    void getOffreDeStageByCompagnie_retourne200() throws Exception {
        when(documentService.findOffreDeStageByCompagnieName("Example"))
                .thenReturn(List.of(offerDto()));

        mockMvc.perform(MockMvcRequestBuilders.get("/documents/stage/compagine/Example"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }



    private static RequestPostProcessor enPut() {
        return request -> {
            request.setMethod("PUT");
            return request;
        };
    }


    private OffreDeStageDTO offerDto() {
        return new OffreDeStageDTO(
                17L,
                "offer.pdf",
                "employer@example.com",
                "Example Company",
                "Java intern",
                "Build backend features",
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 8, 31),
                "Montreal",
                com.lacouf.rsbjwt.model.StatutValidation.EN_ATTENTE,
                null,
                25.0,
                Disciplines.INFORMATIQUE,
                null,
                null,
                1,
                null
        );
    }
}
