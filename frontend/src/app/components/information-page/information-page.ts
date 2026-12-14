import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import { TranslatePipe } from '../../i18n/translate.pipe';

type InformationPageType = 'contact' | 'faq' | 'about';

@Component({
  selector: 'app-information-page',
  imports: [RouterLink, TranslatePipe],
  templateUrl: './information-page.html',
  styleUrl: './information-page.css',
})
export class InformationPage {
  readonly page = toSignal(
    inject(ActivatedRoute).data.pipe(map((data) => data['page'] as InformationPageType)),
    { initialValue: 'about' as InformationPageType },
  );
  readonly questions = [
    {
      question: 'Hogyan adhatok fel csomagot?',
      answer:
        'Jelentkezz be, majd a Csomagfeladás oldalon add meg a címzettet, a címeket és a csomagok adatait. Sikeres rögzítés után követési számot kapsz.',
    },
    {
      question: 'Hol találom a küldeményeimet?',
      answer:
        'Bejelentkezés után a Küldeményeim oldalon láthatod a feladott csomagjaidat. A listát státusz szerint is szűrheted.',
    },
    {
      question: 'Mit jelent a Rögzítve állapot?',
      answer:
        'A küldemény adatait elmentettük. Ez még nem jelenti azt, hogy a futár átvette a csomagot.',
    },
    {
      question: 'Mindig ki kell töltenem a felvételi címet?',
      answer:
        'A Profilom oldalon elmentheted a feladási címedet. Csomagfeladáskor ezt töltjük be, és az adott küldeményhez másik címet is megadhatsz.',
    },
    {
      question: 'Több csomagot is hozzáadhatok egy küldeményhez?',
      answer:
        'Igen. A feladási űrlapon új csomagokat adhatsz hozzá. Mindegyiknél külön megadhatod a súlyt, a leírást és azt, hogy törékeny-e.',
    },
  ];
}
