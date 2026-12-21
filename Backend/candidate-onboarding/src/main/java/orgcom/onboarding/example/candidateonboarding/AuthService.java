
package orgcom.onboarding.example.candidateonboarding;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder) {

        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Create a new Admin or Candidate account
    public AppUser createUser(
            String username,
            String rawPassword,
            String role,
            Long candidateId) {

        if (appUserRepository.existsByUsername(username)) {
            throw new RuntimeException("Username already exists");
        }

        AppUser user = new AppUser();

        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setCandidateId(candidateId);
        user.setEnabled(true);

        return appUserRepository.save(user);
    }

    // Validate user login
    public AppUser login(String username, String rawPassword) {

        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(() ->
                        new RuntimeException("Invalid username or password"));

        if (!user.isEnabled()
                || !passwordEncoder.matches(
                rawPassword, user.getPassword())) {

            throw new RuntimeException("Invalid username or password");
        }

        return user;
    }

    public String resetCandidatePassword(Long candidateId, String temporaryPassword) {
        AppUser user = appUserRepository.findByCandidateId(candidateId)
                .orElseThrow(() -> new RuntimeException("Candidate account not found"));
        user.setPassword(passwordEncoder.encode(temporaryPassword));
        appUserRepository.save(user);
        return temporaryPassword;
    }
}
