
import {
  Component,
  Input,
  Output,
  EventEmitter,
  OnInit,
  inject,
  signal
} from '@angular/core';

import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { InvestigationService } from '../../services/investigation.service';

import {
  AnalystNoteResponse,
  AddNoteRequest,
  PageResponse
} from '../../models/investigation.models';

@Component({
  selector: 'app-case-notes',
  standalone: true,
  imports: [DatePipe, FormsModule],
  templateUrl: './case-notes.html',
  styleUrl: './case-notes.css'
})
export class CaseNotesComponent implements OnInit {

  @Input({ required: true }) caseId!: string;
  @Input({ required: true }) expectedVersion!: number;
  @Input() canAddNote = false;

  @Output() noteAdded = new EventEmitter<void>();

  private readonly investigationService = inject(InvestigationService);

  readonly notes = signal<AnalystNoteResponse[]>([]);
  readonly isLoading = signal(false);
  readonly isSubmitting = signal(false);

  readonly errorMessage = signal('');
  readonly successMessage = signal('');

  readonly noteText = signal('');

  readonly currentPage = signal(0);
  readonly pageSize = 10;
  readonly totalPages = signal(0);
  readonly totalElements = signal(0);

  ngOnInit(): void {
    this.loadNotes();
  }

  loadNotes(): void {
    this.isLoading.set(true);
    this.errorMessage.set('');

    this.investigationService
      .getCaseNotes(this.caseId, this.currentPage(), this.pageSize)
      .subscribe({
        next: (response: PageResponse<AnalystNoteResponse>) => {
          this.notes.set(response.content);
          this.totalPages.set(response.totalPages);
          this.totalElements.set(response.totalElements);
          this.isLoading.set(false);
        },
        error: (error) => {
          this.errorMessage.set(
            error.error?.message || 'Unable to load investigation notes.'
          );
          this.isLoading.set(false);
        }
      });
  }

  addNote(): void {
    const text = this.noteText().trim();

    if (!this.canAddNote || this.isSubmitting()) {
      return;
    }

    if (!text) {
      this.errorMessage.set('Please enter a note.');
      return;
    }

    if (text.length > 2000) {
      this.errorMessage.set('Note cannot exceed 2000 characters.');
      return;
    }

    const request: AddNoteRequest = {
      expectedVersion: this.expectedVersion,
      text
    };

    this.isSubmitting.set(true);
    this.errorMessage.set('');
    this.successMessage.set('');

    this.investigationService.addCaseNote(this.caseId, request).subscribe({
      next: () => {
        this.noteText.set('');
        this.isSubmitting.set(false);
        this.successMessage.set('Investigation note added successfully.');

        this.currentPage.set(0);
        this.loadNotes();

        // Notify parent to refresh the case version.
        this.noteAdded.emit();
      },
      error: (error) => {
        this.isSubmitting.set(false);

        if (error.status === 409) {
          this.errorMessage.set(
            'This case was modified by another user. Refresh the case before adding your note.'
          );
          this.noteAdded.emit();
          return;
        }

        this.errorMessage.set(
          error.error?.message || 'Unable to add investigation note.'
        );
      }
    });
  }

  previousPage(): void {
    if (this.currentPage() > 0) {
      this.currentPage.update(page => page - 1);
      this.loadNotes();
    }
  }

  nextPage(): void {
    if (this.currentPage() + 1 < this.totalPages()) {
      this.currentPage.update(page => page + 1);
      this.loadNotes();
    }
  }

  onNoteChange(value: string): void {
    this.noteText.set(value);
    this.errorMessage.set('');
  }
}
