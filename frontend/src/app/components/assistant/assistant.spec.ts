import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { Assistant } from './assistant';
import { AssistantService } from '../../services/assistant.service';
import { LanguageService } from '../../services/language.service';
import { AssistantReply } from '../../models/assistant.model';

describe('Help assistant', () => {
  let fixture: ComponentFixture<Assistant>;
  const service = { ask: vi.fn() };
  const reply: AssistantReply = {
    answer: 'A súgó válasza',
    source: 'FAQ',
    links: [{ label: 'Profilom', path: '/my-profile' }],
  };
  beforeEach(async () => {
    localStorage.removeItem('parcel-tracker.language');
    service.ask.mockReset();
    service.ask.mockReturnValue(of(reply));
    await TestBed.configureTestingModule({
      imports: [Assistant],
      providers: [provideRouter([]), { provide: AssistantService, useValue: service }],
    }).compileComponents();
    fixture = TestBed.createComponent(Assistant);
    fixture.detectChanges();
  });
  afterEach(() => {
    fixture.destroy();
    localStorage.removeItem('parcel-tracker.language');
    document.documentElement.lang = 'hu';
  });
  async function open() {
    fixture.nativeElement.querySelector('.assistant-launcher').click();
    fixture.detectChanges();
    await fixture.whenStable();
  }
  it('stays closed without making a request until explicitly opened', async () => {
    expect(fixture.nativeElement.querySelector('[role=dialog]')).toBeNull();
    expect(service.ask).not.toHaveBeenCalled();
    await open();
    expect(fixture.nativeElement.querySelector('[role=dialog]')).not.toBeNull();
    expect(service.ask).not.toHaveBeenCalled();
  });
  it('submits through the actual reactive form event', async () => {
    await open();
    fixture.componentInstance.question.setValue('Hogyan adhatok fel csomagot?');
    fixture.nativeElement
      .querySelector('form')
      .dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
    expect(service.ask).toHaveBeenCalledWith('Hogyan adhatok fel csomagot?', 'hu', []);
  });
  it('blocks blank questions and duplicate submits during a request', async () => {
    await open();
    fixture.componentInstance.question.setValue(' ');
    fixture.componentInstance.submit();
    expect(service.ask).not.toHaveBeenCalled();
    const pending = new Subject<AssistantReply>();
    service.ask.mockReturnValue(pending);
    fixture.componentInstance.question.setValue('Profilom');
    fixture.componentInstance.submit();
    fixture.componentInstance.submit();
    expect(service.ask).toHaveBeenCalledTimes(1);
    expect(fixture.componentInstance.loading()).toBe(true);
    pending.next(reply);
    expect(fixture.componentInstance.loading()).toBe(false);
  });
  it('renders provider text safely and uses router links for curated destinations', async () => {
    service.ask.mockReturnValue(of({ ...reply, answer: '<img src=x onerror=alert(1)>' }));
    await open();
    fixture.componentInstance.suggest('Hol módosíthatom a címemet?');
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.assistant-answer img')).toBeNull();
    expect(fixture.nativeElement.querySelector('.assistant-answer').textContent).toContain(
      '<img src=x',
    );
    expect(fixture.nativeElement.querySelector('.answer-links a').getAttribute('href')).toBe(
      '/my-profile',
    );
    expect(fixture.nativeElement.textContent).toContain('GYIK-alapú segítség');
  });
  it('offers the local FAQ on network failure and allows another question', async () => {
    service.ask.mockReturnValue(throwError(() => new Error('offline')));
    await open();
    fixture.componentInstance.suggest('Hogyan adhatok fel csomagot?');
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role=alert] a').getAttribute('href')).toBe('/faq');
    expect(fixture.componentInstance.loading()).toBe(false);
    service.ask.mockReturnValue(of(reply));
    fixture.componentInstance.submit();
    expect(fixture.componentInstance.error()).toBe(false);
  });
  it('cancels the request on close and supports Escape', async () => {
    const pending = new Subject<AssistantReply>();
    service.ask.mockReturnValue(pending);
    await open();
    fixture.componentInstance.suggest('Hogyan adhatok fel csomagot?');
    expect(pending.observed).toBe(true);
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    fixture.detectChanges();
    expect(pending.observed).toBe(false);
    expect(fixture.componentInstance.open()).toBe(false);
    expect(fixture.componentInstance.loading()).toBe(false);
  });
  it('sends bounded context for follow-up questions and clears it for a new conversation', async () => {
    await open();
    fixture.componentInstance.question.setValue('Szia');
    fixture.componentInstance.submit();
    fixture.componentInstance.question.setValue('És ezt hol találom?');
    fixture.componentInstance.submit();
    expect(service.ask).toHaveBeenLastCalledWith('És ezt hol találom?', 'hu', [
      { role: 'USER', text: 'Szia' },
      { role: 'ASSISTANT', text: reply.answer },
    ]);
    expect(fixture.componentInstance.history()).toHaveLength(4);
    fixture.componentInstance.newConversation();
    expect(fixture.componentInstance.history()).toHaveLength(0);
    expect(fixture.componentInstance.reply()).toBeNull();
  });
  it('explains that missing credentials mean basic help, not a live AI answer', async () => {
    service.ask.mockReturnValue(of({ ...reply, notice: 'A Gemini még nincs beállítva.' }));
    await open();
    fixture.componentInstance.question.setValue('Szia');
    fixture.componentInstance.submit();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.mode-notice').textContent).toContain(
      'nincs beállítva',
    );
  });
  it('updates language labels and discards a pending answer in the old language', async () => {
    const pending = new Subject<AssistantReply>();
    service.ask.mockReturnValue(pending);
    await open();
    fixture.componentInstance.suggest('Hol módosíthatom a címemet?');
    TestBed.inject(LanguageService).changeLanguage('en');
    fixture.detectChanges();
    await fixture.whenStable();
    expect(pending.observed).toBe(false);
    expect(fixture.nativeElement.querySelector('h2').textContent).toBe('Help assistant');
    service.ask.mockReturnValue(of(reply));
    fixture.componentInstance.submit();
    expect(service.ask).toHaveBeenLastCalledWith('Hol módosíthatom a címemet?', 'en', []);
  });
});
