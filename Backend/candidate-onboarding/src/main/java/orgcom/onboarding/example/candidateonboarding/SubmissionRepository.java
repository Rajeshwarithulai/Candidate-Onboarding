package orgcom.onboarding.example.candidateonboarding;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    List<Submission> findByCandidateIdOrderBySubmittedAtDesc(Long candidateId);
    List<Submission> findAllByOrderBySubmittedAtDesc();
}
