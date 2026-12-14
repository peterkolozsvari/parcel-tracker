import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { signal } from '@angular/core';
import { beforeEach, afterEach, describe, expect, it, vi } from 'vitest';
import { Home } from './home';
import { AuthService } from '../../services/auth.service';
import { LanguageService } from '../../services/language.service';

describe('Home carousel', () => {
  let fixture: ComponentFixture<Home>;
  let component: Home;
  const user = signal<{ fullName: string } | null>(null);
  let hidden = false;
  let reduced = false;

  beforeEach(async () => {
    vi.useFakeTimers();
    hidden = false;
    reduced = false;
    user.set(null);
    localStorage.removeItem('parcel-tracker.language');
    vi.spyOn(document, 'hidden', 'get').mockImplementation(() => hidden);
    vi.stubGlobal(
      'matchMedia',
      vi.fn(() => ({ matches: reduced, addEventListener: vi.fn(), removeEventListener: vi.fn() })),
    );
    await TestBed.configureTestingModule({
      imports: [Home],
      providers: [provideRouter([]), { provide: AuthService, useValue: { currentUser: user } }],
    }).compileComponents();
  });
  afterEach(() => {
    fixture?.destroy();
    vi.useRealTimers();
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
    localStorage.removeItem('parcel-tracker.language');
    document.documentElement.lang = 'hu';
  });
  function render(): void {
    fixture = TestBed.createComponent(Home);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }
  function advance(ms = 6500): void {
    vi.advanceTimersByTime(ms);
    fixture.detectChanges();
  }

  it('renders the first slide and links to existing shipment and account routes', () => {
    render();
    expect(fixture.nativeElement.querySelector('h1').textContent).toContain('Csomagküldés');
    expect(fixture.nativeElement.querySelector('.primary-action').getAttribute('href')).toBe(
      '/shipments/new',
    );
    expect(fixture.nativeElement.querySelector('.secondary-action').getAttribute('href')).toBe(
      '/registration',
    );
    expect(fixture.nativeElement.querySelectorAll('.hero-visual img')).toHaveLength(3);
  });
  it('rotates automatically and wraps back to the first slide', () => {
    render();
    advance();
    expect(component.currentIndex()).toBe(1);
    advance();
    expect(component.currentIndex()).toBe(2);
    advance();
    expect(component.currentIndex()).toBe(0);
  });
  it('manual navigation wraps and stops automatic rotation', () => {
    render();
    component.previousSlide();
    fixture.detectChanges();
    expect(component.currentIndex()).toBe(2);
    expect(component.paused()).toBe(true);
    advance(13000);
    expect(component.currentIndex()).toBe(2);
    component.nextSlide();
    fixture.detectChanges();
    expect(component.currentIndex()).toBe(0);
  });
  it('pauses over the banner and resumes after the pointer leaves', () => {
    render();
    const hero = fixture.nativeElement.querySelector('.hero');
    hero.dispatchEvent(new MouseEvent('mouseenter'));
    fixture.detectChanges();
    advance(13000);
    expect(component.currentIndex()).toBe(0);
    hero.dispatchEvent(new MouseEvent('mouseleave'));
    fixture.detectChanges();
    advance();
    expect(component.currentIndex()).toBe(1);
  });
  it('does not rotate while a carousel control has keyboard focus', () => {
    render();
    const hero = fixture.nativeElement.querySelector('.hero');
    hero.dispatchEvent(new FocusEvent('focusin', { bubbles: true }));
    fixture.detectChanges();
    advance(13000);
    expect(component.currentIndex()).toBe(0);
    hero.dispatchEvent(new FocusEvent('focusout', { bubbles: true, relatedTarget: null }));
    fixture.detectChanges();
    advance();
    expect(component.currentIndex()).toBe(1);
  });
  it('can pause and restart through the visible control', () => {
    render();
    const button = fixture.nativeElement.querySelector('.rotation-control');
    button.click();
    fixture.detectChanges();
    advance(13000);
    expect(component.currentIndex()).toBe(0);
    button.click();
    fixture.detectChanges();
    advance();
    expect(component.currentIndex()).toBe(1);
  });
  it('stops in a hidden browser tab', () => {
    render();
    hidden = true;
    document.dispatchEvent(new Event('visibilitychange'));
    fixture.detectChanges();
    advance(13000);
    expect(component.currentIndex()).toBe(0);
    hidden = false;
    document.dispatchEvent(new Event('visibilitychange'));
    fixture.detectChanges();
    advance();
    expect(component.currentIndex()).toBe(1);
  });
  it('respects reduced motion while retaining manual navigation', () => {
    reduced = true;
    render();
    advance(13000);
    expect(component.currentIndex()).toBe(0);
    expect(fixture.nativeElement.querySelector('.rotation-control').disabled).toBe(true);
    component.nextSlide();
    fixture.detectChanges();
    expect(component.currentIndex()).toBe(1);
  });
  it('shows the signed-in user and translates a selected slide without losing its position', () => {
    user.set({ fullName: 'Péter' });
    render();
    component.selectSlide(1);
    fixture.detectChanges();
    TestBed.inject(LanguageService).changeLanguage('en');
    fixture.detectChanges();
    expect(component.currentIndex()).toBe(1);
    expect(fixture.nativeElement.querySelector('.welcome-line').textContent).toContain(
      'Welcome, Péter!',
    );
    expect(fixture.nativeElement.querySelector('h1').textContent).toBe(
      'All your parcels in one place.',
    );
    expect(fixture.nativeElement.querySelector('.primary-action').getAttribute('href')).toBe(
      '/my-shipments',
    );
  });
  it('cleans up rotation when the component is destroyed', () => {
    render();
    fixture.destroy();
    vi.advanceTimersByTime(19500);
    expect(component.currentIndex()).toBe(0);
  });
});
