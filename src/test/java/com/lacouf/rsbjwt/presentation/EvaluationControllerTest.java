package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.exception.BadRequestException;
import com.lacouf.rsbjwt.exception.ConflictException;
import com.lacouf.rsbjwt.exception.NotFoundException;
import com.lacouf.rsbjwt.model.utilisateur.Disciplines;
import com.lacouf.rsbjwt.model.EvaluationState;
import com.lacouf.rsbjwt.repository.UtilisateurRepository;
import com.lacouf.rsbjwt.security.JwtTokenProvider;
import com.lacouf.rsbjwt.service.AuthService;
import com.lacouf.rsbjwt.service.DocumentService;
import com.lacouf.rsbjwt.service.EvaluationService;
import com.lacouf.rsbjwt.service.UtilisateurService;
import com.lacouf.rsbjwt.service.dto.CompanyEvaluationDTO;
import com.lacouf.rsbjwt.service.dto.PrefillCompanyEvaluationDTO;
import com.lacouf.rsbjwt.service.dto.PrefillStudentEvaluationDTO;
import com.lacouf.rsbjwt.service.dto.StudentEvaluationDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import java.time.LocalDate;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EvaluationController.class)
public class EvaluationControllerTest {
    private static final String STUDENT_EVALUATION_JSON = """
            {
                "internId": 2,
                "professionalismRating": 4.0,
                "workQualityRating": 5.0,
                "teamworkRating": 4.0,
                "communicationRating": 5.0,
                "objectiveReachedRating": 4.0,
                "discipline": "INFORMATIQUE",
                "evaluationComment": "Très bon stagiaire"
            }
            """;
    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    EvaluationService evaluationService;
    @MockitoBean
    JwtTokenProvider jwtTokenProvider;
    @MockitoBean
    UtilisateurRepository utilisateurRepository;
    @MockitoBean
    UtilisateurService utilisateurService;
    @MockitoBean
    DocumentService documentService;
    @MockitoBean
    AuthService authService;
    private String jwt;
    private String email;
    private String companyEvaluationJson;
    private PrefillCompanyEvaluationDTO prefillDTO;
    private CompanyEvaluationDTO evaluationDTO;
    @BeforeEach
    void setUp() {
        jwt = "test-jwt-token";
        email = "professeur@mail.com";
        when(jwtTokenProvider.getEmailFromJWT(jwt)).thenReturn(email);
        prefillDTO = new PrefillCompanyEvaluationDTO(
                10L,
                "Martin Tremblay",
                1L,
                "Alex Bouchard",
                20L,
                "CGI",
                "Sophie Lavoie",
                50L,
                "Développeur Java",
                100L,
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 8, 31),
                Disciplines.INFORMATIQUE
        );
        evaluationDTO = new CompanyEvaluationDTO(
                200L,
                1L,
                100L,
                50L,
                4.5,
                4.0,
                5.0,
                LocalDate.of(2026, 6, 15),
                Disciplines.INFORMATIQUE,
                "Très bon travail",
                EvaluationState.SUBMITTED,
                LocalDate.now()
        );
        companyEvaluationJson = """
                {
                    "studentId": 1,
                    "contractId": 100,
                    "internshipOfferId": 50,
                    "supervisionRating": 4.5,
                    "taskComplianceRating": 4.0,
                    "workEnvironmentRating": 5.0,
                    "visitDate": "2026-06-15",
                    "discipline": "INFORMATIQUE",
                    "evaluationComment": "Très bon travail"
                }
                """;
    }

    private StudentEvaluationDTO studentEvaluationDTO() {
        return new StudentEvaluationDTO(
                5L, 1L, 2L, 10L, null,
                4.0, 5.0, 4.0, 5.0, 4.0,
                Disciplines.INFORMATIQUE, "Très bon stagiaire", EvaluationState.SUBMITTED, LocalDate.now());
    }

    private PrefillStudentEvaluationDTO prefillStudentDTO() {
        return new PrefillStudentEvaluationDTO(
                1L, "Ubi Soft", "UbiSoft",
                2L, "John Doe",
                20L, "Développeur logiciel",
                10L,
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 8, 31),
                Disciplines.INFORMATIQUE);
    }

    @Test
    @DisplayName("Pré-remplir évaluation milieu par GET /evaluations/milieu/prefill/{studentId} - Success")
    void getPreFillCompanyEvaluationSuccess() throws Exception {
        when(evaluationService.getPreFillCompanyEvaluation(eq(email), eq(1L)))
                .thenReturn(prefillDTO);
        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/milieu/prefill/1")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());
    }
    @Test
    @DisplayName("Pré-remplir évaluation milieu par GET /evaluations/milieu/prefill/{studentId} - NotFoundException")
    void getPreFillCompanyEvaluationNotFound() throws Exception {
        when(evaluationService.getPreFillCompanyEvaluation(eq(email), eq(1L)))
                .thenThrow(new NotFoundException("Étudiant introuvable"));
        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/milieu/prefill/1")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNotFound());
    }
    @Test
    @DisplayName("Pré-remplir évaluation milieu par GET /evaluations/milieu/prefill/{studentId} - BadRequestException")
    void getPreFillCompanyEvaluationBadRequest() throws Exception {
        when(evaluationService.getPreFillCompanyEvaluation(eq(email), eq(1L)))
                .thenThrow(new BadRequestException("Aucun contrat actif"));
        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/milieu/prefill/1")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /evaluations/etudiant/prefill/{studentId} - Success")
    void getPreFillStudentEvaluationSuccess() throws Exception {
        when(evaluationService.getPrefillStudentEvaluation(eq(email), eq(2L)))
                .thenReturn(prefillStudentDTO());

        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/etudiant/prefill/2")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /evaluations/etudiant/prefill/{studentId} - NotFoundException")
    void getPreFillStudentEvaluationNotFound() throws Exception {
        when(evaluationService.getPrefillStudentEvaluation(eq(email), eq(2L)))
                .thenThrow(new NotFoundException("Aucun contrat trouvé entre cet étudiant et votre entreprise."));

        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/etudiant/prefill/2")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /evaluations/etudiant/prefill/{studentId} - BadRequestException")
    void getPreFillStudentEvaluationBadRequest() throws Exception {
        when(evaluationService.getPrefillStudentEvaluation(eq(email), eq(2L)))
                .thenThrow(new BadRequestException("Requête invalide"));

        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/etudiant/prefill/2")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Soumettre évaluation milieu par POST /evaluations/milieu - Success (201 Created)")
    void submitCompanyEvaluationSuccess() throws Exception {
        when(evaluationService.submitEvaluation(any(CompanyEvaluationDTO.class), eq(email)))
                .thenReturn(evaluationDTO);
        mockMvc.perform(MockMvcRequestBuilders.post("/evaluations/milieu")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(companyEvaluationJson)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isCreated());
    }
    @Test
    @DisplayName("Soumettre évaluation milieu par POST /evaluations/milieu - ConflictException")
    void submitCompanyEvaluationConflict() throws Exception {
        when(evaluationService.submitEvaluation(any(CompanyEvaluationDTO.class), eq(email)))
                .thenThrow(new ConflictException("Évaluation déjà soumise"));
        mockMvc.perform(MockMvcRequestBuilders.post("/evaluations/milieu")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(companyEvaluationJson)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isConflict());
    }
    @Test
    @DisplayName("Soumettre évaluation milieu par POST /evaluations/milieu - BadRequestException")
    void submitCompanyEvaluationBadRequest() throws Exception {
        when(evaluationService.submitEvaluation(any(CompanyEvaluationDTO.class), eq(email)))
                .thenThrow(new BadRequestException("Date de visite obligatoire"));
        mockMvc.perform(MockMvcRequestBuilders.post("/evaluations/milieu")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(companyEvaluationJson)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());
    }
    @Test
    @DisplayName("Soumettre évaluation milieu par POST /evaluations/milieu - NotFoundException")
    void submitCompanyEvaluationNotFound() throws Exception {
        when(evaluationService.submitEvaluation(any(CompanyEvaluationDTO.class), eq(email)))
                .thenThrow(new NotFoundException("Étudiant introuvable"));
        mockMvc.perform(MockMvcRequestBuilders.post("/evaluations/milieu")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(companyEvaluationJson)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /evaluations/etudiant - Success (201 Created)")
    void submitStudentEvaluationSuccess() throws Exception {
        when(evaluationService.submitEvaluation(any(StudentEvaluationDTO.class), eq(email)))
                .thenReturn(studentEvaluationDTO());

        mockMvc.perform(MockMvcRequestBuilders.post("/evaluations/etudiant")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(STUDENT_EVALUATION_JSON)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.evaluationId").value(5));
    }

    @Test
    @DisplayName("POST /evaluations/etudiant - ConflictException")
    void submitStudentEvaluationConflict() throws Exception {
        when(evaluationService.submitEvaluation(any(StudentEvaluationDTO.class), eq(email)))
                .thenThrow(new ConflictException("Une évaluation de cet étudiant existe déjà pour ce contrat."));

        mockMvc.perform(MockMvcRequestBuilders.post("/evaluations/etudiant")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(STUDENT_EVALUATION_JSON)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("POST /evaluations/etudiant - NotFoundException")
    void submitStudentEvaluationNotFound() throws Exception {
        when(evaluationService.submitEvaluation(any(StudentEvaluationDTO.class), eq(email)))
                .thenThrow(new NotFoundException("Etudiant introuvable."));

        mockMvc.perform(MockMvcRequestBuilders.post("/evaluations/etudiant")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(STUDENT_EVALUATION_JSON)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /evaluations/etudiant - BadRequestException")
    void submitStudentEvaluationBadRequest() throws Exception {
        when(evaluationService.submitEvaluation(any(StudentEvaluationDTO.class), eq(email)))
                .thenThrow(new BadRequestException("Le champ teamworkRating doit être compris entre 1.0 et 5.0."));

        mockMvc.perform(MockMvcRequestBuilders.post("/evaluations/etudiant")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(STUDENT_EVALUATION_JSON)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Obtenir évaluation soumise par GET /evaluations/milieu/{studentId} - Success")
    void getSubmittedCompanyEvaluationSuccess() throws Exception {
        when(evaluationService.getSubmittedCompanyEvaluation(eq(email), eq(1L)))
                .thenReturn(evaluationDTO);
        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/milieu/1")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());
    }
    @Test
    @DisplayName("Obtenir évaluation soumise par GET /evaluations/milieu/{studentId} - NotFoundException")
    void getSubmittedCompanyEvaluationNotFound() throws Exception {
        when(evaluationService.getSubmittedCompanyEvaluation(eq(email), eq(1L)))
                .thenThrow(new NotFoundException("Aucune évaluation trouvée"));
        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/milieu/1")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNotFound());
    }
    @Test
    @DisplayName("Obtenir évaluation soumise par GET /evaluations/milieu/{studentId} - BadRequestException")
    void getSubmittedCompanyEvaluationBadRequest() throws Exception {
        when(evaluationService.getSubmittedCompanyEvaluation(eq(email), eq(1L)))
                .thenThrow(new BadRequestException("Aucun contrat actif"));
        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/milieu/1")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /evaluations/etudiant/{studentId} - Success")
    void getSubmittedStudentEvaluationSuccess() throws Exception {
        when(evaluationService.getSubmittedStudentEvaluation(eq(email), eq(2L)))
                .thenReturn(studentEvaluationDTO());

        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/etudiant/2")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluationId").value(5));
    }

    @Test
    @DisplayName("GET /evaluations/etudiant/{studentId} - NotFoundException")
    void getSubmittedStudentEvaluationNotFound() throws Exception {
        when(evaluationService.getSubmittedStudentEvaluation(eq(email), eq(2L)))
                .thenThrow(new NotFoundException("Aucune évaluation trouvée pour cet étudiant."));

        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/etudiant/2")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /evaluations/etudiant/{studentId} - BadRequestException")
    void getSubmittedStudentEvaluationBadRequest() throws Exception {
        when(evaluationService.getSubmittedStudentEvaluation(eq(email), eq(2L)))
                .thenThrow(new BadRequestException("Aucun contrat en cours (EXECUTED) trouvé pour cet étudiant."));

        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/etudiant/2")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isBadRequest());
    }


    @Test
    @DisplayName("GET /evaluations/milieu/{studentId} sans en-tête Authorization transmet un courriel null au service")
    void sansHeaderAuthorization_courrielNull() throws Exception {
        when(evaluationService.getSubmittedCompanyEvaluation(isNull(), eq(1L)))
                .thenThrow(new NotFoundException("Professeur introuvable."));

        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/milieu/1"))
                .andExpect(status().isNotFound());

        verify(evaluationService).getSubmittedCompanyEvaluation(isNull(), eq(1L));
        verifyNoInteractions(jwtTokenProvider);
    }

    @Test
    @DisplayName("GET /evaluations/etudiant/{studentId} avec un en-tête sans 'Bearer ' transmet un courriel null")
    void headerSansBearer_courrielNull() throws Exception {
        when(evaluationService.getSubmittedStudentEvaluation(isNull(), eq(2L)))
                .thenThrow(new NotFoundException("Employeur introuvable."));

        mockMvc.perform(MockMvcRequestBuilders.get("/evaluations/etudiant/2")
                        .header("Authorization", jwt))
                .andExpect(status().isNotFound());

        verify(evaluationService).getSubmittedStudentEvaluation(isNull(), eq(2L));
    }
}
