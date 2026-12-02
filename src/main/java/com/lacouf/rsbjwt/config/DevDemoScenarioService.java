package com.lacouf.rsbjwt.config;

import com.lacouf.rsbjwt.model.document.CV;
import com.lacouf.rsbjwt.model.contract.Contract;
import com.lacouf.rsbjwt.model.utilisateur.Disciplines;
import com.lacouf.rsbjwt.model.entrevue.Entrevue;
import com.lacouf.rsbjwt.model.utilisateur.Employeur;
import com.lacouf.rsbjwt.model.utilisateur.Etudiant;
import com.lacouf.rsbjwt.model.utilisateur.Gestionnaire;
import com.lacouf.rsbjwt.model.entrevue.ModeEntrevue;
import com.lacouf.rsbjwt.model.document.OffreDeStage;
import com.lacouf.rsbjwt.model.utilisateur.Professeur;
import com.lacouf.rsbjwt.model.contract.StatutContrat;
import com.lacouf.rsbjwt.model.entrevue.StatutConvocationEntrevue;
import com.lacouf.rsbjwt.model.StatutValidation;
import com.lacouf.rsbjwt.model.utilisateur.StatutRechercheEtudiant;
import com.lacouf.rsbjwt.model.utilisateur.Utilisateur;
import com.lacouf.rsbjwt.model.ApplicationStage;
import com.lacouf.rsbjwt.event.NotificationEvent;
import com.lacouf.rsbjwt.model.auth.Role;
import com.lacouf.rsbjwt.repository.ApplicationStageRepository;
import com.lacouf.rsbjwt.repository.ContratRepository;
import com.lacouf.rsbjwt.repository.DocumentRepository;
import com.lacouf.rsbjwt.repository.EntrevueRepository;
import com.lacouf.rsbjwt.repository.UtilisateurRepository;
import com.lacouf.rsbjwt.service.SseService;
import com.lacouf.rsbjwt.service.util.SessionUtil;
import com.lacouf.rsbjwt.service.util.NotificationType;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@Profile("dev")
@RequiredArgsConstructor
@Slf4j
public class DevDemoScenarioService {
    private static final String OFFER_FILE_PREFIX = "demo-offre-stage-";
    private static final String CV_RESOURCE = "demo/cv/camille-gagnon-cv.pdf";
    private static final String SECOND_STUDENT_CV_RESOURCE = "demo/cv/Pascal_Carbonneau_CV_2026.pdf";
    private static final int DEMO_APPLICATION_COUNT = 3;
    private static final long DELAYED_NOTIFICATIONS_DELAY_SECONDS = 5;

    private record DemoOffer(
            Disciplines discipline,
            String position,
            String description,
            String address,
            double salary
    ) {
    }

    private static final List<DemoOffer> DEMO_OFFERS = List.of(
            new DemoOffer(
                    Disciplines.INFORMATIQUE,
                    "Stagiaire développeur web",
                    "Participez au développement de fonctionnalités web avec Java, Spring Boot et React, au sein d'une équipe produit qui vous accompagnera pendant toute la durée du stage.",
                    "Montréal, Québec",
                    21.50
            ),
            new DemoOffer(
                    Disciplines.INFORMATIQUE,
                    "Stagiaire développeur logiciel",
                    "Travaillez sur des services backend, des tests automatisés et des intégrations API avec une équipe de développement agile.",
                    "Montréal, Québec",
                    22.00
            ),
            new DemoOffer(
                    Disciplines.INFORMATIQUE,
                    "Stagiaire assurance qualité",
                    "Préparez des scénarios de test, analysez les résultats et collaborez avec les développeurs pour améliorer la qualité du produit.",
                    "Montréal, Québec",
                    20.75
            ),
            new DemoOffer(
                    Disciplines.INFORMATIQUE,
                    "Stagiaire analyste de données",
                    "Nettoyez des jeux de données, construisez des tableaux de bord et présentez des constats utiles aux équipes produit et opérations.",
                    "Montréal, Québec",
                    21.25
            ),
            new DemoOffer(
                    Disciplines.INFORMATIQUE,
                    "Stagiaire en cybersécurité",
                    "Participez à la revue des alertes, à la documentation des contrôles et à l'amélioration des pratiques de sécurité de l'organisation.",
                    "Montréal, Québec",
                    22.50
            ),
            new DemoOffer(
                    Disciplines.INFORMATIQUE,
                    "Stagiaire support TI",
                    "Répondez aux demandes des utilisateurs, documentez les solutions et contribuez à l'amélioration de l'expérience technologique interne.",
                    "Montréal, Québec",
                    20.00
            ),
            new DemoOffer(
                    Disciplines.INFIRMIERE,
                    "Stagiaire en soins infirmiers",
                    "Accompagnez l'équipe clinique dans un environnement d'apprentissage encadré auprès d'une clientèle diversifiée.",
                    "Laval, Québec",
                    20.00
            ),
            new DemoOffer(
                    Disciplines.ARCHITECTURE,
                    "Stagiaire en architecture",
                    "Contribuez à la préparation de plans, de maquettes et de dossiers de présentation pour des projets résidentiels et commerciaux.",
                    "Montréal, Québec",
                    19.50
            ),
            new DemoOffer(
                    Disciplines.ADMINISTRATION,
                    "Stagiaire en administration",
                    "Soutenez les opérations quotidiennes, la préparation de rapports et la coordination des activités administratives.",
                    "Longueuil, Québec",
                    18.75
            ),
            new DemoOffer(
                    Disciplines.COMPTABILITE,
                    "Stagiaire en comptabilité",
                    "Aidez à la préparation des rapprochements bancaires, au suivi des factures et à la production de rapports financiers.",
                    "Brossard, Québec",
                    20.25
            ),
            new DemoOffer(
                    Disciplines.EDUCATION,
                    "Stagiaire en éducation",
                    "Participez à la préparation d'activités pédagogiques et accompagnez les élèves avec une équipe-école expérimentée.",
                    "Terrebonne, Québec",
                    19.00
            ),
            new DemoOffer(
                    Disciplines.GENIE_CIVIL,
                    "Stagiaire en génie civil",
                    "Appuyez les chargés de projet dans le suivi de chantier, la lecture de plans et la préparation de rapports techniques.",
                    "Repentigny, Québec",
                    23.00
            ),
            new DemoOffer(
                    Disciplines.MARKETING,
                    "Stagiaire en marketing numérique",
                    "Contribuez à la création de contenu, à l'analyse des campagnes et à l'amélioration de la présence numérique de l'entreprise.",
                    "Montréal, Québec",
                    19.75
            ),
            new DemoOffer(
                    Disciplines.DESIGN_GRAPHIQUE,
                    "Stagiaire en design graphique",
                    "Concevez des visuels pour les communications numériques et imprimées en collaboration avec l'équipe marketing.",
                    "Montréal, Québec",
                    19.25
            )
    );

    private final DocumentRepository documentRepository;
    private final ApplicationStageRepository applicationStageRepository;
    private final ContratRepository contratRepository;
    private final EntrevueRepository interviewRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void prepareStudentScenario() {
        Utilisateur student = utilisateurRepository.findByEmail(DevDemoAccounts.forRole(com.lacouf.rsbjwt.model.auth.Role.ETUDIANT).email());
        Utilisateur employer = utilisateurRepository.findByEmail(DevDemoAccounts.forRole(com.lacouf.rsbjwt.model.auth.Role.EMPLOYEUR).email());

        if (!(student instanceof Etudiant etudiant)) {
            throw new IllegalStateException("Le compte étudiant de démonstration est introuvable.");
        }
        if (!(employer instanceof Employeur employeur)) {
            throw new IllegalStateException("Le compte employeur de démonstration est introuvable.");
        }

        prepareValidatedCv(etudiant);
        List<OffreDeStage> offers = prepareValidatedOffers(employeur);
        prepareDemoApplications(etudiant, offers);
        prepareAcceptedStudentWithoutContract(etudiant, offers);
        prepareDemoInterviews(etudiant, employeur, offers);
    }

    @Transactional
    public void prepareSignedContractStudentScenario() {
        prepareStudentScenario();

        Utilisateur sourceUser = utilisateurRepository.findByEmail(DevDemoAccounts.forRole(com.lacouf.rsbjwt.model.auth.Role.ETUDIANT).email());
        Utilisateur employerUser = utilisateurRepository.findByEmail(DevDemoAccounts.forRole(com.lacouf.rsbjwt.model.auth.Role.EMPLOYEUR).email());
        Utilisateur targetUser = utilisateurRepository.findByEmail(DevDemoAccounts.signedContractStudent().email());
        if (!(sourceUser instanceof Etudiant source) || !(employerUser instanceof Employeur employer)
                || !(targetUser instanceof Etudiant target)) {
            throw new IllegalStateException("Les comptes de démonstration pour le contrat signé sont introuvables.");
        }

        List<ApplicationStage> sourceApplications = applicationStageRepository.findByEtudiantId(source.getId());
        ApplicationStage accepted = sourceApplications.stream()
                .filter(application -> application.getStatutValidation() == StatutValidation.ACCEPTE)
                .findFirst().orElseThrow(() -> new IllegalStateException("La demande de stage acceptée de démonstration est introuvable."));
        OffreDeStage acceptedOffer = accepted.getOffreDeStage();

        Utilisateur professorUser = utilisateurRepository.findByEmail(DevDemoAccounts.forRole(com.lacouf.rsbjwt.model.auth.Role.PROFESSEUR).email());
        Utilisateur managerUser = utilisateurRepository.findByEmail(
                DevDemoAccounts.forRole(com.lacouf.rsbjwt.model.auth.Role.GESTIONNAIRE).email());
        if (!(professorUser instanceof Professeur professor) || !(managerUser instanceof Gestionnaire manager)) {
            throw new IllegalStateException("Les comptes professeur ou gestionnaire nécessaires sont introuvables.");
        }
        target.setDiscipline(source.getDiscipline());
        target.setStatutRecherche(StatutRechercheEtudiant.SIGNED_CONTRACT);
        target.setProfesseur(professor);
        utilisateurRepository.save(target);

        CV sourceCv = documentRepository.findByUtilisateur(source);
        if (sourceCv != null) {
            CV targetCv = documentRepository.findByUtilisateur(target);
            if (targetCv == null) {
                targetCv = CV.builder().fileName(sourceCv.getFileName()).targetDiscipline(sourceCv.getTargetDiscipline())
                        .data(sourceCv.getData()).contentType(sourceCv.getContentType()).size(sourceCv.getSize())
                        .utilisateur(target).build();
            } else {
                targetCv.setFileName(sourceCv.getFileName());
                targetCv.setTargetDiscipline(sourceCv.getTargetDiscipline());
                targetCv.setData(sourceCv.getData());
                targetCv.setContentType(sourceCv.getContentType());
                targetCv.setSize(sourceCv.getSize());
            }
            targetCv.setStatut(sourceCv.getStatut());
            targetCv.setCommentaireRejet(sourceCv.getCommentaireRejet());
            documentRepository.save(targetCv);
        }

        for (ApplicationStage sourceApplication : sourceApplications) {
            ApplicationStage copy = applicationStageRepository
                    .findByEtudiantIdAndOffreDeStageId(target.getId(), sourceApplication.getOffreDeStage().getId())
                    .orElseGet(ApplicationStage::new);
            copy.setEtudiant(target);
            copy.setOffreDeStage(sourceApplication.getOffreDeStage());
            copy.setStatutValidation(sourceApplication.getStatutValidation());
            copy.setDateApplique(sourceApplication.getDateApplique());
            copy.setDateDecision(sourceApplication.getDateDecision());
            copy.setCommentaireRefus(sourceApplication.getCommentaireRefus());
            applicationStageRepository.save(copy);
        }

        LocalDateTime now = LocalDateTime.now().withNano(0);
        Contract contract = contratRepository.findByStudentIdAndInternshipOfferId(target.getId(), acceptedOffer.getId())
                .orElseGet(Contract::new);
        contract.setStudent(target);
        contract.setEmployer(employer);
        contract.setInternshipOffer(acceptedOffer);
        contract.setAdmin(manager);
        contract.setTeacher(professor);
        contract.setSupervisorName(acceptedOffer.getContactName() == null ? "Julien Roy" : acceptedOffer.getContactName());
        contract.setStartingDate(LocalDate.now().minusDays(7));
        contract.setEndingDate(LocalDate.now().plusMonths(3));
        contract.setSchedule("Du lundi au vendredi, de 9 h à 17 h");
        contract.setWeeklyHours(35);
        contract.setHourlySalary(acceptedOffer.getSalaire());
        contract.setInternshipLocation(acceptedOffer.getAdresseEntreprise());
        contract.setContractStatus(StatutContrat.EXECUTED);
        contract.setDateCreation(now.minusDays(5));
        contract.setStudentSignedAt(now.minusDays(4));
        contract.setEmployerSignedAt(now.minusDays(3));
        contract.setManagerSignedAt(now.minusDays(2));
        Contract savedContract = contratRepository.save(contract);
        eventPublisher.publishEvent(NotificationEvent.evaluationStage(savedContract));

        // Préparer le 3e et 4e étudiant avec contrat signé
        Utilisateur thirdUser = utilisateurRepository.findByEmail(DevDemoAccounts.thirdStudent().email());
        Utilisateur fourthUser = utilisateurRepository.findByEmail(DevDemoAccounts.fourthStudent().email());
        if (sourceUser instanceof Etudiant source2 && thirdUser instanceof Etudiant third) {
            applySignedContractToTarget(source2, third, employer, manager, professor, acceptedOffer, now);
        }
        if (sourceUser instanceof Etudiant source3 && fourthUser instanceof Etudiant fourth) {
            applySignedContractToTarget(source3, fourth, employer, manager, professor, acceptedOffer, now);
        }
        eventPublisher.publishEvent(NotificationEvent.nouvelleEvaluationStage(savedContract));
    }

    @Transactional
    public void prepareExtraOffersScenario() {
        Utilisateur employerUser = utilisateurRepository.findByEmail(
                DevDemoAccounts.forRole(com.lacouf.rsbjwt.model.auth.Role.EMPLOYEUR).email());
        if (!(employerUser instanceof Employeur employer)) {
            throw new IllegalStateException("Le compte employeur de démonstration est introuvable.");
        }

        String nextSession = SessionUtil.getNextSession(LocalDate.now());
        // Les offres de démonstration suivent automatiquement la prochaine session.
        createExtraOffer(employer, nextSession, StatutValidation.EN_ATTENTE,
                Disciplines.INFORMATIQUE, "Stagiaire DevOps",
                "Participez à la mise en place de pipelines CI/CD et à l'automatisation des déploiements.",
                "Montréal, Québec", 23.00, "demo-offre-stage-15.pdf");

        createExtraOffer(employer, nextSession, StatutValidation.EN_ATTENTE,
                Disciplines.MARKETING, "Stagiaire marketing de contenu",
                "Rédigez des articles, gérez les réseaux sociaux et analysez les performances des campagnes.",
                "Montréal, Québec", 20.50, "demo-offre-stage-16.pdf");

        createExtraOffer(employer, nextSession, StatutValidation.EN_ATTENTE,
                Disciplines.DESIGN_GRAPHIQUE, "Stagiaire UX/UI design",
                "Concevez des maquettes et participez aux tests utilisateurs pour améliorer l'expérience produit.",
                "Montréal, Québec", 21.00, "demo-offre-stage-17.pdf");

        createExtraOffer(employer, nextSession, StatutValidation.VALIDE,
                Disciplines.ADMINISTRATION, "Stagiaire en gestion de projets",
                "Soutenez la coordination des projets internes et la préparation des livrables.",
                "Laval, Québec", 19.75, "demo-offre-stage-04.pdf");

        createExtraOffer(employer, nextSession, StatutValidation.VALIDE,
                Disciplines.COMPTABILITE, "Stagiaire en finances",
                "Assistez l'équipe finance dans la préparation des états financiers et le suivi budgétaire.",
                "Longueuil, Québec", 20.00, "demo-offre-stage-05.pdf");

        createExtraOffer(employer, "H26", StatutValidation.VALIDE,
                Disciplines.INFORMATIQUE, "Stagiaire développeur mobile",
                "Contribuez au développement d'une application mobile Android/iOS avec React Native.",
                "Montréal, Québec", 22.50, "demo-offre-stage-18.pdf");

        createExtraOffer(employer, "H26", StatutValidation.VALIDE,
                Disciplines.GENIE_CIVIL, "Stagiaire en génie civil",
                "Assistez les ingénieurs dans le suivi de projets d'infrastructure et la rédaction de rapports.",
                "Repentigny, Québec", 23.50, "demo-offre-stage-19.pdf");

        createExtraOffer(employer, "H26", StatutValidation.VALIDE,
                Disciplines.EDUCATION, "Stagiaire en formation et développement",
                "Concevez des modules de formation en ligne et animez des ateliers internes.",
                "Terrebonne, Québec", 19.50, "demo-offre-stage-20.pdf");

        createExtraOffer(employer, "H26", StatutValidation.VALIDE,
                Disciplines.INFORMATIQUE, "Stagiaire en intelligence artificielle",
                "Explorez des jeux de données, entraînez des modèles et contribuez à des projets ML en production.",
                "Montréal, Québec", 24.00, "demo-offre-stage-21.pdf");

        createExtraOffer(employer, "H26", StatutValidation.VALIDE,
                Disciplines.ARCHITECTURE, "Stagiaire en architecture durable",
                "Participez à la conception de bâtiments écoresponsables et à la préparation de dossiers de soumission.",
                "Montréal, Québec", 20.25, "demo-offre-stage-22.pdf");
    }

    private void createExtraOffer(Employeur employer, String session, StatutValidation statut,
                                  Disciplines discipline, String position, String description,
                                  String address, double salary, String pdfFileName) {
        String uniqueFileName = session + "-extra-" + pdfFileName;

        boolean alreadyExists = documentRepository.findOffersByEmployer(employer).stream()
                .anyMatch(o -> uniqueFileName.equals(o.getFileName()));
        if (alreadyExists) return;

        byte[] pdfData = readDemoPdf("demo/offres/" + pdfFileName);
        LocalDate startDate = LocalDate.now().plusDays(14);

        OffreDeStage offer = OffreDeStage.builder()
                .fileName(uniqueFileName)
                .data(pdfData)
                .contentType("application/pdf")
                .size(pdfData.length)
                .employeur(employer)
                .session(session)
                .build();

        offer.setUtilisateur(employer);
        offer.setEmployeur(employer);
        offer.setTargetDiscipline(discipline);
        offer.setNomEntreprise(employer.getNomCompagnie());
        offer.setPosition(position);
        offer.setDescriptionPosition(description);
        offer.setDateDebutStage(startDate);
        offer.setDateFinStage(startDate.plusMonths(4));
        offer.setAdresseEntreprise(address);
        offer.setSalaire(salary);
        offer.setContactName("Julien Roy");
        offer.setContactPhone("+1 514 555-0187");
        offer.setStatut(statut);
        offer.setCommentaireRejet(null);
        offer.setUpdatedAt(LocalDateTime.now());

        documentRepository.save(offer);
    }

    private void prepareValidatedCv(Etudiant student) {
        prepareValidatedCv(student, CV_RESOURCE, "camille-gagnon-cv.pdf");
    }

    private void prepareValidatedCv(Etudiant student, String cvResource, String fileName) {
        byte[] cvData = readDemoPdf(cvResource);
        CV cv = documentRepository.findByUtilisateur(student);
        if (cv == null) {
            cv = CV.builder()
                    .fileName(fileName)
                    .targetDiscipline(student.getDiscipline())
                    .data(cvData)
                    .contentType("application/pdf")
                    .size(cvData.length)
                    .utilisateur(student)
                    .build();
        } else {
            cv.setFileName(fileName);
            cv.setTargetDiscipline(student.getDiscipline());
            cv.setData(cvData);
            cv.setContentType("application/pdf");
            cv.setSize(cvData.length);
        }
        cv.setStatut(StatutValidation.VALIDE);
        cv.setCommentaireRejet(null);
        documentRepository.save(cv);
    }

    private List<OffreDeStage> prepareValidatedOffers(Employeur employer) {
        List<OffreDeStage> existingOffers = documentRepository.findOffersByEmployer(employer);
        List<OffreDeStage> preparedOffers = new ArrayList<>();
        LocalDate firstStartDate = LocalDate.now().plusDays(7);

        for (int index = 0; index < DEMO_OFFERS.size(); index++) {
            String fileName = OFFER_FILE_PREFIX + String.format("%02d.pdf", index + 1);
            byte[] offerPdf = readDemoPdf("demo/offres/" + fileName);
            DemoOffer demoOffer = DEMO_OFFERS.get(index);
            LocalDate startDate = firstStartDate.plusDays(index * 3L);
            OffreDeStage offer = existingOffers.stream()
                    .filter(existing -> fileName.equals(existing.getFileName()))
                    .findFirst()
                    .orElse(null);
            if (offer == null) {
                offer = OffreDeStage.builder()
                        .fileName(fileName)
                        .data(offerPdf)
                        .contentType("application/pdf")
                        .size(offerPdf.length)
                        .employeur(employer)
                        .session(SessionUtil.getCurrentSession())
                        .build();
            }
            offer.setUtilisateur(employer);
            offer.setEmployeur(employer);
            offer.setTargetDiscipline(demoOffer.discipline());
            offer.setNomEntreprise(employer.getNomCompagnie());
            offer.setPosition(demoOffer.position());
            offer.setDescriptionPosition(demoOffer.description());
            offer.setDateDebutStage(startDate);
            offer.setDateFinStage(startDate.plusMonths(3));
            offer.setAdresseEntreprise(demoOffer.address());
            offer.setSalaire(demoOffer.salary());
            offer.setContactName("Julien Roy");
            offer.setContactPhone("+1 514 555-0187");
            offer.setStatut(StatutValidation.VALIDE);
            offer.setCommentaireRejet(null);
            offer.setData(offerPdf);
            offer.setContentType("application/pdf");
            offer.setSize(offerPdf.length);
            offer.setUpdatedAt(LocalDateTime.now());
            preparedOffers.add(documentRepository.save(offer));
        }

        return preparedOffers;
    }

    private byte[] readDemoPdf(String resourcePath) {
        try (InputStream resource = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (resource == null) {
                throw new IllegalStateException("PDF de démonstration introuvable: " + resourcePath);
            }
            return resource.readAllBytes();
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de lire le PDF de démonstration: " + resourcePath, exception);
        }
    }

    private void prepareDemoApplications(Etudiant student, List<OffreDeStage> offers) {
        applicationStageRepository.findByEtudiantId(student.getId()).stream()
                .filter(application -> application.getOffreDeStage() == null
                        || application.getOffreDeStage().getTargetDiscipline() != student.getDiscipline())
                .forEach(applicationStageRepository::delete);

        List<OffreDeStage> demoApplicationOffers = offers.stream()
                .filter(offer -> offer.getTargetDiscipline() == student.getDiscipline())
                .limit(DEMO_APPLICATION_COUNT)
                .toList();

        for (int index = 0; index < demoApplicationOffers.size(); index++) {
            OffreDeStage offer = demoApplicationOffers.get(index);
            ApplicationStage application = applicationStageRepository
                    .findByEtudiantIdAndOffreDeStageId(student.getId(), offer.getId())
                    .orElseGet(ApplicationStage::new);

            application.setEtudiant(student);
            application.setOffreDeStage(offer);

            if (index == 1) {
                application.setStatutValidation(StatutValidation.ACCEPTE);
                application.setCommentaireRefus(null);
                application.setDateDecision(LocalDateTime.now().minusDays(7));
            } else if (index == 2) {
                application.setStatutValidation(StatutValidation.REJETE);
                application.setCommentaireRefus("Le profil ne correspond pas entièrement aux besoins actuels.");
                application.setDateDecision(LocalDateTime.now().minusDays(5));
            } else {
                application.setStatutValidation(StatutValidation.EN_ATTENTE);
                application.setCommentaireRefus(null);
                application.setDateDecision(null);
            }

            applicationStageRepository.save(application);
        }

        student.setStatutRecherche(StatutRechercheEtudiant.INTERNSHIP_FOUND);
        utilisateurRepository.save(student);
    }

    private void prepareAcceptedStudentWithoutContract(Etudiant student, List<OffreDeStage> offers) {
        OffreDeStage offer = offers.stream()
                .filter(candidate -> candidate.getTargetDiscipline() == student.getDiscipline())
                .skip(1)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("L'offre démo acceptée est introuvable."));

        ApplicationStage acceptedApplication = applicationStageRepository
                .findByEtudiantIdAndOffreDeStageId(student.getId(), offer.getId())
                .orElseThrow(() -> new IllegalStateException("La candidature démo acceptée est introuvable."));

        if (acceptedApplication.getStatutValidation() != StatutValidation.ACCEPTE) {
            throw new IllegalStateException("La candidature démo doit être acceptée.");
        }

        contratRepository.findByStudentIdAndInternshipOfferId(student.getId(), offer.getId())
                .ifPresent(contratRepository::delete);
    }

    private void prepareDemoInterviews(Etudiant student, Employeur employer, List<OffreDeStage> offers) {
        List<OffreDeStage> studentOffers = offers.stream()
                .filter(offer -> offer.getTargetDiscipline() == student.getDiscipline())
                .toList();

        if (studentOffers.isEmpty()) return;

        OffreDeStage pendingOffer = studentOffers.get(0);
        Entrevue pendingInterview = interviewRepository
                .findByStudentIdAndInternshipOfferId(student.getId(), pendingOffer.getId())
                .orElseGet(Entrevue::new);
        pendingInterview.setStudent(student);
        pendingInterview.setEmployer(employer);
        pendingInterview.setInternshipOffer(pendingOffer);
        pendingInterview.setDateInterview(LocalDateTime.now()
                .plusDays(4)
                .withHour(10)
                .withMinute(30)
                .withSecond(0)
                .withNano(0));
        pendingInterview.setModeInterview(ModeEntrevue.VIDEO_CALL);
        pendingInterview.setLocationOrLink("https://meet.google.com/demo-inseek");
        pendingInterview.setMessage("Nous avons hâte de discuter de votre expérience et du stage avec vous.");
        pendingInterview.setInterviewInvitationStatus(StatutConvocationEntrevue.PENDING);
        pendingInterview.setInvitationResponseDate(null);
        pendingInterview.setMessageWhenRejected(null);
        interviewRepository.save(pendingInterview);

        if (studentOffers.size() < 2) return;

        OffreDeStage acceptedOffer = studentOffers.get(1);
        Entrevue acceptedInterview = interviewRepository
                .findByStudentIdAndInternshipOfferId(student.getId(), acceptedOffer.getId())
                .orElseGet(Entrevue::new);
        acceptedInterview.setStudent(student);
        acceptedInterview.setEmployer(employer);
        acceptedInterview.setInternshipOffer(acceptedOffer);
        acceptedInterview.setDateInterview(LocalDateTime.now()
                .minusDays(8)
                .withHour(14)
                .withMinute(0)
                .withSecond(0)
                .withNano(0));
        acceptedInterview.setModeInterview(ModeEntrevue.IN_PERSON);
        acceptedInterview.setLocationOrLink("Bureau 304, 7250 rue du Mile End, Montréal");
        acceptedInterview.setMessage("Merci pour votre disponibilité. Au plaisir de vous rencontrer.");
        acceptedInterview.setInterviewInvitationStatus(StatutConvocationEntrevue.ACCEPTED);
        acceptedInterview.setInvitationResponseDate(LocalDateTime.now().minusDays(10));
        acceptedInterview.setMessageWhenRejected(null);
        interviewRepository.save(acceptedInterview);

        student.setDateInterview(pendingInterview.getDateInterview());
        utilisateurRepository.save(student);
    }

    private void applySignedContractToTarget(Etudiant source, Etudiant target, Employeur employer,
                                             Gestionnaire manager, Professeur professor,
                                             OffreDeStage acceptedOffer, LocalDateTime now) {
        target.setDiscipline(source.getDiscipline());
        target.setStatutRecherche(StatutRechercheEtudiant.SIGNED_CONTRACT);
        target.setProfesseur(professor);
        utilisateurRepository.save(target);

        CV sourceCv = documentRepository.findByUtilisateur(source);
        if (sourceCv != null) {
            CV targetCv = documentRepository.findByUtilisateur(target);
            if (targetCv == null) {
                targetCv = CV.builder()
                        .fileName(sourceCv.getFileName())
                        .targetDiscipline(sourceCv.getTargetDiscipline())
                        .data(sourceCv.getData())
                        .contentType(sourceCv.getContentType())
                        .size(sourceCv.getSize())
                        .utilisateur(target)
                        .build();
            } else {
                targetCv.setFileName(sourceCv.getFileName());
                targetCv.setTargetDiscipline(sourceCv.getTargetDiscipline());
                targetCv.setData(sourceCv.getData());
                targetCv.setContentType(sourceCv.getContentType());
                targetCv.setSize(sourceCv.getSize());
            }
            targetCv.setStatut(sourceCv.getStatut());
            targetCv.setCommentaireRejet(sourceCv.getCommentaireRejet());
            documentRepository.save(targetCv);
        }

        List<ApplicationStage> sourceApplications = applicationStageRepository.findByEtudiantId(source.getId());
        for (ApplicationStage sourceApplication : sourceApplications) {
            ApplicationStage copy = applicationStageRepository
                    .findByEtudiantIdAndOffreDeStageId(target.getId(), sourceApplication.getOffreDeStage().getId())
                    .orElseGet(ApplicationStage::new);
            copy.setEtudiant(target);
            copy.setOffreDeStage(sourceApplication.getOffreDeStage());
            copy.setStatutValidation(sourceApplication.getStatutValidation());
            copy.setDateApplique(sourceApplication.getDateApplique());
            copy.setDateDecision(sourceApplication.getDateDecision());
            copy.setCommentaireRefus(sourceApplication.getCommentaireRefus());
            applicationStageRepository.save(copy);
        }

        Contract contract = contratRepository.findByStudentIdAndInternshipOfferId(target.getId(), acceptedOffer.getId())
                .orElseGet(Contract::new);
        contract.setStudent(target);
        contract.setEmployer(employer);
        contract.setInternshipOffer(acceptedOffer);
        contract.setAdmin(manager);
        contract.setTeacher(professor);
        contract.setSupervisorName(acceptedOffer.getContactName() == null ? "Julien Roy" : acceptedOffer.getContactName());
        contract.setStartingDate(LocalDate.now().minusDays(7));
        contract.setEndingDate(LocalDate.now().plusMonths(3));
        contract.setSchedule("Du lundi au vendredi, de 9 h à 17 h");
        contract.setWeeklyHours(35);
        contract.setHourlySalary(acceptedOffer.getSalaire());
        contract.setInternshipLocation(acceptedOffer.getAdresseEntreprise());
        contract.setContractStatus(StatutContrat.EXECUTED);
        contract.setDateCreation(now.minusDays(5));
        contract.setStudentSignedAt(now.minusDays(4));
        contract.setEmployerSignedAt(now.minusDays(3));
        contract.setManagerSignedAt(now.minusDays(2));
        Contract savedContract = contratRepository.save(contract);
        eventPublisher.publishEvent(NotificationEvent.evaluationStage(savedContract));
    }
}
