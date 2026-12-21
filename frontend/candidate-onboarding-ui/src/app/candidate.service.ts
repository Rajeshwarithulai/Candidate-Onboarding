
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../environments/environment';

export interface Candidate {
  id?: number;
  fullName: string;
  email: string;
  contactNumber: string;
  username?: string;
}

export interface TrainingDay {
  id?: number;
  dayNumber: number;
  title: string;
  description: string;
  status: string;
  candidateId?: number;
  assignedDate?: string;
  activities?: string;
  task?: string;
  pdfStartPage?: number;
  pdfEndPage?: number;
}

export interface CandidateSubmission {
  id?: number;
  candidateId?: number;
  dayNumber: number;
  content: string;
  feedback?: string;
  marks?: number;
  evaluationStatus?: string;
  submittedAt?: string;
  attachmentName?: string;
}

export interface ProgressRow {
  candidateId: number;
  candidate: string;
  email: string;
  days: {
    dayNumber: number;
    title: string;
    date?: string;
    submissionCount: number;
    completion: string;
  }[];
}

export interface LoginResponse {
  message: string;
  username: string;
  role: string;
  candidateId: number | string;
}

export interface CreateCandidateResponse {
  message: string;
  candidateId: number;
  fullName: string;
  email: string;
  username: string;
  temporaryPassword: string;
}

@Injectable({
  providedIn: 'root'
})
export class CandidateService {

  private apiBaseUrl = environment.apiBaseUrl;

  private candidateApiUrl = `${this.apiBaseUrl}/api/candidates`;
  private trainingApiUrl = `${this.apiBaseUrl}/api/training-schedule`;
  private authApiUrl = `${this.apiBaseUrl}/api/auth`;

  constructor(private http: HttpClient) {}

  login(username: string, password: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(
      `${this.authApiUrl}/login`,
      { username, password },
      { withCredentials: true }
    );
  }

  logout(): Observable<unknown> {
    return this.http.post(
      `${this.authApiUrl}/logout`,
      {},
      { withCredentials: true }
    );
  }

  createCandidate(
    candidate: Candidate
  ): Observable<CreateCandidateResponse> {
    return this.http.post<CreateCandidateResponse>(
      this.candidateApiUrl,
      candidate,
      { withCredentials: true }
    );
  }

  getCandidates(): Observable<Candidate[]> {
    return this.http.get<Candidate[]>(
      this.candidateApiUrl,
      { withCredentials: true }
    );
  }

  resetPassword(
    candidateId: number
  ): Observable<{ temporaryPassword: string }> {
    return this.http.post<{ temporaryPassword: string }>(
      `${this.candidateApiUrl}/${candidateId}/reset-password`,
      {},
      { withCredentials: true }
    );
  }

  updateUsername(
    candidateId: number,
    username: string
  ): Observable<{
    username: string;
    message: string;
    temporaryPassword?: string;
  }> {
    return this.http.put<{
      username: string;
      message: string;
      temporaryPassword?: string;
    }>(
      `${this.candidateApiUrl}/${candidateId}/credentials`,
      { username },
      { withCredentials: true }
    );
  }

  getProfile(): Observable<Candidate> {
    return this.http.get<Candidate>(
      `${this.candidateApiUrl}/me`,
      { withCredentials: true }
    );
  }

  saveTrainingDay(
    dayNumber: number,
    day: Partial<TrainingDay>
  ): Observable<TrainingDay> {
    return this.http.put<TrainingDay>(
      `${this.trainingApiUrl}/${dayNumber}`,
      day,
      { withCredentials: true }
    );
  }

  completeTrainingDay(dayNumber: number): Observable<TrainingDay> {
    return this.http.post<TrainingDay>(
      `${this.trainingApiUrl}/${dayNumber}/complete`,
      {},
      { withCredentials: true }
    );
  }

  uploadCombinedPdf(
    candidateId: number,
    file: File,
    ranges: {
      day2Start: number;
      day2End: number;
      day3Start: number;
      day3End: number;
    }
  ): Observable<{ message: string }> {
    const body = new FormData();

    body.append('file', file);

    Object.entries(ranges).forEach(([key, value]) => {
      body.append(key, String(value));
    });

    return this.http.post<{ message: string }>(
      `${this.trainingApiUrl}/material/${candidateId}`,
      body,
      { withCredentials: true }
    );
  }

  openDayPdf(dayNumber: number): void {
    window.open(
      `${this.trainingApiUrl}/${dayNumber}/material`,
      '_blank'
    );
  }

  listSubmissions(): Observable<CandidateSubmission[]> {
    return this.http.get<CandidateSubmission[]>(
      `${this.apiBaseUrl}/api/submissions`,
      { withCredentials: true }
    );
  }

  submitWork(
    dayNumber: number,
    content: string,
    file?: File
  ): Observable<CandidateSubmission> {
    const body = new FormData();

    body.append('dayNumber', String(dayNumber));
    body.append('content', content);

    if (file) {
      body.append('file', file);
    }

    return this.http.post<CandidateSubmission>(
      `${this.apiBaseUrl}/api/submissions`,
      body,
      { withCredentials: true }
    );
  }

  getProgress(): Observable<ProgressRow[]> {
    return this.http.get<ProgressRow[]>(
      `${this.trainingApiUrl}/progress`,
      { withCredentials: true }
    );
  }

  batchSchedule(
    candidateIds: number[],
    dates: string[]
  ): Observable<{ message: string }> {

    const titles = [
      'Company & Project Introduction',
      'Java Fundamentals',
      'Advanced Java & Assessment',
      'Candidate Training & Mentoring',
      'Repository Access & Development Task'
    ];

    const descriptions = [
      'Company and project introduction',
      'Java fundamentals and practical exercises',
      'Advanced Java and assessment',
      'Training, mentoring and mock interviews',
      'Repository access and development task'
    ];

    return this.http.post<{ message: string }>(
      `${this.trainingApiUrl}/batch`,
      {
        candidateIds,
        days: titles.map((title, i) => ({
          dayNumber: i + 1,
          title,
          description: descriptions[i],
          assignedDate: dates[i] || null,
          status: 'Planned'
        }))
      },
      { withCredentials: true }
    );
  }

  openSubmissionFile(id: number): void {
    window.open(
      `${this.apiBaseUrl}/api/submissions/${id}/attachment`,
      '_blank'
    );
  }

  reviewSubmission(
    id: number,
    feedback: string,
    marks: number
  ): Observable<CandidateSubmission> {
    return this.http.put<CandidateSubmission>(
      `${this.apiBaseUrl}/api/submissions/${id}/review`,
      { feedback, marks },
      { withCredentials: true }
    );
  }

  getTrainingSchedule(candidateId?: number): Observable<TrainingDay[]> {
    const url = candidateId == null
      ? this.trainingApiUrl
      : `${this.trainingApiUrl}?candidateId=${candidateId}`;

    return this.http.get<TrainingDay[]>(
      url,
      { withCredentials: true }
    );
  }

  updateTrainingStatus(
    dayNumber: number,
    status: string
  ): Observable<TrainingDay> {
    return this.http.put<TrainingDay>(
      `${this.trainingApiUrl}/${dayNumber}`,
      { status },
      { withCredentials: true }
    );
  }
}
