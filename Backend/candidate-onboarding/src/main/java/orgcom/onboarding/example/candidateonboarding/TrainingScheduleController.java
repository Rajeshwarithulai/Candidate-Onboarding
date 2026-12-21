package orgcom.onboarding.example.candidateonboarding;

import jakarta.servlet.http.HttpSession;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/training-schedule")
@CrossOrigin(origins = "http://localhost:4200")
public class TrainingScheduleController {
    private final TrainingScheduleRepository repository;
    private final CandidateRepository candidates;
    private final SubmissionRepository submissions;
    public TrainingScheduleController(TrainingScheduleRepository repository, CandidateRepository candidates, SubmissionRepository submissions) {
        this.repository = repository; this.candidates = candidates; this.submissions=submissions;
    }

    public record BatchRequest(List<Long> candidateIds, List<TrainingSchedule> days) {}
    @PostMapping("/batch")
    public ResponseEntity<?> batch(@RequestBody BatchRequest request, HttpSession session) {
        if(!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("message","Admin access required"));
        if(request.candidateIds()==null||request.candidateIds().isEmpty()||request.days()==null||request.days().isEmpty()) return ResponseEntity.badRequest().body(Map.of("message","Select candidates and training days."));
        for(Long id:request.candidateIds()) {
            if(!candidates.existsById(id)) return ResponseEntity.badRequest().body(Map.of("message","Unknown candidate ID: "+id));
            for(TrainingSchedule config:request.days()) {
                if(config.getDayNumber()==null||config.getDayNumber()<1||config.getDayNumber()>5) return ResponseEntity.badRequest().body(Map.of("message","Day number must be between 1 and 5."));
                TrainingSchedule day=repository.findByDayNumberAndCandidateId(config.getDayNumber(),id).orElseGet(()->new TrainingSchedule(config.getDayNumber(),config.getTitle(),config.getDescription(),"Planned"));
                day.setCandidateId(id); day.setTitle(config.getTitle()); day.setDescription(config.getDescription()); day.setAssignedDate(config.getAssignedDate()); day.setActivities(config.getActivities()); day.setTask(config.getTask());
                repository.save(day);
            }
        }
        return ResponseEntity.ok(Map.of("message","Schedule assigned to "+request.candidateIds().size()+" candidates."));
    }

    @GetMapping("/progress")
    public ResponseEntity<?> progress(HttpSession session) {
        if(!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("message","Admin access required"));
        List<Map<String,Object>> report=candidates.findAll().stream().map(c->{
            Map<Integer,TrainingSchedule> effectiveDays=new TreeMap<>();
            repository.findByCandidateIdOrCandidateIdIsNullOrderByDayNumberAsc(c.getId()).stream()
                    .sorted(Comparator.comparing(d -> d.getCandidateId() == null ? 0 : 1))
                    .forEach(d -> effectiveDays.put(d.getDayNumber(),d));
            List<Map<String,Object>> days=effectiveDays.values().stream().map(d->{
                Map<String,Object> m=new LinkedHashMap<>(); m.put("dayNumber",d.getDayNumber());m.put("title",d.getTitle());m.put("date",d.getAssignedDate());
                long count=submissions.findByCandidateIdOrderBySubmittedAtDesc(c.getId()).stream().filter(s->s.getDayNumber().equals(d.getDayNumber())).count();
                String completion = "Completed".equalsIgnoreCase(d.getStatus()) ? "Completed" : count > 0 ? "Submitted" : "Pending";
                m.put("submissionCount",count);m.put("completion",completion);return m;
            }).toList();
            Map<String,Object> row=new LinkedHashMap<>();row.put("candidateId",c.getId());row.put("candidate",c.getFullName());row.put("email",c.getEmail());row.put("days",days);return row;
        }).toList();
        return ResponseEntity.ok(report);
    }

    @GetMapping
    public ResponseEntity<?> getDays(@RequestParam(required=false) Long candidateId, HttpSession session) {
        Object role = session.getAttribute("userRole");
        if (role == null) return ResponseEntity.status(401).body(Map.of("message", "Login required"));
        if ("ADMIN".equals(role) && candidateId == null) return ResponseEntity.ok(repository.findAll());
        if ("ADMIN".equals(role) && !candidates.existsById(candidateId)) return ResponseEntity.notFound().build();
        if (!"ADMIN".equals(role)) candidateId = (Long) session.getAttribute("candidateId");
        final Long targetCandidateId = candidateId;
        Map<Integer, TrainingSchedule> days = new TreeMap<>();
        repository.findByCandidateIdOrCandidateIdIsNullOrderByDayNumberAsc(targetCandidateId)
                .stream().sorted(Comparator.comparing(day -> day.getCandidateId() == null ? 0 : 1))
                .forEach(day -> days.put(day.getDayNumber(), day));
        return ResponseEntity.ok(days.values());
    }

    @PostMapping("/{dayNumber}/complete")
    public ResponseEntity<?> completeDay(@PathVariable Integer dayNumber, HttpSession session) {
        if (!"CANDIDATE".equals(session.getAttribute("userRole")))
            return ResponseEntity.status(403).body(Map.of("message", "Candidate login required"));
        if (dayNumber < 1 || dayNumber > 5) return ResponseEntity.badRequest().body(Map.of("message", "Day number must be between 1 and 5."));
        Long candidateId = (Long) session.getAttribute("candidateId");
        TrainingSchedule day = repository.findByDayNumberAndCandidateId(dayNumber, candidateId).orElseGet(() -> {
            TrainingSchedule base = repository.findByDayNumberAndCandidateIdIsNull(dayNumber).orElse(new TrainingSchedule(dayNumber, "Day " + dayNumber, "", "Planned"));
            TrainingSchedule assigned = new TrainingSchedule(dayNumber, base.getTitle(), base.getDescription(), "Completed");
            assigned.setCandidateId(candidateId); assigned.setAssignedDate(base.getAssignedDate());
            assigned.setActivities(base.getActivities()); assigned.setTask(base.getTask());
            assigned.setMaterialName(base.getMaterialName()); assigned.setPdfStartPage(base.getPdfStartPage()); assigned.setPdfEndPage(base.getPdfEndPage()); assigned.setCombinedPdf(base.getCombinedPdf());
            return assigned;
        });
        day.setStatus("Completed");
        return ResponseEntity.ok(repository.save(day));
    }

    @PutMapping("/{dayNumber}")
    public ResponseEntity<?> updateDay(@PathVariable Integer dayNumber, @RequestBody TrainingSchedule request, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("message", "Admin access required"));
        Long candidateId = request.getCandidateId();
        TrainingSchedule day = candidateId == null
                ? repository.findByDayNumberAndCandidateIdIsNull(dayNumber).orElseGet(() -> new TrainingSchedule(dayNumber, request.getTitle(), request.getDescription(), "Planned"))
                : repository.findByDayNumberAndCandidateId(dayNumber, candidateId).orElseGet(() -> new TrainingSchedule(dayNumber, request.getTitle(), request.getDescription(), "Planned"));
        day.setCandidateId(candidateId);
        if (request.getTitle() != null) day.setTitle(request.getTitle());
        if (request.getDescription() != null) day.setDescription(request.getDescription());
        if (request.getStatus() != null) day.setStatus(request.getStatus());
        if (request.getAssignedDate() != null) day.setAssignedDate(request.getAssignedDate());
        if (request.getActivities() != null) day.setActivities(request.getActivities());
        if (request.getTask() != null) day.setTask(request.getTask());
        return ResponseEntity.ok(repository.save(day));
    }

    @PostMapping(value="/material/{candidateId}", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadPdf(@PathVariable Long candidateId, @RequestParam MultipartFile file,
            @RequestParam int day2Start, @RequestParam int day2End, @RequestParam int day3Start, @RequestParam int day3End, HttpSession session) throws Exception {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("message", "Admin access required"));
        if (!candidates.existsById(candidateId)) return ResponseEntity.notFound().build();
        byte[] bytes = file.getBytes();
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            int pages = doc.getNumberOfPages();
            if (day2Start < 1 || day2Start > day2End || day2End > pages || day3Start < 1 || day3Start > day3End || day3End > pages)
                return ResponseEntity.badRequest().body(Map.of("message", "PDF page ranges must fit within the uploaded document."));
        }
        saveMaterial(candidateId, 2, "Java Fundamentals", bytes, day2Start, day2End);
        saveMaterial(candidateId, 3, "Advanced Java & Assessment", bytes, day3Start, day3End);
        return ResponseEntity.ok(Map.of("message", "Combined PDF assigned to days 2 and 3."));
    }

    @GetMapping("/{dayNumber}/material")
    public ResponseEntity<?> getPdf(@PathVariable int dayNumber, HttpSession session) throws Exception {
        Object role = session.getAttribute("userRole");
        if (role == null) return ResponseEntity.status(401).build();
        Long candidateId = (Long) session.getAttribute("candidateId");
        TrainingSchedule day = "ADMIN".equals(role) ? repository.findByDayNumberAndCandidateIdIsNull(dayNumber).orElse(null)
                : repository.findByDayNumberAndCandidateId(dayNumber, candidateId).orElseGet(() -> repository.findByDayNumberAndCandidateIdIsNull(dayNumber).orElse(null));
        if (day == null || day.getCombinedPdf() == null) return ResponseEntity.notFound().build();
        try (PDDocument source = Loader.loadPDF(day.getCombinedPdf()); PDDocument part = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            int start = day.getPdfStartPage() == null ? 1 : day.getPdfStartPage();
            int end = day.getPdfEndPage() == null ? source.getNumberOfPages() : day.getPdfEndPage();
            if (start < 1 || end < start || end > source.getNumberOfPages()) return ResponseEntity.unprocessableEntity().build();
            for (int i=start-1; i<end; i++) part.addPage(source.getPage(i));
            part.save(out);
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=day-"+dayNumber+".pdf").body(out.toByteArray());
        }
    }

    private void saveMaterial(Long candidateId, int number, String title, byte[] pdf, int start, int end) {
        TrainingSchedule day = repository.findByDayNumberAndCandidateId(number, candidateId).orElseGet(() -> new TrainingSchedule(number, title, "", "Planned"));
        day.setCandidateId(candidateId); day.setTitle(title); day.setCombinedPdf(pdf); day.setMaterialName("onboarding.pdf");
        day.setPdfStartPage(start); day.setPdfEndPage(end); repository.save(day);
    }
    private boolean isAdmin(HttpSession session) { return "ADMIN".equals(session.getAttribute("userRole")); }
}
