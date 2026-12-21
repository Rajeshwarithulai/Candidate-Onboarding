
import { Component, signal, inject } from '@angular/core';
import {
  CandidateService,
  Candidate,
  TrainingDay
  ,CandidateSubmission
  ,ProgressRow
} from './candidate.service';

@Component({
  selector: 'app-root',
  imports: [],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App {

  candidateService = inject(CandidateService);

  isLoggedIn = signal(false);
  userRole = signal('');

  showCandidateForm = signal(false);

  candidates = signal<Candidate[]>([]);
  trainingSchedule = signal<TrainingDay[]>([]);
  profile = signal<Candidate | null>(null);
  submissions = signal<CandidateSubmission[]>([]);
  selectedCandidateId = signal<number | null>(null);
  progress = signal<ProgressRow[]>([]);
  activeSection = signal('candidates');

  login(username: string, password: string): void {

    if (!username.trim() || !password.trim()) {
      alert('Please enter username and password.');
      return;
    }

    this.candidateService.login(username, password).subscribe({
      next: response => {

        this.userRole.set(response.role.toLowerCase());
        this.activeSection.set(response.role.toUpperCase() === 'ADMIN' ? 'candidates' : 'schedule');
        this.isLoggedIn.set(true);

        alert('Login successful!');

        if (response.role.toUpperCase() === 'ADMIN') {
          this.loadCandidates();
          this.loadSubmissions();
          this.loadProgress();
        } else {
          this.candidateService.getProfile().subscribe(p => this.profile.set(p));
        }

        this.loadTrainingSchedule();
        this.loadSubmissions();
      },

      error: error => {
        console.error('Login failed:', error);
        alert(error.error?.message || 'Invalid username or password.');
      }
    });
  }

  loadSubmissions(): void { this.candidateService.listSubmissions().subscribe({next:s=>this.submissions.set(s),error:()=>{}}); }
  saveDay(day: TrainingDay, date: string, description: string, activities: string, task: string): void {
    const candidateId=this.selectedCandidateId() ?? undefined;
    this.candidateService.saveTrainingDay(day.dayNumber,{candidateId,assignedDate:date||undefined,description,activities,task,title:day.title,status:day.status}).subscribe({next:()=>{this.loadTrainingSchedule(candidateId);alert('Training day saved.');},error:e=>alert(e.error?.message||'Unable to save training day.')});
  }
  uploadMaterial(file: File | null, d2s:string,d2e:string,d3s:string,d3e:string): void {
    const id=this.selectedCandidateId(); if(!id||!file){alert('Select a candidate and combined PDF first.');return;}
    this.candidateService.uploadCombinedPdf(id,file,{day2Start:+d2s,day2End:+d2e,day3Start:+d3s,day3End:+d3e}).subscribe({next:r=>alert(r.message),error:e=>alert(e.error?.message||'PDF upload failed.')});
  }
  submitWork(day:number, content:string, file?:File): void { if(!content.trim()&&!file){alert('Enter work or attach a file.');return;} this.candidateService.submitWork(day,content,file).subscribe({next:()=>{alert('Submission received.');this.loadSubmissions();},error:e=>alert(e.error?.message||'Submission failed.')}); }
  completeDay(dayNumber:number):void{this.candidateService.completeTrainingDay(dayNumber).subscribe({next:()=>this.loadTrainingSchedule(),error:e=>alert(e.error?.message||'Unable to update task status.')});}
  loadProgress():void{this.candidateService.getProgress().subscribe({next:p=>this.progress.set(p),error:()=>{}});}
  saveBatch(select:HTMLSelectElement,dates:string[]):void{const ids=Array.from(select.selectedOptions).map(o=>+o.value);if(!ids.length){alert('Select at least one candidate.');return;}this.candidateService.batchSchedule(ids,dates).subscribe({next:r=>{alert(r.message);this.loadProgress();},error:e=>alert(e.error?.message||'Batch scheduling failed.')});}
  review(id:number|undefined, feedback:string, marks:string): void { if(id==null)return; this.candidateService.reviewSubmission(id,feedback,+marks).subscribe({next:()=>this.loadSubmissions(),error:e=>alert(e.error?.message||'Review failed.')}); }

  loadCandidates(): void {

    this.candidateService.getCandidates().subscribe({
      next: data => {
        this.candidates.set(data);
      },

      error: error => {
        console.error('Failed to load candidates:', error);
        alert('Unable to load candidates.');
      }
    });
  }

  loadTrainingSchedule(candidateId?:number): void {

    this.candidateService.getTrainingSchedule(candidateId).subscribe({
      next: data => {
        this.trainingSchedule.set(data);
      },

      error: error => {
        console.error('Failed to load training schedule:', error);
        alert('Unable to load training schedule.');
      }
    });
  }

  selectScheduleCandidate(value:string):void {
    const id=Number(value);
    this.selectedCandidateId.set(Number.isFinite(id)&&id>0?id:null);
    this.trainingSchedule.set([]);
    if(id>0)this.loadTrainingSchedule(id);
  }

  openCandidateForm(): void {
    this.activeSection.set('candidates');
    this.showCandidateForm.set(true);
  }

  createCandidate(name: string, email: string, contact: string): void {

    if (!name.trim() || !email.trim() || !contact.trim()) {
      alert('Please fill all candidate details.');
      return;
    }

    const candidate: Candidate = {
      fullName: name.trim(),
      email: email.trim(),
      contactNumber: contact.trim()
    };

    this.candidateService.createCandidate(candidate).subscribe({

      next: response => {

        alert(
          'Candidate created successfully!\n\n' +
          'Candidate Name: ' + response.fullName + '\n' +
          'Username: ' + response.username + '\n' +
          'Temporary Password: ' + response.temporaryPassword
        );

        this.showCandidateForm.set(false);
        this.loadCandidates();
      },

      error: error => {
        console.error('Candidate creation failed:', error);
        alert(error.error?.message || 'Failed to create candidate.');
      }
    });
  }

  updateTrainingStatus(dayNumber: number, status: string): void {

    this.candidateService.updateTrainingStatus(dayNumber, status).subscribe({

      next: () => {
        this.loadTrainingSchedule();
        alert('Training status updated successfully!');
      },

      error: error => {
        console.error('Training status update failed:', error);
        alert('Unable to update training status.');
      }
    });
  }

  resetCandidatePassword(candidateId?: number): void {
    if (candidateId == null) return;
    this.candidateService.resetPassword(candidateId).subscribe({
      next: response => alert('Password reset. Share this temporary password with the candidate:\n' + response.temporaryPassword),
      error: error => alert(error.error?.message || 'Unable to reset password.')
    });
  }

  updateCandidateUsername(candidateId:number|undefined,username:string):void{
    if(candidateId==null)return;
    this.candidateService.updateUsername(candidateId,username).subscribe({next:r=>{alert(r.message+(r.temporaryPassword?'\nUsername: '+r.username+'\nTemporary password: '+r.temporaryPassword:''));this.loadCandidates();},error:e=>alert(e.error?.message||'Unable to update username.')});
  }

  logout(): void {

    this.candidateService.logout().subscribe({});

    this.isLoggedIn.set(false);
    this.userRole.set('');

    this.showCandidateForm.set(false);

    this.candidates.set([]);
    this.profile.set(null); this.submissions.set([]); this.selectedCandidateId.set(null);this.progress.set([]);
    this.trainingSchedule.set([]);
  }
}
