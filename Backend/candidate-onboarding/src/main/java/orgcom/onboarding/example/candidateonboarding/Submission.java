package orgcom.onboarding.example.candidateonboarding;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "candidate_submissions")
public class Submission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false) private Long candidateId;
    @Column(nullable = false) private Integer dayNumber;
    @Column(length = 5000) private String content;
    @Column(length = 4000) private String feedback;
    private Integer marks;
    private String evaluationStatus = "Pending";
    private LocalDateTime submittedAt;
    private String attachmentName;
    private String attachmentType;
    @Lob @JsonIgnore private byte[] attachment;
    public Long getId() { return id; }
    public void setId(Long value) { id = value; }
    public Long getCandidateId() { return candidateId; }
    public void setCandidateId(Long value) { candidateId = value; }
    public Integer getDayNumber() { return dayNumber; }
    public void setDayNumber(Integer value) { dayNumber = value; }
    public String getContent() { return content; }
    public void setContent(String value) { content = value; }
    public String getFeedback() { return feedback; }
    public void setFeedback(String value) { feedback = value; }
    public Integer getMarks() { return marks; }
    public void setMarks(Integer value) { marks = value; }
    public String getEvaluationStatus() { return evaluationStatus; }
    public void setEvaluationStatus(String value) { evaluationStatus = value; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime value) { submittedAt = value; }
    public String getAttachmentName() { return attachmentName; }
    public void setAttachmentName(String value) { attachmentName = value; }
    public String getAttachmentType() { return attachmentType; }
    public void setAttachmentType(String value) { attachmentType = value; }
    public byte[] getAttachment() { return attachment; }
    public void setAttachment(byte[] value) { attachment = value; }
}
