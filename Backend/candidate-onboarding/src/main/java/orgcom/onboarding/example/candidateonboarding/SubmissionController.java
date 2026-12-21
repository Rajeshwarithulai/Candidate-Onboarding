package orgcom.onboarding.example.candidateonboarding;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@RestController
@RequestMapping("/api/submissions")
@CrossOrigin(origins = "http://localhost:4200")
public class SubmissionController {
    private final SubmissionRepository submissions;
    private final CandidateRepository candidates;
    public SubmissionController(SubmissionRepository submissions, CandidateRepository candidates) { this.submissions=submissions; this.candidates=candidates; }

    @GetMapping
    public ResponseEntity<?> list(HttpSession session) {
        Object role=session.getAttribute("userRole"); if(role==null) return ResponseEntity.status(401).build();
        Long id=(Long)session.getAttribute("candidateId");
        return ResponseEntity.ok("ADMIN".equals(role)?submissions.findAllByOrderBySubmittedAtDesc():submissions.findByCandidateIdOrderBySubmittedAtDesc(id));
    }

    @PostMapping
    public ResponseEntity<?> submit(@RequestBody Submission request, HttpSession session) {
        if(!"CANDIDATE".equals(session.getAttribute("userRole"))) return ResponseEntity.status(403).body(Map.of("message","Candidate login required"));
        request.setId(null); request.setCandidateId((Long)session.getAttribute("candidateId")); request.setSubmittedAt(LocalDateTime.now());
        request.setEvaluationStatus("Submitted"); request.setFeedback(null); request.setMarks(null);
        return ResponseEntity.ok(submissions.save(request));
    }

    @PostMapping(consumes="multipart/form-data")
    public ResponseEntity<?> submitFile(@RequestParam int dayNumber, @RequestParam(required=false) String content,
            @RequestParam(required=false) MultipartFile file, HttpSession session) throws Exception {
        if(!"CANDIDATE".equals(session.getAttribute("userRole"))) return ResponseEntity.status(403).body(Map.of("message","Candidate login required"));
        if ((content == null || content.isBlank()) && (file == null || file.isEmpty())) return ResponseEntity.badRequest().body(Map.of("message","Add submission text or attach a file."));
        Submission item = new Submission(); item.setCandidateId((Long)session.getAttribute("candidateId")); item.setDayNumber(dayNumber);
        item.setContent(content); item.setSubmittedAt(LocalDateTime.now()); item.setEvaluationStatus("Submitted");
        if(file!=null&&!file.isEmpty()){ item.setAttachment(file.getBytes()); item.setAttachmentName(file.getOriginalFilename()); item.setAttachmentType(file.getContentType()); }
        return ResponseEntity.ok(submissions.save(item));
    }

    @GetMapping("/{id}/attachment")
    public ResponseEntity<?> attachment(@PathVariable Long id, HttpSession session) {
        Object role=session.getAttribute("userRole"); if(role==null)return ResponseEntity.status(401).build();
        return submissions.findById(id).filter(s->"ADMIN".equals(role)||Objects.equals(s.getCandidateId(),session.getAttribute("candidateId")))
                .filter(s->s.getAttachment()!=null)
                .<ResponseEntity<?>>map(s->ResponseEntity.ok().contentType(MediaType.parseMediaType(Optional.ofNullable(s.getAttachmentType()).orElse("application/octet-stream")))
                        .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+s.getAttachmentName().replace("\"", "")+"\"").body(s.getAttachment()))
                .orElseGet(()->ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/review")
    public ResponseEntity<?> review(@PathVariable Long id, @RequestBody Submission review, HttpSession session) {
        if(!"ADMIN".equals(session.getAttribute("userRole"))) return ResponseEntity.status(403).body(Map.of("message","Admin access required"));
        return submissions.findById(id).map(item->{ item.setFeedback(review.getFeedback()); item.setMarks(review.getMarks()); item.setEvaluationStatus("Reviewed"); return ResponseEntity.ok(submissions.save(item)); }).orElseGet(()->ResponseEntity.notFound().build());
    }
}
