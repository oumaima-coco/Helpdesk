import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { NotificationBell } from './notification-bell';
import { AppNotification } from './notification.model';

const INFO_REQUESTED: AppNotification = {
  id: 11,
  ticketId: 7,
  ticketReference: 'HD-2026-0007',
  ticketTitle: 'Printer prints blank pages',
  type: 'INFO_REQUESTED',
  actorName: 'Demo Agent',
  read: false,
  createdAt: '2026-12-01T09:00:00Z',
};

describe('NotificationBell', () => {
  let httpTesting: HttpTestingController;
  let fixture: ComponentFixture<NotificationBell>;

  beforeEach(() => {
    localStorage.setItem('helpdesk.language', 'en');
    TestBed.configureTestingModule({
      imports: [NotificationBell],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    localStorage.clear();
  });

  async function settle(unread: number, list: AppNotification[]): Promise<void> {
    for (let round = 0; round < 3; round++) {
      fixture.detectChanges();
      await new Promise((resolve) => setTimeout(resolve));
      httpTesting.match('/api/me/language').forEach((request) => request.flush(null));
      httpTesting.match('/api/notifications/unread-count').forEach((request) => request.flush({ count: unread }));
      httpTesting
        .match((request) => request.method === 'GET' && request.url === '/api/notifications')
        .forEach((request) => request.flush(list));
    }
    fixture.detectChanges();
  }

  function badge(): string | undefined {
    return (fixture.nativeElement as HTMLElement).querySelector('.mat-badge-content')?.textContent?.trim();
  }

  it('shows how many notifications are unread', async () => {
    fixture = TestBed.createComponent(NotificationBell);
    await settle(2, []);

    expect(badge()).toBe('2');
  });

  it('opens a notification, marks it as read and goes to the ticket', async () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    fixture = TestBed.createComponent(NotificationBell);
    await settle(1, []);

    ((fixture.nativeElement as HTMLElement).querySelector('button') as HTMLButtonElement).click();
    await settle(1, [INFO_REQUESTED]);

    const item = document.querySelector('.mat-mdc-menu-panel .item') as HTMLButtonElement;
    expect(item.textContent).toContain('Information requested');
    expect(item.textContent).toContain('HD-2026-0007');

    item.click();
    httpTesting.expectOne({ method: 'POST', url: '/api/notifications/11/read' }).flush(null);
    fixture.detectChanges();

    expect(navigate).toHaveBeenCalledWith(['/tickets', 7]);
    expect((fixture.nativeElement as HTMLElement).querySelector('.mat-badge-hidden')).not.toBeNull();
  });
});
