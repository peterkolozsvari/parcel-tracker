import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, switchMap, timeout } from 'rxjs';
import { API_ENDPOINTS } from '../config/api.config';
import { AssistantReply, AssistantTurn } from '../models/assistant.model';
import { CsrfService } from './csrf.service';
import { Language } from './language.service';

@Injectable({ providedIn: 'root' })
export class AssistantService {
  private readonly http = inject(HttpClient);
  private readonly csrf = inject(CsrfService);
  ask(
    question: string,
    language: Language,
    history: AssistantTurn[] = [],
  ): Observable<AssistantReply> {
    return this.csrf.getToken().pipe(
      switchMap((token) =>
        this.http.post<AssistantReply>(
          API_ENDPOINTS.assistant,
          {
            question: question.trim(),
            language: language.toUpperCase(),
            history: history.slice(-6),
          },
          { withCredentials: true, headers: { [token.headerName]: token.token } },
        ),
      ),
      timeout(15000),
    );
  }
}
