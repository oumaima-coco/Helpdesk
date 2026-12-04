import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Holidays, PublicHoliday } from './holidays';

describe('Holidays', () => {
  let httpTesting: HttpTestingController;
  let fixture: ComponentFixture<Holidays>;

  beforeEach(() => {
    localStorage.setItem('helpdesk.language', 'en');
    TestBed.configureTestingModule({
      imports: [Holidays],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    localStorage.clear();
  });

  async function render(holidays: PublicHoliday[]): Promise<void> {
    fixture = TestBed.createComponent(Holidays);
    for (let round = 0; round < 3; round++) {
      fixture.detectChanges();
      await new Promise((resolve) => setTimeout(resolve));
      httpTesting.match('/api/me/language').forEach((request) => request.flush(null));
      httpTesting
        .match((request) => request.method === 'GET' && request.url === '/api/admin/holidays')
        .forEach((request) => request.flush(holidays));
    }
    fixture.detectChanges();
  }

  function page(): HTMLElement {
    return fixture.nativeElement as HTMLElement;
  }

  function type(selector: string, value: string): void {
    const input = page().querySelector(selector) as HTMLInputElement;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  it('lists the holidays entered by the admin with their full date', async () => {
    await render([{ id: 1, date: '2027-03-10', name: 'Eid al-Fitr' }]);

    expect(page().textContent).toContain('Eid al-Fitr');
    expect(page().textContent).toContain('10 March 2027');
  });

  it('sends a new holiday and explains when the date is already a holiday', async () => {
    await render([]);

    type('input[type="date"]', '2027-03-10');
    type('input[formControlName="name"]', '  Eid al-Fitr  ');
    (page().querySelector('form') as HTMLFormElement).requestSubmit();

    const request = httpTesting.expectOne({ method: 'POST', url: '/api/admin/holidays' });
    expect(request.request.body).toEqual({ date: '2027-03-10', name: 'Eid al-Fitr' });
    request.flush({ detail: 'A holiday already exists on 2027-03-10' }, { status: 409, statusText: 'Conflict' });
    fixture.detectChanges();

    expect(page().textContent).toContain('This date is already a holiday.');
  });
});
