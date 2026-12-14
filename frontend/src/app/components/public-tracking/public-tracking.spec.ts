import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { BehaviorSubject } from 'rxjs';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { PublicTracking } from './public-tracking';
import { TrackingSearch } from '../tracking-search/tracking-search';
import { LanguageService } from '../../services/language.service';
import { API_ENDPOINTS } from '../../config/api.config';

describe('Public tracking', () => {
  let http: HttpTestingController;
  let params: BehaviorSubject<ReturnType<typeof convertToParamMap>>;
  const url = `${API_ENDPOINTS.publicTracking}/AB123CD456`;
  beforeEach(() => {
    localStorage.removeItem('parcel-tracker.language');
    params = new BehaviorSubject(convertToParamMap({ trackingNumber: 'AB123CD456' }));
    TestBed.configureTestingModule({
      imports: [PublicTracking, TrackingSearch],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ActivatedRoute, useValue: { paramMap: params } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => {
    http.verify();
    localStorage.removeItem('parcel-tracker.language');
    document.documentElement.lang = 'hu';
  });
  function render() {
    const fixture = TestBed.createComponent(PublicTracking);
    fixture.detectChanges();
    return fixture;
  }
  it('shows an empty search without a request when no number is supplied', () => {
    params.next(convertToParamMap({}));
    const fixture = render();
    expect(fixture.componentInstance.state().error).toBe('');
    http.expectNone(() => true);
  });
  it('does not request malformed route parameters', () => {
    params.next(convertToParamMap({ trackingNumber: 'invalid' }));
    const fixture = render();
    expect(fixture.nativeElement.textContent).toContain('Ellenőrizd');
    http.expectNone(() => true);
  });
  it('requests the public endpoint without credentials and renders English history', () => {
    const fixture = render();
    const request = http.expectOne(url);
    expect(request.request.method).toBe('GET');
    expect(request.request.withCredentials).toBe(false);
    expect(request.request.headers.has('X-CSRF-TOKEN')).toBe(false);
    request.flush({
      trackingNumber: 'AB123CD456',
      status: 'DELIVERED',
      events: [
        { status: 'REGISTERED', occurredAt: '2026-12-10T10:00:00+01:00' },
        { status: 'DELIVERED', occurredAt: '2026-12-11T12:00:00+01:00' },
      ],
    });
    TestBed.inject(LanguageService).changeLanguage('en');
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Parcel tracking');
    expect(fixture.nativeElement.textContent).toContain('Delivered');
    expect(fixture.nativeElement.querySelectorAll('time')).toHaveLength(2);
    expect(fixture.nativeElement.querySelector('time').getAttribute('datetime')).toBe(
      '2026-12-10T10:00:00+01:00',
    );
  });
  it.each([
    [404, 'Nem található'],
    [400, 'Ellenőrizd'],
    [500, 'most nem érhető el'],
  ])('handles HTTP %s and permits retry', (status, message) => {
    const fixture = render();
    http.expectOne(url).flush({}, { status: Number(status), statusText: 'Failure' });
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role=alert]').textContent).toContain(message);
    fixture.nativeElement.querySelector('.retry-button').click();
    http.expectOne(url).flush({ trackingNumber: 'AB123CD456', status: 'REGISTERED', events: [] });
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.tracking-result')).not.toBeNull();
  });
  it('cancels the previous request when the tracking number changes', () => {
    const fixture = render();
    const oldRequest = http.expectOne(url);
    params.next(convertToParamMap({ trackingNumber: 'BC123DE456' }));
    expect(oldRequest.cancelled).toBe(true);
    http
      .expectOne(`${API_ENDPOINTS.publicTracking}/BC123DE456`)
      .flush({ trackingNumber: 'BC123DE456', status: 'IN_TRANSIT', events: [] });
    expect(fixture.componentInstance.state().result?.trackingNumber).toBe('BC123DE456');
  });
  it.each(['', 'abc', 'AB123CD450', 'AB123CD45I', 'AB123CD45O', 'AB123CD4567'])(
    'rejects invalid search %s without navigation',
    (value) => {
      const fixture = TestBed.createComponent(TrackingSearch);
      fixture.detectChanges();
      const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
      fixture.componentInstance.form.controls.trackingNumber.setValue(value);
      fixture.nativeElement
        .querySelector('form')
        .dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
      fixture.detectChanges();
      expect(navigate).not.toHaveBeenCalled();
      expect(fixture.nativeElement.textContent).toContain('Ellenőrizd');
    },
  );
  it('normalizes lowercase and whitespace before navigation', () => {
    const fixture = TestBed.createComponent(TrackingSearch);
    fixture.detectChanges();
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    fixture.componentInstance.form.controls.trackingNumber.setValue(' ab123cd456 ');
    fixture.componentInstance.submit();
    expect(navigate).toHaveBeenCalledWith(['/tracking', 'AB123CD456']);
  });
});
