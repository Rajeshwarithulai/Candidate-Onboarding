
package orgcom.onboarding.example.candidateonboarding;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TrainingScheduleRepository
        extends JpaRepository<TrainingSchedule, Long> {

    Optional<TrainingSchedule> findByDayNumber(Integer dayNumber);

    boolean existsByDayNumber(Integer dayNumber);

    java.util.List<TrainingSchedule> findByCandidateIdOrCandidateIdIsNullOrderByDayNumberAsc(Long candidateId);

    Optional<TrainingSchedule> findByDayNumberAndCandidateId(Integer dayNumber, Long candidateId);
    Optional<TrainingSchedule> findByDayNumberAndCandidateIdIsNull(Integer dayNumber);
}
