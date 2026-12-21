
package orgcom.onboarding.example.candidateonboarding;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "training_schedule")
public class TrainingSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "day_number", nullable = false)
    private Integer dayNumber;

    @Column(name = "candidate_id")
    private Long candidateId;

    private LocalDate assignedDate;

    private String title;

    private String description;

    private String status;

    @Column(length = 4000)
    private String activities;

    @Column(length = 4000)
    private String task;

    private String materialName;
    private Integer pdfStartPage;
    private Integer pdfEndPage;

    @Lob
    private byte[] combinedPdf;

    public TrainingSchedule() {
    }

    public TrainingSchedule(Integer dayNumber, String title,
                            String description, String status) {
        this.dayNumber = dayNumber;
        this.title = title;
        this.description = description;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public Integer getDayNumber() {
        return dayNumber;
    }

    public void setDayNumber(Integer dayNumber) {
        this.dayNumber = dayNumber;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getCandidateId() { return candidateId; }
    public void setCandidateId(Long candidateId) { this.candidateId = candidateId; }
    public LocalDate getAssignedDate() { return assignedDate; }
    public void setAssignedDate(LocalDate assignedDate) { this.assignedDate = assignedDate; }
    public String getActivities() { return activities; }
    public void setActivities(String activities) { this.activities = activities; }
    public String getTask() { return task; }
    public void setTask(String task) { this.task = task; }
    public String getMaterialName() { return materialName; }
    public void setMaterialName(String materialName) { this.materialName = materialName; }
    public Integer getPdfStartPage() { return pdfStartPage; }
    public void setPdfStartPage(Integer pdfStartPage) { this.pdfStartPage = pdfStartPage; }
    public Integer getPdfEndPage() { return pdfEndPage; }
    public void setPdfEndPage(Integer pdfEndPage) { this.pdfEndPage = pdfEndPage; }
    public byte[] getCombinedPdf() { return combinedPdf; }
    public void setCombinedPdf(byte[] combinedPdf) { this.combinedPdf = combinedPdf; }
}
