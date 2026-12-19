package com.finova.user;

import com.finova.exception.ResourceNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public User getById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentProfile(UUID userId) {
        return UserProfileResponse.from(getById(userId));
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = getById(userId);
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhone(request.phone().trim());
        user.setDateOfBirth(request.dateOfBirth());
        user.setAddressLine(request.addressLine() != null ? request.addressLine().trim() : null);
        user.setCity(request.city() != null ? request.city().trim() : null);
        user.setState(request.state() != null ? request.state().trim() : null);
        user.setPostalCode(request.postalCode() != null ? request.postalCode().trim() : null);
        if (request.country() != null && !request.country().isBlank()) {
            user.setCountry(request.country().trim());
        }
        if (request.darkMode() != null) {
            user.setDarkMode(request.darkMode());
        }
        if (request.emailNotifications() != null) {
            user.setEmailNotifications(request.emailNotifications());
        }
        User saved = userRepository.save(user);
        return UserProfileResponse.from(saved);
    }
}
