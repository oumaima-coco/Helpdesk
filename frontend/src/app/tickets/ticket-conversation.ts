import { HttpClient, HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, inject, input, output, signal, viewChild } from '@angular/core';
import { FormControl, FormGroup, FormGroupDirective, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { I18nService } from '../i18n/i18n.service';
import { TranslationKey } from '../i18n/translations';
import { errorKey } from './http-errors';
import { SubmittedErrorStateMatcher } from './submitted-error-matcher';
import { TicketComment } from './ticket.model';

@Component({
  selector: 'app-ticket-conversation',
  imports: [ReactiveFormsModule, MatButtonModule, MatFormFieldModule, MatInputModule],
  templateUrl: './ticket-conversation.html',
  styleUrl: './ticket-conversation.scss',
})
export class TicketConversation {
  readonly ticketId = input.required<number>();
  readonly waiting = input(false);
  readonly canAnswer = input(false);
  readonly answered = output<void>();

  protected readonly i18n = inject(I18nService);
  private readonly http = inject(HttpClient);
  private readonly formDirective = viewChild(FormGroupDirective);

  protected readonly errorMatcher = new SubmittedErrorStateMatcher();
  protected readonly sending = signal(false);
  protected readonly error = signal<TranslationKey | null>(null);

  protected readonly form = new FormGroup({
    body: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(5000)],
    }),
  });

  protected readonly messages = httpResource<TicketComment[]>(() => `/api/tickets/${this.ticketId()}/comments`);

  reload(): void {
    this.messages.reload();
  }

  protected send(): void {
    if (this.form.invalid) {
      return;
    }
    this.sending.set(true);
    this.error.set(null);
    const body = this.form.controls.body.value.trim();
    this.http.post<TicketComment>(`/api/tickets/${this.ticketId()}/comments`, { body }).subscribe({
      next: () => {
        this.sending.set(false);
        this.formDirective()?.resetForm();
        this.messages.reload();
        this.answered.emit();
      },
      error: (error: HttpErrorResponse) => {
        this.sending.set(false);
        this.error.set(errorKey(error.status));
      },
    });
  }
}
