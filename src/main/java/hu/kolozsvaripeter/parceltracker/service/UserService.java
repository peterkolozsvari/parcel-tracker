package hu.kolozsvaripeter.parceltracker.service;

import hu.kolozsvaripeter.parceltracker.domain.Address;
import hu.kolozsvaripeter.parceltracker.domain.User;
import hu.kolozsvaripeter.parceltracker.dto.incoming.CreateUserCommandDto;
import hu.kolozsvaripeter.parceltracker.dto.incoming.UpdateUserProfileDto;
import hu.kolozsvaripeter.parceltracker.dto.outgoing.UserDetailsDto;
import hu.kolozsvaripeter.parceltracker.dto.outgoing.CourierListItemDto;
import hu.kolozsvaripeter.parceltracker.enums.Role;
import hu.kolozsvaripeter.parceltracker.exception.UserNotFoundException;
import hu.kolozsvaripeter.parceltracker.exception.DuplicateEmailException;
import hu.kolozsvaripeter.parceltracker.repository.AddressRepository;
import hu.kolozsvaripeter.parceltracker.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import hu.kolozsvaripeter.parceltracker.notification.NotificationService;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;


@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AddressRepository addressRepository;
    private final NotificationService notifications;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       AddressRepository addressRepository, NotificationService notifications) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.addressRepository = addressRepository;
        this.notifications = notifications;
    }


    public void createUser(CreateUserCommandDto command) {
        if (userRepository.existsByEmailIgnoreCase(command.email())) {
            throw new DuplicateEmailException();
        }

        String passwordHash = passwordEncoder.encode(command.password());

        User user = new User(
                command.email(),
                passwordHash,
                command.fullName(),
                command.phoneNumber(),
                Role.CUSTOMER
        );

        userRepository.save(user);
        notifications.registrationSucceeded(user.getEmail(), user.getFullName());
    }

    @Transactional(readOnly = true)
    public List<CourierListItemDto> getActiveCouriers(String email) {
        User admin = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UserNotFoundException("User not found with email: " + email));
        if (!admin.isActive() || admin.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Access denied");
        }
        return userRepository.findAllByRoleAndActiveTrueOrderByFullNameAscIdAsc(Role.COURIER)
                .stream().map(user -> new CourierListItemDto(user.getId(), user.getFullName())).toList();
    }

    @Transactional(readOnly = true)
    public UserDetailsDto getUserById(Long id, String email) {
        User user = findAccessibleUser(id, email);

        return new UserDetailsDto(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getRole(),
                user.isActive()
        );
    }

    public void updateUser(Long id, UpdateUserProfileDto command, String email) {
        User user = findAccessibleUser(id, email);

        Address address = user.getAddress();

        if (address == null) {
            address = new Address();
        }

        if (command.fullName() != null) {
            user.setFullName(command.fullName());
        }
        if (command.phoneNumber() != null) {
            user.setPhoneNumber(command.phoneNumber());
        }

        if (command.address() != null) {
            address.setCountry(command.address().country());
            address.setPostalCode(command.address().postalCode());
            address.setCity(command.address().city());
            address.setStreet(command.address().street());
            address.setHouseNumber(command.address().houseNumber());
            address.setDoor(command.address().door());
            user.setAddress(addressRepository.save(address));
        }

        userRepository.save(user);
    }

    private User findAccessibleUser(Long id, String email) {
        User actor = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UserNotFoundException("User not found with email: " + email));
        if (!actor.isActive() || (actor.getRole() != Role.ADMIN && !actor.getId().equals(id))) {
            throw new AccessDeniedException("Access denied");
        }
        return actor.getId().equals(id) ? actor : userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));
    }
}

