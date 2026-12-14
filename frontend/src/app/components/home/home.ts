import { DOCUMENT } from '@angular/common';
import { Component, computed, DestroyRef, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { TrackingSearch } from '../tracking-search/tracking-search';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-home',
  imports: [RouterLink, TranslatePipe, TrackingSearch],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home {
  protected readonly user = inject(AuthService).currentUser;
  private readonly document = inject(DOCUMENT);
  private readonly destroyRef = inject(DestroyRef);
  private readonly motionPreference = this.document.defaultView?.matchMedia?.(
    '(prefers-reduced-motion: reduce)',
  );
  readonly reducedMotion = signal(this.motionPreference?.matches ?? false);
  readonly currentIndex = signal(0);
  readonly paused = signal(false);
  readonly hovered = signal(false);
  readonly focused = signal(false);
  readonly pageHidden = signal(this.document.hidden);
  readonly slides = [
    {
      image: '/images/home-delivery.webp',
      label: 'EGYSZERŰ FELADÁS',
      title: 'Csomagküldés, egyszerűen.',
      description: 'Add fel csomagodat, és kövesd az útját a felvételtől a kézbesítésig.',
      action: 'Küldemény feladása',
      route: '/shipments/new',
    },
    {
      image: '/images/home-packing.webp',
      label: 'MINDEN EGY HELYEN',
      title: 'Egy helyen az összes csomagod.',
      description:
        'Nézd át küldeményeidet, ellenőrizd az állapotukat, és találd meg a részleteket néhány kattintással.',
      action: 'Küldeményeim',
      route: '/my-shipments',
    },
    {
      image: '/images/home-journey.webp',
      label: 'ÁTLÁTHATÓ CSOMAGKÖVETÉS',
      title: 'Minden lépés követhető.',
      description:
        'A feladástól a kézbesítésig egy helyen láthatod a csomagod állapotát és az események történetét.',
      action: 'Csomagjaim megtekintése',
      route: '/my-shipments',
    },
  ] as const;
  readonly activeSlide = computed(() => this.slides[this.currentIndex()]);
  readonly isPlaying = computed(
    () =>
      !this.paused() &&
      !this.hovered() &&
      !this.focused() &&
      !this.pageHidden() &&
      !this.reducedMotion(),
  );

  constructor() {
    effect((onCleanup) => {
      if (!this.isPlaying()) return;
      const timer = setInterval(
        () => this.currentIndex.update((index) => (index + 1) % this.slides.length),
        6500,
      );
      onCleanup(() => clearInterval(timer));
    });
    const onVisibilityChange = (): void => this.pageHidden.set(this.document.hidden);
    const onMotionChange = (event: MediaQueryListEvent): void =>
      this.reducedMotion.set(event.matches);
    this.document.addEventListener('visibilitychange', onVisibilityChange);
    this.motionPreference?.addEventListener('change', onMotionChange);
    this.destroyRef.onDestroy(() => {
      this.document.removeEventListener('visibilitychange', onVisibilityChange);
      this.motionPreference?.removeEventListener('change', onMotionChange);
    });
  }

  selectSlide(index: number): void {
    if (!Number.isInteger(index) || index < 0 || index >= this.slides.length) return;
    this.paused.set(true);
    this.currentIndex.set(index);
  }
  nextSlide(): void {
    this.selectSlide((this.currentIndex() + 1) % this.slides.length);
  }
  previousSlide(): void {
    this.selectSlide((this.currentIndex() + this.slides.length - 1) % this.slides.length);
  }
  toggleRotation(): void {
    this.paused.update((value) => !value);
  }
  handleFocusOut(event: FocusEvent): void {
    if (!(event.currentTarget as HTMLElement).contains(event.relatedTarget as Node | null))
      this.focused.set(false);
  }
}
