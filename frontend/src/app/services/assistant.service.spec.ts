import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AssistantService } from './assistant.service';
import { API_ENDPOINTS } from '../config/api.config';

describe('AssistantService', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  it('uses the existing masked CSRF flow and sends only the question and language', () => {
    TestBed.inject(AssistantService).ask('  How do I send a parcel?  ', 'en').subscribe();
    http.expectOne(API_ENDPOINTS.csrf).flush({ headerName: 'X-CSRF-TOKEN', token: 'masked-token' });
    const request = http.expectOne(API_ENDPOINTS.assistant);
    expect(request.request.method).toBe('POST');
    expect(request.request.withCredentials).toBe(true);
    expect(request.request.headers.get('X-CSRF-TOKEN')).toBe('masked-token');
    expect(request.request.body).toEqual({
      question: 'How do I send a parcel?',
      language: 'EN',
      history: [],
    });
    expect(request.request.headers.has('x-goog-api-key')).toBe(false);
    request.flush({ answer: 'Help', source: 'FAQ', links: [] });
  });
});
