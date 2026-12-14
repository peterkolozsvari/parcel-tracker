# Kezdőoldal és képes banner

Ág: `feature/homepage-carousel`, a `feature/dark-mode` állapotából. A kezdőoldal a sötét és világos palettát, valamint a HU/EN fordításokat is használja.

## Működés

- Három kép/szöveg váltja egymást 6,5 másodpercenként. Nyilakkal és jelölőpontokkal közvetlenül lapozható.
- A kézi lapozás leállítja az automatikus váltást; az Indítás gomb újra engedélyezi.
- Egérrel a banneren vagy a bannerben lévő billentyűzetfókusszal az időzítő szünetel. Elhagyás után folytatódik, ha a felhasználó nem állította le.
- Háttérbe tett böngészőfülnél és csökkentett mozgást kérő rendszerbeállításnál nincs automatikus váltás.
- A timer és az eseményfigyelők a komponens megszűnésekor felszabadulnak.
- A gombok meglévő útvonalakra vezetnek. A feladás, saját lista és profil jogosultságát továbbra is a route guard és a backend ellenőrzi.
- Bejelentkezve az `auth.service.ts` aktuális felhasználójának neve jelenik meg a köszöntésben.

A váltási logika a `frontend/src/app/components/home/home.ts`, az elrendezés a `home.html`, a reszponzív stílusok a `home.css` fájlban találhatók. A fordítások az `i18n/translations.ts` fájlba kerültek.

## Képek

A DPD oldala elrendezési inspiráció; a képek saját, a beépített imagegen eszközzel generált illusztratív fotók, külső logók nélkül. Nem valós működésről készült referenciafotók.

Végleges fájlok:

- `frontend/public/images/home-delivery.webp`
- `frontend/public/images/home-packing.webp`
- `frontend/public/images/home-journey.webp`

A PNG-kből tartalmi átalakítás nélkül WebP-kódolás készült, a kisebb letöltési méretért. A három kép együtt körülbelül 470 KiB.

A generálás közös promptelőtagja:

> Use case: photorealistic-natural. Asset type: wide landscape photographic hero banner for Parcel Tracker, a parcel shipping web application.

A három jelenetprompt:

1. A friendly courier in an unbranded deep teal jacket hands a small kraft cardboard parcel to a woman at a modern European apartment doorway; natural friendly interaction, people on the right half of the frame, soft neutral architecture and negative space on the left.
2. A small business owner carefully closes a kraft cardboard parcel at a tidy wooden packing table in a bright modern studio; hands and parcel prominent on the right half, a softly blurred teal shelf behind, negative space on the left.
3. An unbranded white delivery van parked on a quiet attractive European residential street in morning light, a courier carrying a parcel toward a doorway on the right half of the frame, subtle teal details, airy architecture on the left.

A közös promptzárás:

> Professional editorial photography, realistic anatomy and materials, soft natural daylight, clean contemporary composition, warm human mood, restrained teal and cream palette. Landscape 1536x1024 or wider. No logos, no text, no watermark, no graphic overlays. Keep the main scene legible when cropped to a wide horizontal banner.

## Ellenőrzés

A teljes frontendcsomagban 89 teszt sikeres, a production build elkészült méretfigyelmeztetésekkel. A helyi Chromium futtatható állománya ebben a környezetben hiányzott, a böngésző letöltése pedig nem volt elérhető, ezért valódi böngészős vizuális ellenőrzés nem történt.

Kézi ellenőrzéshez javasolt: 360, 390, 768 és 1440 CSS-pixeles szélesség, világos/sötét téma, HU/EN, lapozás és szünet gomb, billentyűzetfókusz, a három kép olvasható szövegezése.
