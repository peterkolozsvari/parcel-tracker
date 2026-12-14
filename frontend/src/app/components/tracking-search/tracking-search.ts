import { Component, effect, inject, input } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { isValidTrackingNumber, normalizeTrackingNumber } from '../../models/public-tracking.model';

@Component({
  selector: 'app-tracking-search',
  imports: [ReactiveFormsModule, TranslatePipe],
  templateUrl: './tracking-search.html',
  styleUrl: './tracking-search.css',
})
export class TrackingSearch {
  readonly initialValue = input('');
  private readonly router = inject(Router);
  readonly form = new FormGroup({
    trackingNumber: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required,
        (control) => (isValidTrackingNumber(control.value) ? null : { trackingNumber: true }),
      ],
    }),
  });

  constructor() {
    effect(() =>
      this.form.controls.trackingNumber.setValue(this.initialValue(), { emitEvent: false }),
    );
  }
  submit(): void {
    const number = normalizeTrackingNumber(this.form.controls.trackingNumber.value);
    this.form.controls.trackingNumber.setValue(number);
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    this.router.navigate(['/tracking', number]);
  }
}
