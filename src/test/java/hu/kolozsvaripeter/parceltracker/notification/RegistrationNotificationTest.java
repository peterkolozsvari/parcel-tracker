package hu.kolozsvaripeter.parceltracker.notification;

import hu.kolozsvaripeter.parceltracker.domain.User;
import hu.kolozsvaripeter.parceltracker.dto.incoming.CreateUserCommandDto;
import hu.kolozsvaripeter.parceltracker.exception.DuplicateEmailException;
import hu.kolozsvaripeter.parceltracker.repository.*;
import hu.kolozsvaripeter.parceltracker.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegistrationNotificationTest {
    final UserRepository users = mock(UserRepository.class);
    final PasswordEncoder encoder = mock(PasswordEncoder.class);
    final NotificationService notifications = mock(NotificationService.class);
    final UserService service = new UserService(users, encoder, mock(AddressRepository.class), notifications);
    final CreateUserCommandDto command = new CreateUserCommandDto("New User", "new@example.test", "Test-only-42!", null);

    @Test void successfulRegistrationQueuesWelcomeForTheCreatedUser() {
        when(encoder.encode(command.password())).thenReturn("hashed-password");
        service.createUser(command);
        var order = inOrder(users, notifications);
        order.verify(users).save(any(User.class));
        order.verify(notifications).registrationSucceeded(command.email(), command.fullName());
    }
    @Test void duplicateRegistrationDoesNotQueueEmail() {
        when(users.existsByEmailIgnoreCase(command.email())).thenReturn(true);
        assertThrows(DuplicateEmailException.class, () -> service.createUser(command));
        verifyNoInteractions(notifications, encoder);
        verify(users, never()).save(any(User.class));
    }
    @Test void persistenceFailureDoesNotQueueWelcome() {
        when(users.save(any(User.class))).thenThrow(new IllegalStateException("Database unavailable"));
        assertThrows(IllegalStateException.class, () -> service.createUser(command));
        verifyNoInteractions(notifications);
    }
}
