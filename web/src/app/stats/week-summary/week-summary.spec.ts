import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Subject, of, throwError } from 'rxjs';
import { WeekSummary } from '../../core/models';
import { StatsService } from '../../core/stats.service';
import { WeekSummaryCard } from './week-summary';

const summary: WeekSummary = {
  weekStart: '2026-12-14',
  weekEnd: '2026-12-20',
  summary: 'A synthetic summary.',
};

describe('WeekSummaryCard', () => {
  let statsService: { summarize: ReturnType<typeof vi.fn> };
  let fixture: ComponentFixture<WeekSummaryCard>;

  function el(testId: string): HTMLElement {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  async function clickSummarize(): Promise<void> {
    (el('summarize') as HTMLButtonElement).click();
    await fixture.whenStable();
  }

  beforeEach(async () => {
    statsService = { summarize: vi.fn().mockReturnValue(of(summary)) };
    TestBed.configureTestingModule({
      imports: [WeekSummaryCard],
      providers: [{ provide: StatsService, useValue: statsService }],
    });
    fixture = TestBed.createComponent(WeekSummaryCard);
    fixture.componentRef.setInput('weekStart', '2026-12-14');
    await fixture.whenStable();
  });

  it('shows the summary and says an AI wrote it', async () => {
    await clickSummarize();

    expect(statsService.summarize).toHaveBeenCalledWith('2026-12-14');
    expect(el('summary').textContent).toContain('A synthetic summary.');
    expect(fixture.nativeElement.textContent).toContain('Written by Claude');
    expect(el('summarize').textContent).toContain('Summarize again');
  });

  it('disables the button while Claude is writing', async () => {
    const summary$ = new Subject<WeekSummary>();
    statsService.summarize.mockReturnValue(summary$);

    await clickSummarize();
    expect(el('summary-loading')).not.toBeNull();
    expect((el('summarize') as HTMLButtonElement).disabled).toBe(true);

    summary$.next(summary);
    await fixture.whenStable();
    expect(el('summary-loading')).toBeNull();
    expect((el('summarize') as HTMLButtonElement).disabled).toBe(false);
  });

  it("shows the API's message on a 503 and can try again", async () => {
    statsService.summarize.mockReturnValueOnce(
      throwError(
        () => new HttpErrorResponse({ status: 503, error: { detail: 'Please try again.' } }),
      ),
    );

    await clickSummarize();
    const alert = () => fixture.nativeElement.querySelector('[role="alert"]') as HTMLElement | null;
    expect(alert()!.textContent).toContain('Please try again.');

    await clickSummarize();
    expect(alert()).toBeNull();
    expect(el('summary').textContent).toContain('A synthetic summary.');
  });

  it('drops the summary, and one still on its way, when the week changes', async () => {
    await clickSummarize();
    fixture.componentRef.setInput('weekStart', '2026-12-07');
    await fixture.whenStable();
    expect(el('summary')).toBeNull();

    const late$ = new Subject<WeekSummary>();
    statsService.summarize.mockReturnValue(late$);
    await clickSummarize();
    fixture.componentRef.setInput('weekStart', '2026-11-30');
    await fixture.whenStable();
    late$.next(summary);
    await fixture.whenStable();
    expect(el('summary')).toBeNull();
    expect(el('summary-loading')).toBeNull();
  });
});
