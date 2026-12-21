
package orgcom.onboarding.example.candidateonboarding;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/candidates")
@CrossOrigin(origins = "http://localhost:4200")
public class CandidateController {

    private final CandidateRepository candidateRepository;
    private final AuthService authService;
    private final AppUserRepository appUserRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    public CandidateController(
            CandidateRepository candidateRepository,
            AuthService authService,
            AppUserRepository appUserRepository) {

        this.candidateRepository = candidateRepository;
        this.authService = authService;
        this.appUserRepository = appUserRepository;
    }

    @PostMapping
    @Transactional
    public ResponseEntity<?> createCandidate(
            @RequestBody Candidate candidate, HttpSession session) {

        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("message", "Admin access required"));

        if (candidate.getFullName() == null
                || candidate.getEmail() == null
                || candidate.getContactNumber() == null
                || candidate.getFullName().isBlank()
                || candidate.getEmail().isBlank()
                || candidate.getContactNumber().isBlank()) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Please provide all candidate details."));
        }

        Candidate savedCandidate =
                candidateRepository.save(candidate);

        String username = generateUsername(candidate.getEmail());
        String password = generatePassword(savedCandidate);

        authService.createUser(
                username,
                password,
                "CANDIDATE",
                savedCandidate.getId()
        );

        return ResponseEntity.ok(Map.of(
                "message", "Candidate created successfully",
                "candidateId", savedCandidate.getId(),
                "fullName", savedCandidate.getFullName(),
                "email", savedCandidate.getEmail(),
                "username", username,
                "temporaryPassword", password
        ));
    }

    @GetMapping
    public ResponseEntity<?> getAllCandidates(HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("message", "Admin access required"));
        return ResponseEntity.ok(candidateRepository.findAll().stream().map(candidate -> Map.of(
                "id", candidate.getId(), "fullName", candidate.getFullName(), "email", candidate.getEmail(),
                "contactNumber", candidate.getContactNumber(), "username", appUserRepository.findByCandidateId(candidate.getId()).map(AppUser::getUsername).orElse("")
        )).toList());
    }

    @GetMapping("/me")
    public ResponseEntity<?> getMyProfile(HttpSession session) {
        if (!"CANDIDATE".equals(session.getAttribute("userRole"))) return ResponseEntity.status(403).build();
        Long id = (Long) session.getAttribute("candidateId");
        return candidateRepository.findById(id).<ResponseEntity<?>>map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<?> resetPassword(@PathVariable Long id, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("message", "Admin access required"));
        try {
            Candidate candidate = candidateRepository.findById(id).orElseThrow();
            String temporaryPassword = generatePassword(candidate);
            return ResponseEntity.ok(Map.of("temporaryPassword", authService.resetCandidatePassword(id, temporaryPassword)));
        }
        catch (RuntimeException e) { return ResponseEntity.notFound().build(); }
    }

    @PutMapping("/{id}/credentials")
    @Transactional
    public ResponseEntity<?> updateUsername(@PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("message", "Admin access required"));
        String username = body.get("username");
        if (username == null || !username.trim().matches("[A-Za-z0-9._@-]{3,50}"))
            return ResponseEntity.badRequest().body(Map.of("message", "Username must be 3–50 characters using letters, numbers, @, dots, underscores, or hyphens."));
        if (!candidateRepository.existsById(id)) return ResponseEntity.notFound().build();
        String normalized = username.trim();
        AppUser user = appUserRepository.findByCandidateId(id).orElse(null);
        if (appUserRepository.existsByUsername(normalized) && (user == null || !normalized.equals(user.getUsername())))
            return ResponseEntity.status(409).body(Map.of("message", "That username is already in use."));
        if (user == null) {
            Candidate candidate = candidateRepository.findById(id).orElseThrow();
            String password = generatePassword(candidate);
            authService.createUser(normalized, password, "CANDIDATE", id);
            return ResponseEntity.ok(Map.of("username", normalized, "temporaryPassword", password,
                    "message", "Candidate login created. Share the temporary password with the candidate."));
        }
        user.setUsername(normalized);
        appUserRepository.save(user);
        return ResponseEntity.ok(Map.of("username", normalized, "message", "Candidate username updated."));
    }

    private boolean isAdmin(HttpSession session) { return "ADMIN".equals(session.getAttribute("userRole")); }

    private String generateUsername(String email) {

        String emailPrefix = email
                .trim()
                .toLowerCase()
                .split("@")[0]
                .replaceAll("[^a-z0-9]", "");

        if (emailPrefix.isBlank()) {
            emailPrefix = "candidate";
        }

        String username;

        do {
            int randomNumber = secureRandom.nextInt(9000) + 1000;
            username = emailPrefix + randomNumber;

        } while (appUserRepository.existsByUsername(username));

        return username;
    }

    private String generatePassword(Candidate candidate) {
        String firstName = candidate.getFullName().trim().split("\\s+")[0].replaceAll("[^A-Za-z]", "");
        if (firstName.isEmpty()) firstName = "User";
        String namePart = firstName.substring(0, Math.min(4, firstName.length()));
        String digits = candidate.getContactNumber().replaceAll("\\D", "");
        String phonePart = digits.length() >= 4 ? digits.substring(digits.length() - 4) : String.format("%4s", digits).replace(' ', '0');
        return namePart + phonePart;
    }
}
