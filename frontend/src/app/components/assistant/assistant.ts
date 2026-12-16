import {
  afterNextRender,
  Component,
  computed,
  DestroyRef,
  effect,
  ElementRef,
  inject,
  Injector,
  signal,
  viewChild,
} from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { AssistantReply, AssistantTurn } from '../../models/assistant.model';
import { AssistantService } from '../../services/assistant.service';
import { LanguageService } from '../../services/language.service';

@Component({
  selector: 'app-assistant',
  imports: [ReactiveFormsModule, RouterLink, TranslatePipe],
  templateUrl: './assistant.html',
  styleUrl: './assistant.css',
  host: { '(document:keydown.escape)': 'close()' },
})
export class Assistant {
  private readonly service = inject(AssistantService);
  private readonly language = inject(LanguageService);
  private readonly injector = inject(Injector);
  private activeRequest?: Subscription;
  private readonly input = viewChild<ElementRef<HTMLTextAreaElement>>('questionInput');
  private readonly launcher = viewChild<ElementRef<HTMLButtonElement>>('launcher');
  readonly open = signal(false);
  readonly loading = signal(false);
  readonly reply = signal<AssistantReply | null>(null);
  readonly error = signal(false);
  readonly history = signal<AssistantTurn[]>([]);
  readonly askedQuestion = signal('');
  readonly previousTurns = computed(() =>
    this.reply() ? this.history().slice(0, -2) : this.history(),
  );
  readonly question = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.maxLength(400)],
  });
  readonly form = new FormGroup({ question: this.question });
  readonly suggestions = [
    'Hogyan adhatok fel csomagot?',
    'Hol módosíthatom a címemet?',
    'Mit jelentenek a státuszok?',
  ];

  constructor() {
    effect(() => {
      this.language.language();
      this.history.set([]);
      this.askedQuestion.set('');
      this.activeRequest?.unsubscribe();
      this.loading.set(false);
      this.reply.set(null);
      this.error.set(false);
    });
    inject(DestroyRef).onDestroy(() => this.activeRequest?.unsubscribe());
  }
  toggle(): void {
    if (this.open()) {
      this.close();
      return;
    }
    this.open.set(true);
    afterNextRender(() => this.input()?.nativeElement.focus(), { injector: this.injector });
  }
  close(): void {
    if (!this.open()) return;
    this.activeRequest?.unsubscribe();
    this.loading.set(false);
    this.open.set(false);
    this.launcher()?.nativeElement.focus();
  }
  newConversation(): void {
    this.activeRequest?.unsubscribe();
    this.loading.set(false);
    this.history.set([]);
    this.askedQuestion.set('');
    this.reply.set(null);
    this.error.set(false);
    this.question.reset('');
    this.input()?.nativeElement.focus();
  }
  suggest(text: string): void {
    if (this.loading()) return;
    this.question.setValue(this.language.translate(text));
    this.submit();
  }
  submit(): void {
    if (this.loading()) return;
    this.question.setValue(this.question.value.trim());
    this.question.markAsTouched();
    if (this.question.invalid) return;
    const question = this.question.value;
    this.askedQuestion.set(question);
    this.loading.set(true);
    this.error.set(false);
    this.reply.set(null);
    this.activeRequest = this.service
      .ask(question, this.language.language(), this.history())
      .subscribe({
        next: (reply) => {
          this.history.update((turns) =>
            [
              ...turns,
              { role: 'USER' as const, text: question },
              { role: 'ASSISTANT' as const, text: reply.answer },
            ].slice(-6),
          );
          this.question.reset('');
          this.reply.set(reply);
          this.loading.set(false);
        },
        error: () => {
          this.error.set(true);
          this.loading.set(false);
        },
      });
  }
}
