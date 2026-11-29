package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.model.Notification;
import com.lacouf.rsbjwt.model.utilisateur.Utilisateur;
import com.lacouf.rsbjwt.presentation.notification.NotificationController;
import com.lacouf.rsbjwt.repository.NotificationRepository;
import com.lacouf.rsbjwt.service.UtilisateurService;
import com.lacouf.rsbjwt.service.dto.NotificationDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    private static final String EMAIL = "alice@mail.com";
    private static final Long USER_ID = 1L;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private UtilisateurService utilisateurService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private NotificationController controller;

    private Utilisateur utilisateur;

    @BeforeEach
    void setUp() throws Exception {
        utilisateur = mock(Utilisateur.class);
        lenient().when(utilisateur.getId()).thenReturn(USER_ID);
        lenient().when(authentication.getName()).thenReturn(EMAIL);
        lenient().when(utilisateurService.findEntityByEmail(EMAIL)).thenReturn(utilisateur);
    }

    private Notification notificationPour(Utilisateur destinataire) {
        Notification notification = mock(Notification.class);
        lenient().when(notification.getDestinataire()).thenReturn(destinataire);
        return notification;
    }

    private Utilisateur autreUtilisateur() {
        Utilisateur autre = mock(Utilisateur.class);
        when(autre.getId()).thenReturn(2L);
        return autre;
    }


    @Test
    @DisplayName("mine() retourne les notifications non lues de l'utilisateur connecté")
    void mine_retourneNotificationsNonLues() throws Exception {
        Notification n1 = mock(Notification.class);
        Notification n2 = mock(Notification.class);
        NotificationDTO dto1 = mock(NotificationDTO.class);
        NotificationDTO dto2 = mock(NotificationDTO.class);
        when(notificationRepository.findByDestinataireIdAndLueFalseOrderByCreatedAtDesc(USER_ID))
                .thenReturn(List.of(n1, n2));

        try (MockedStatic<NotificationDTO> mocked = mockStatic(NotificationDTO.class)) {
            mocked.when(() -> NotificationDTO.of(n1)).thenReturn(dto1);
            mocked.when(() -> NotificationDTO.of(n2)).thenReturn(dto2);

            List<NotificationDTO> result = controller.mine(authentication);

            assertEquals(List.of(dto1, dto2), result);
        }
    }

    @Test
    @DisplayName("mine() retourne une liste vide s'il n'y a aucune notification non lue")
    void mine_aucuneNotification_listeVide() throws Exception {
        when(notificationRepository.findByDestinataireIdAndLueFalseOrderByCreatedAtDesc(USER_ID))
                .thenReturn(List.of());

        assertTrue(controller.mine(authentication).isEmpty());
    }

    @Test
    @DisplayName("mine() propage NotFoundException si l'utilisateur est introuvable")
    void mine_utilisateurIntrouvable_propageException() throws Exception {
        when(utilisateurService.findEntityByEmail(EMAIL))
                .thenThrow(new com.lacouf.rsbjwt.exception.NotFoundException("Utilisateur not found"));

        assertThrows(com.lacouf.rsbjwt.exception.NotFoundException.class,
                () -> controller.mine(authentication));

        verifyNoInteractions(notificationRepository);
    }


    @Test
    @DisplayName("markRead() marque la notification comme lue et la sauvegarde")
    void markRead_notificationDeLUtilisateur_marqueLue() throws Exception {
        Notification notification = notificationPour(utilisateur);
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(notification));

        ResponseEntity<Void> response = controller.markRead(5L, authentication);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(notification).setLue(true);
        verify(notificationRepository).save(notification);
    }

    @Test
    @DisplayName("markRead() ne fait rien si la notification n'existe pas")
    void markRead_notificationInexistante_neFaitRien() throws Exception {
        when(notificationRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseEntity<Void> response = controller.markRead(99L, authentication);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(notificationRepository, never()).save(any());
    }

    @Test
    @DisplayName("markRead() ne fait rien si la notification n'a pas de destinataire")
    void markRead_sansDestinataire_neFaitRien() throws Exception {
        Notification notification = notificationPour(null);
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(notification));

        ResponseEntity<Void> response = controller.markRead(5L, authentication);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(notification, never()).setLue(anyBoolean());
        verify(notificationRepository, never()).save(any());
    }

    @Test
    @DisplayName("markRead() ne fait rien si la notification appartient à un autre utilisateur")
    void markRead_notificationDUnAutre_neFaitRien() throws Exception {
        Notification notification = notificationPour(autreUtilisateur());
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(notification));

        ResponseEntity<Void> response = controller.markRead(5L, authentication);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(notification, never()).setLue(anyBoolean());
        verify(notificationRepository, never()).save(any());
    }
}