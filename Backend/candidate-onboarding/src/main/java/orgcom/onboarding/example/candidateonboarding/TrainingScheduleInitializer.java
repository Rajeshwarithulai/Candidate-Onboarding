
package orgcom.onboarding.example.candidateonboarding;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class TrainingScheduleInitializer implements CommandLineRunner {

    private final TrainingScheduleRepository repository;

    public TrainingScheduleInitializer(TrainingScheduleRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {

        addDay(1, "Company & Project Introduction",
                "Meet the company and team, understand the project, tools, policies and onboarding process.");

        addDay(2, "Java Fundamentals",
                "Java syntax, object-oriented programming, core APIs, questions and practical exercises.");

        addDay(3, "Advanced Java & Assessment",
                "Advanced Java concepts, coding assessment and answer submission.");

        addDay(4, "Candidate Training & Mentoring",
                "Prepare and conduct training, clarify technical doubts and complete mock interviews.");

        addDay(5, "Repository Access & Development Task",
                "Clone and run the project, understand its structure and standards, and complete the development task.");
    }

    private void addDay(int day, String title, String description) {

        TrainingSchedule training = repository.findByDayNumberAndCandidateIdIsNull(day).orElseGet(() ->
                new TrainingSchedule(day, title, description, "Planned"));
        training.setTitle(title);
        training.setDescription(description);
        if (training.getStatus() == null) training.setStatus("Planned");
        repository.save(training);
    }
}
