
package orgcom.onboarding.example.candidateonboarding;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements CommandLineRunner {

    private final AuthService authService;
    private final AppUserRepository appUserRepository;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    public AdminInitializer(AuthService authService, AppUserRepository appUserRepository,
                            org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {
        this.authService = authService;
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        try {
            AppUser admin = appUserRepository.findByUsername("admin").orElse(null);
            if (admin != null) {
                admin.setPassword(passwordEncoder.encode("admin@123"));
                admin.setRole("ADMIN");
                admin.setEnabled(true);
                appUserRepository.save(admin);
                System.out.println("Admin credentials synchronized.");
                return;
            }
            authService.createUser(
                    "admin",
                    "admin@123",
                    "ADMIN",
                    null
            );

            System.out.println("Admin account created successfully.");

        } catch (RuntimeException exception) {
            System.out.println("Admin account already exists.");
        }
    }
}
