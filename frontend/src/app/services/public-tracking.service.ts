import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ENDPOINTS } from '../config/api.config';
import { normalizeTrackingNumber, PublicTracking } from '../models/public-tracking.model';

@Injectable({ providedIn: 'root' })
export class PublicTrackingService {
  private readonly http = inject(HttpClient);
  getTracking(number: string): Observable<PublicTracking> {
    return this.http.get<PublicTracking>(
      `${API_ENDPOINTS.publicTracking}/${encodeURIComponent(normalizeTrackingNumber(number))}`,
    );
  }
}
