package hu.kolozsvaripeter.parceltracker.assistant;

import java.text.Normalizer;
import java.util.*;
import static hu.kolozsvaripeter.parceltracker.assistant.AssistantReply.*;

/** Curated public help only. Never include entities, user records or shipment identifiers. */
public enum HelpTopic {
    REGISTER("/registration", "Regisztráció", "Registration",
        "A Regisztráció oldalon a neved, email-címed és jelszavad megadásával hozhatsz létre fiókot. Ezután a Bejelentkezés oldalon tudsz belépni.",
        "Create an account on the Registration page using your name, email address and password. You can then sign in on the Login page.",
        "regisztr, register, registration, account, fiok"),
    LOGIN("/login", "Bejelentkezés", "Login",
        "A Bejelentkezés oldalon az email-címeddel és jelszavaddal léphetsz be. Csomagfeladáshoz és a saját küldeményeid megtekintéséhez bejelentkezés szükséges. Ha nem tudsz belépni, keresd a Kapcsolat oldalt.",
        "Sign in on the Login page using your email address and password. Creating shipments and viewing your own shipments requires signing in. If you cannot sign in, see the Contact page.",
        "bejelentkez, belep, login, log in, sign in, password, jelsz"),
    PROFILE("/my-profile", "Profilom", "My profile",
        "A Profilom oldalon módosíthatod a nevedet, telefonszámodat és a mentett feladási címedet. Csomagfeladáskor ezt a címet töltjük be; az adott küldeményhez másik címet is megadhatsz. Az email-cím ezen a felületen nem módosítható.",
        "On My profile you can edit your name, phone number and saved pickup address. The address is filled in when you create a shipment, and you can use a different address for that shipment. The email address cannot be edited on this page.",
        "profil, profile, cim, address, pickup, felveteli, telefonszam, phone, mentett"),
    PARCELS("/shipments/new", "Csomagfeladás", "Send a parcel",
        "Egy küldeményhez több csomagot is hozzáadhatsz. Minden csomagnál külön add meg a súlyt kilogrammban, legfeljebb két tizedesjeggyel, és igény szerint a leírást és a törékenységet. A súly legalább 0,01 kg legyen.",
        "You can add multiple parcels to a shipment. Enter each parcel’s weight in kilograms with up to two decimal places, and optionally its description and fragility. The minimum weight is 0.01 kg.",
        "suly, weight, kg, toreken, fragil, leiras, description, tobb csomag, multiple parcel"),
    SEND("/shipments/new", "Csomagfeladás", "Send a parcel",
        "Bejelentkezés után a Csomagfeladás oldalon add meg a címzettet, a felvételi és kézbesítési címet, majd a csomagok adatait. Sikeres rögzítés után követési számot kapsz. Az asszisztens csak útmutatót ad; az űrlapot neked kell kitöltened és beküldened.",
        "After signing in, open Send a parcel and enter the recipient, pickup and delivery addresses, and parcel details. You receive a tracking number after successful registration. This assistant provides guidance; you must complete and submit the form yourself.",
        "felad, adhatok fel, adjak fel, adok fel, kuldes, kuldeni, kuldjek, send, sending, create shipment"),
    STATUS("/my-shipments", "Küldeményeim", "My shipments",
        "Rögzítve: az adatokat elmentettük, a futár még nem vette át a csomagot. Futár hozzárendelve: kijelöltük a futárt. Felvéve: a futár átvette. Szállítás alatt: úton van. Kézbesítve: átadták. Sikertelen kézbesítés: az átadás nem sikerült. Törölve: a küldeményt törölték. Konkrét csomagállapotot vagy érkezési időt nem tudok lekérdezni.",
        "Registered: details are saved; the parcel has not been collected yet. Courier assigned: a courier has been selected. Picked up: the courier has collected it. In transit: it is on its way. Delivered: it has been handed over. Delivery failed: the handover was unsuccessful. Cancelled: the shipment was cancelled. I cannot look up a specific parcel’s status or arrival time.",
        "status, allapot, rogzitve, felveve, szallitas, kezbesit, delivered, transit, cancelled, failed, erkez, arrival"),
    SHIPMENTS("/my-shipments", "Küldeményeim", "My shipments",
        "Bejelentkezés után a Küldeményeim oldalon találod a saját feladásaidat. Státusz szerint szűrhetsz és lapozhatsz a találatok között. Egy küldeményt megnyitva láthatod a részleteit és az állapottörténetét. Az asszisztens ezeket az adatokat nem látja.",
        "After signing in, My shipments shows your own shipments. You can filter by status and browse the result pages. Open a shipment to see its details and status history. This assistant cannot access that data.",
        "kuldemenyeim, csomagjaim, my shipment, my parcel, kovetes, tracking, nyomkovet, lista, list, reszlet, details, history, elozmeny"),
    CONTACT("/contact", "Kapcsolat", "Contact",
        "A Kapcsolat oldalon az info@parceltracker.hu email-címre mutató linket találod. Személyes ügyet vagy technikai problémát ott jelezhetsz; az asszisztens nem tud ügyet intézni vagy adatot módosítani.",
        "The Contact page links to info@parceltracker.hu. Use it for account-specific or technical questions; this assistant cannot handle cases or change data.",
        "kapcsolat, contact, support, ugyfelszolgalat, hiba, error"),
    GENERAL("/faq", "Gyakori kérdések", "Frequently asked questions",
        "A ParcelTracker használatáról tudok tájékoztatást adni: regisztráció, bejelentkezés, csomagfeladás, mentett cím, csomagadatok és státuszok. A fiókod és a küldeményeid adatait nem tudom lekérdezni, műveleteket nem végzek. Írd le másképp a kérdésed, vagy nézd meg a gyakori kérdéseket.",
        "I can explain how to use ParcelTracker: registration, login, sending parcels, saved addresses, parcel details and statuses. I cannot look up your account or shipment records or perform actions. Try rephrasing your question or open the frequently asked questions.", "");

    final String path, huLabel, enLabel, huAnswer, enAnswer;
    final List<String> keywords;
    HelpTopic(String path, String huLabel, String enLabel, String huAnswer, String enAnswer, String keywords) {
        this.path = path; this.huLabel = huLabel; this.enLabel = enLabel;
        this.huAnswer = huAnswer; this.enAnswer = enAnswer;
        this.keywords = Arrays.stream(keywords.split(", ")).filter(s -> !s.isBlank()).toList();
    }
    public AssistantReply reply(Language language, Source source) {
        boolean english = language == Language.EN;
        var links = new ArrayList<Link>();
        links.add(new Link(english ? enLabel : huLabel, path));
        if (this == GENERAL || this == LOGIN) links.add(new Link(english ? CONTACT.enLabel : CONTACT.huLabel, CONTACT.path));
        return new AssistantReply(english ? enAnswer : huAnswer, source, links);
    }
    public static String knowledge(Language language) {
        return Arrays.stream(values()).map(topic -> topic.name() + ": " +
            (language == Language.EN ? topic.enAnswer : topic.huAnswer)).collect(java.util.stream.Collectors.joining("\n"));
    }
    public static AssistantReply greeting(String question, Language language) {
        String text = question.toLowerCase(Locale.ROOT).replaceAll("[!?. ,]+", " ").strip();
        if (java.util.Set.of("köszi", "koszi", "köszönöm", "koszonom", "thanks", "thank you").contains(text)) {
            return new AssistantReply(language == Language.EN ? "You're welcome! Is there anything else I can help with?" : "Szívesen! Segíthetek még valamiben?", Source.FAQ, List.of());
        }
        if (!java.util.Set.of("szia", "sziasztok", "szervusz", "helló", "hello", "helloka", "hali", "hi", "hey", "jó napot", "jo napot", "jó reggelt", "jo reggelt").contains(text)) return null;
        return new AssistantReply(language == Language.EN
            ? "Hi! How can I help you use ParcelTracker? You can ask freely about sending parcels, your profile or shipment statuses."
            : "Szia! Miben segíthetek a ParcelTracker használatával kapcsolatban? Kérdezhetsz például a csomagfeladásról, a profilodról vagy a státuszokról.", Source.FAQ, List.of());
    }
    public static List<HelpTopic> hints(String question) {
        String normalized = Normalizer.normalize(question.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[^a-z0-9 ]", " ").replaceAll(" +", " ").strip();
        return Arrays.stream(values()).filter(t -> t != GENERAL)
                .filter(t -> score(t, normalized) > 0)
                .sorted(Comparator.<HelpTopic>comparingInt(t -> score(t, normalized)).reversed())
                .limit(4).toList();
    }
    private static int score(HelpTopic topic, String input) {
        return (int) topic.keywords.stream().filter(input::contains).count();
    }
}
