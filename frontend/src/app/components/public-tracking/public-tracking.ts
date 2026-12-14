import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, combineLatest, concat, map, of, startWith, Subject, switchMap } from 'rxjs';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { SHIPMENT_STATUS_LABELS } from '../../models/shipment.model';
import {
  isValidTrackingNumber,
  normalizeTrackingNumber,
  PublicTracking as TrackingResult,
} from '../../models/public-tracking.model';
import { PublicTrackingService } from '../../services/public-tracking.service';
import { TrackingSearch } from '../tracking-search/tracking-search';

interface TrackingState {
  loading: boolean;
  result: TrackingResult | null;
  error: string;
}

@Component({
  selector: 'app-public-tracking',
  imports: [DatePipe, RouterLink, TranslatePipe, TrackingSearch],
  templateUrl: './public-tracking.html',
  styleUrl: './public-tracking.css',
})
export class PublicTracking {
  private readonly route = inject(ActivatedRoute);
  private readonly service = inject(PublicTrackingService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly reload = new Subject<void>();
  readonly trackingNumber = signal('');
  readonly statusLabels = SHIPMENT_STATUS_LABELS;
  readonly state = signal<TrackingState>({ loading: false, result: null, error: '' });

  constructor() {
    combineLatest([this.route.paramMap, this.reload.pipe(startWith(undefined))])
      .pipe(
        switchMap(([params]) => {
          const number = normalizeTrackingNumber(params.get('trackingNumber') ?? '');
          this.trackingNumber.set(number);
          if (!number) return of<TrackingState>({ loading: false, result: null, error: '' });
          if (!isValidTrackingNumber(number))
            return of<TrackingState>({
              loading: false,
              result: null,
              error: 'Ellenőrizd a 10 karakteres követési számot.',
            });
          return concat(
            of<TrackingState>({ loading: true, result: null, error: '' }),
            this.service.getTracking(number).pipe(
              map((result) => ({ loading: false, result, error: '' })),
              catchError((error) =>
                of<TrackingState>({
                  loading: false,
                  result: null,
                  error:
                    error.status === 404
                      ? 'Nem található küldemény ezzel a követési számmal.'
                      : error.status === 400
                        ? 'Ellenőrizd a 10 karakteres követési számot.'
                        : 'A csomagkövetés most nem érhető el. Próbáld újra később.',
                }),
              ),
            ),
          );
        }),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((state) => this.state.set(state));
  }
  retry(): void {
    this.reload.next();
  }
}
