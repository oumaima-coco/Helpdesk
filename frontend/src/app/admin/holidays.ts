import { HttpClient, HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, inject, signal, viewChild } from '@angular/core';
import { FormControl, FormGroup, FormGroupDirective, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { I18nService } from '../i18n/i18n.service';
import { TranslationKey } from '../i18n/translations';
import { errorKey } from '../tickets/http-errors';
import { SubmittedErrorStateMatcher } from '../tickets/submitted-error-matcher';

export interface PublicHoliday {
  id: number;
  date: string;
  name: string;
}

@Component({
  selector: 'app-holidays',
  imports: [ReactiveFormsModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressBarModule],
  templateUrl: './holidays.html',
  styleUrl: './holidays.scss',
})
export class Holidays {
  protected readonly i18n = inject(I18nService);
  private readonly http = inject(HttpClient);
  private readonly formDirective = viewChild(FormGroupDirective);

  protected readonly errorMatcher = new SubmittedErrorStateMatcher();
  protected readonly saving = signal(false);
  protected readonly error = signal<TranslationKey | null>(null);

  protected readonly form = new FormGroup({
    date: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    name: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)],
    }),
  });

  protected readonly holidays = httpResource<PublicHoliday[]>(() => '/api/admin/holidays');

  protected add(): void {
    if (this.form.invalid) {
      return;
    }
    this.saving.set(true);
    this.error.set(null);
    const { date, name } = this.form.getRawValue();
    this.http.post<PublicHoliday>('/api/admin/holidays', { date, name: name.trim() }).subscribe({
      next: () => {
        this.saving.set(false);
        this.formDirective()?.resetForm();
        this.holidays.reload();
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        this.error.set(error.status === 409 ? 'holidays.conflict' : errorKey(error.status));
      },
    });
  }

  protected remove(holiday: PublicHoliday): void {
    this.error.set(null);
    this.http.delete(`/api/admin/holidays/${holiday.id}`).subscribe({
      next: () => this.holidays.reload(),
      error: (error: HttpErrorResponse) => this.error.set(errorKey(error.status)),
    });
  }
}
