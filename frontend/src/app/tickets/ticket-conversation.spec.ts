import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TicketConversation } from './ticket-conversation';
import { TicketComment } from './ticket.model';

const QUESTION: TicketComment = {
  id: 1,
  authorName: 'Demo Agent',
  body: 'Which printer is it?',
  answer: false,
  createdAt: '2026-12-01T09:00:00Z',
};

describe('TicketConversation', () => {
  let httpTesting: HttpTestingController;
  let fixture: ComponentFixture<TicketConversation>;

  beforeEach(() => {
    localStorage.setItem('helpdesk.language', 'en');
    TestBed.configureTestingModule({
      imports: [TicketConversation],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    localStorage.clear();
  });

  async function render(canAnswer: boolean, messages: TicketComment[]): Promise<void> {
    fixture = TestBed.createComponent(TicketConversation);
    fixture.componentRef.setInput('ticketId', 7);
    fixture.componentRef.setInput('waiting', true);
    fixture.componentRef.setInput('canAnswer', canAnswer);
    for (let round = 0; round < 3; round++) {
      fixture.detectChanges();
      await new Promise((resolve) => setTimeout(resolve));
      httpTesting.match('/api/me/language').forEach((request) => request.flush(null));
      httpTesting
        .match((request) => request.method === 'GET' && request.url === '/api/tickets/7/comments')
        .forEach((request) => request.flush(messages));
    }
    fixture.detectChanges();
  }

  function page(): HTMLElement {
    return fixture.nativeElement as HTMLElement;
  }

  it('shows the question to the agent without an answer box', async () => {
    await render(false, [QUESTION]);

    expect(page().textContent).toContain('Which printer is it?');
    expect(page().textContent).toContain("Waiting for the requester's answer.");
    expect(page().querySelector('form')).toBeNull();
  });

  it('lets the requester send one answer', async () => {
    await render(true, [QUESTION]);
    let answered = false;
    fixture.componentInstance.answered.subscribe(() => (answered = true));

    const textarea = page().querySelector('textarea') as HTMLTextAreaElement;
    textarea.value = '  The one on floor 2  ';
    textarea.dispatchEvent(new Event('input'));
    (page().querySelector('form') as HTMLFormElement).requestSubmit();

    const request = httpTesting.expectOne({ method: 'POST', url: '/api/tickets/7/comments' });
    expect(request.request.body).toEqual({ body: 'The one on floor 2' });
    request.flush({ ...QUESTION, id: 2, authorName: 'Demo Requester', body: 'The one on floor 2', answer: true });

    expect(answered).toBe(true);
  });
});
