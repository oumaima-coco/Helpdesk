import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatBadgeModule } from '@angular/material/badge';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { Router } from '@angular/router';
import { catchError, of, switchMap, timer } from 'rxjs';
import { I18nService } from '../i18n/i18n.service';
import { AppNotification, UnreadCount } from './notification.model';

const POLL_INTERVAL_MS = 30_000;

@Component({
  selector: 'app-notification-bell',
  imports: [MatBadgeModule, MatButtonModule, MatIconModule, MatMenuModule],
  templateUrl: './notification-bell.html',
  styleUrl: './notification-bell.scss',
})
export class NotificationBell {
  protected readonly i18n = inject(I18nService);
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  protected readonly unread = signal(0);
  protected readonly items = signal<AppNotification[]>([]);

  constructor() {
    timer(0, POLL_INTERVAL_MS)
      .pipe(
        switchMap(() =>
          this.http.get<UnreadCount>('/api/notifications/unread-count').pipe(catchError(() => of(null))),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((result) => {
        if (result) {
          this.unread.set(result.count);
        }
      });
  }

  protected load(): void {
    this.http.get<AppNotification[]>('/api/notifications').subscribe((list) => this.items.set(list));
  }

  protected open(notification: AppNotification): void {
    if (!notification.read) {
      this.http.post<void>(`/api/notifications/${notification.id}/read`, null).subscribe(() => {
        this.unread.update((count) => Math.max(0, count - 1));
      });
    }
    this.router.navigate(['/tickets', notification.ticketId]);
  }

  protected markAllRead(): void {
    this.http.post<void>('/api/notifications/read-all', null).subscribe(() => {
      this.unread.set(0);
      this.items.update((list) => list.map((notification) => ({ ...notification, read: true })));
    });
  }
}
