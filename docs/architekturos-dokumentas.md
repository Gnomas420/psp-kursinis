# Architektūros dokumentas

**Projektas:** PartijaPro. Sistema drabužių perpardavėjams: nupirktos partijos kainą paskirsto kiekvienai prekei, pasiūlo pardavimo kainas ir pasako, kada prekę atpiginti. Kiekviena organizacija (klientas) turi savo duomenis ir savo kainodaros nustatymus.

## Projektavimas galutinėje sistemoje

**Naudotojo veiksmas:** prisijungęs vartotojas (`ona`, organizacija „Vintažo lobis“) sukuria partiją: 180 € + 20 € pristatymas, striukė (ranka 50 €), 3 džinsai, 9 marškinėliai. Sistema grąžina kiekvienos prekės savikainą, rekomenduojamą ir minimalią kainą: džinsai 20 € / 40 € / 24 €. Kokia taisykle skaičiuojama, priklauso nuo **tos organizacijos nustatymų** (III etapo sprendimas).

### Sistemos schema

```mermaid
flowchart LR
    U[Vartotojas] -->|forma| UI[Naršyklė<br/>app.js]
    UI -->|POST /api/batches<br/>Authorization: Basic| SEC[SecurityConfig<br/>kas prisijungęs, kokia rolė]
    SEC -->|AppUser su tenantId| C[BatchController]
    C -->|tenantId + partija| S[BatchService]
    S -->|tenantId| DB[(PostgreSQL / H2)]
    DB -->|Tenant: antkainiai,<br/>pasirinktos taisyklės| S
    S -->|tenant.pricingEngine| E[PricingEngine]
    E --> A[CostAllocationStrategy<br/>PAGAL_SVORI arba PAGAL_RINKOS_KAINA]
    E --> P[PriceCalculator]
    E -->|savikainos ir kainos| S
    S -->|išsaugo su tenant_id| DB
    S -->|JSON su kainomis| UI
```

| Komponentas | Atsakomybė šiame scenarijuje | Vieta kode |
|---|---|---|
| Naršyklė | Surenka formą, siunčia JSON su `Authorization` antrašte, parodo kainas | `static/app.js`, `submitBatch` |
| SecurityConfig | Patikrina vartotoją ir slaptažodį, nustato rolę. `PUT /api/settings` leidžia tik `SAVININKAS` | `user/SecurityConfig.java` |
| BatchController | Iš prisijungusio vartotojo paima `tenantId`. Iš užklausos jo neima | `batch/BatchController.java`, `create` |
| BatchService | Užkrauna kliento nustatymus ir kategorijas, sudaro įvestį, kviečia skaičiavimą, išsaugo | `batch/BatchService.java`, `create` |
| Tenant | Pagal kliento nustatymus sukuria `PricingEngine` su pasirinktomis taisyklėmis | `tenant/Tenant.java`, `pricingEngine` |
| PricingEngine | Pagrindinis modulis: R1–R5. Žino tik sąsajas | `pricing/PricingEngine.java`, `calculate` |
| CostAllocationStrategy | Paskirsto savikainą (pagal svorį arba pagal rinkos kainą) | `pricing/WeightedCostAllocation.java`, `pricing/MarketPriceCostAllocation.java` |
| PriceCalculator | Kaina su antkainiu ir mokesčiu, rinkos kainos riba | `pricing/PriceCalculator.java` |
| Duomenų bazė | Visos kliento lentelės turi `tenant_id` | `batch/BatchRepository.java` |

**Pasirinkimas ir jo pagrindimas:** Strategy šablonas. `PricingEngine` gauna dvi sąsajas (`CostAllocationStrategy`, `MarkdownPolicy`) ir nežino, kuri konkreti taisyklė naudojama. Kuri taisyklė, nusprendžia kliento nustatymas:

```java
public PricingEngine pricingEngine() {
    return new PricingEngine(costAllocation.create(), markdown.create());
}
```

(`tenant/Tenant.java`). Problema, kurią tai išsprendžia: skirtingi perpardavėjai skaičiuoja skirtingai. Be šablono `PricingEngine` turėtų `if (klientas nori X) ... else ...` ir kiekviena nauja taisyklė keistų jau veikiantį kodą. Dabar nauja taisyklė = nauja klasė + viena eilutė enum'e (`CostAllocationType` arba `MarkdownType`). Tai patikrinta: [kokybės atributo bandymas](kokybes-atributo-bandymas.md).

**Nedidelis pakeitimas ir testas:** sezoninė nuolaida dabar 20 %. Norint 30 %, keisčiau `SeasonalMarkdownPolicy.springSale()` skaičių `0.20` į `0.30`. Testas `SeasonalMarkdownPolicyTest.priceDropsTwentyPercentInSpring`: kaina 40 €, minimali 24 €, data balandžio 15 d. Dabar laukiama 32 €, po pakeitimo turėtų būti 28 €.

**II etapo testai:** `./mvnw test` paleidžia ir senus testus (`PricingEngineTest`, `BatchApiTest`, `TenantIsolationTest`). Jie rodo, kad pagrindinė funkcija tebeveikia. `RolesAndSettingsTest.changingLobisSettingChangesOnlyLobisPrices` įrodo, kad kliento nustatymas tikrai keičia skaičiavimą.

## Pagrindinis kokybės atributas

**Atributas ir sprendimas:** keičiamumas. Svarbu, nes perpardavėjai skaičiuoja skirtingai ir naujos taisyklės neturi sugadinti veikiančių. Sprendimas: Strategy šablonas (aprašyta aukščiau).

**Pakartojamas bandymas:** pridėtos dvi naujos taisyklės (pagal rinkos kainą, sezoninis) atskirame commit'e `f12aa98`. Komandos ir pilnas rezultatas: [kokybes-atributo-bandymas.md](kokybes-atributo-bandymas.md).

| Sėkmės kriterijus | Faktinis rezultatas | Išvada |
|---|---|---|
| Esamose taisyklėse ir `PricingEngine` 0 pakeistų eilučių, seni testai praeina, naujoms taisyklėms ≥ 3 testai | `git diff --stat` rodo tik 2 naujas klases, 2 naujus testų failus ir po 1 eilutę 2 enum'uose. Testai: prieš 23/23, po 30/30 | Pasiekta |

## SaaS veikimas ir paleidimas

**Prisijungimas ir klientų izoliacija:** prisijungiama per HTTP Basic (`user/SecurityConfig.java`). Vartotojas (`user/AppUser.java`) turi `tenantId`. Controller'is ima `tenantId` iš prisijungusio vartotojo, ne iš užklausos. Partija ieškoma tik su `findByIdAndTenantId(id, tenantId)`. Kai `jonas` („Antra spinta“) užklausoje nurodo „Vintažo lobio“ partijos ID ir bando ją skaityti ar ištrinti, gauna `404 Partija 1 nerasta`, o partija lieka. Testai: `TenantIsolationTest`.

**Rolės:** `PUT /api/settings` (kainodaros nustatymų keitimas) leidžiamas tik rolei `SAVININKAS` (`SecurityConfig`, eilutė su `hasRole`). `ona` (savininkė) gauna `200`, `petras` (padėjėjas) gauna `403 Šiam veiksmui neturite teisių`. Padėjėjas partijas kurti gali. Testas: `RolesAndSettingsTest`.

**Kliento konfigūracija:** „Vintažo lobio“ antkainis pakeistas iš 100 % į 50 %. Ta pati partija (vieni džinsai už 20 €): prieš pakeitimą lobis 40 €, spinta 38 €. Po pakeitimo lobis 30 €, spinta vis dar 38 €. Testas: `RolesAndSettingsTest.changingLobisSettingChangesOnlyLobisPrices`.

**API užklausa:** `POST /api/batches`. Kiekviena užklausa atsineša `Authorization` antraštę. Serveris iš DB užkrauna vartotoją, jo organizaciją ir nustatymus, sukuria naują `PricingEngine`, suskaičiuoja ir įrašo į DB. Sesija neišsaugoma (`SessionCreationPolicy.STATELESS`), atmintyje nieko nelieka. Todėl užklausą gali aptarnauti bet kuris serverio procesas, prijungtas prie tos pačios DB.

**Vietinis paleidimas:**

```bash
cp .env.example .env
docker compose up --build
```

Paruošimas aprašytas [README](../README.md). `docker-compose.yml` perduoda kintamuosius iš `.env` (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `DEMO_DATA`, `DEMO_PASSWORD`) į konteinerius, o `application.properties` juos skaito per `${DB_URL:...}`.

## Architektūros dokumentas ir AI

### Kas pasikeitė nuo I etapo ir kodėl

Pradinis projektas: [projektavimo-dokumentas.md](projektavimo-dokumentas.md), 4 ir 5 skyriai.

| I etapo planas | Galutinis sprendimas | Priežastis ir pasekmė |
|---|---|---|
| React programa | Paprastas HTML + JS | Užtenka paprastos sąsajos, logika serveryje. Mažiau kodo, lengviau paaiškinti |
| JWT prisijungimas | HTTP Basic, be sesijos | Paprasčiau: nereikia išduoti ir tikrinti žetonų. Serveris vis tiek be būsenos. Realiai naudojant reikėtų HTTPS |
| PostgreSQL | PostgreSQL per Docker, H2 testams ir paleidimui be Docker | Testai greiti ir be Docker. Kadangi naudojamas JPA, keičiasi tik `DB_URL` |
| Sezoninis mažinimas „žieminės prekės pavasarį −20 %“ | Visos prekės kovo–gegužės mėn. −20 % | Prekės neturi sezono lauko. Kokybės atributas ir jo kriterijus nepasikeitė |
| Pardavimai, partijos pelnas, CSV | Nepadaryta | Neįeina į vertinamą pagrindinį modulį, liko laiko trūkumas |

Strategy šablonas pasiteisino: naujos taisyklės pridėtos nekeičiant senų (įrodyta `git diff`).

### AI panaudojimas

| Įrankis ir užduotis | Kas sugeneruota ir panaudota | Ką atmečiau ar perrašiau ir kodėl | Kaip patikrinau |
|---|---|---|---|
| Claude (Claude Code): prisijungimas, rolės, nustatymai, Docker, naujos taisyklės, testai, dokumentai | Kodo juodraščiai, testai, šio dokumento juodraštis | Vietoj JWT pasirinktas HTTP Basic, nes paprasčiau paaiškinti. Pašalinti komentarai, kad kodas būtų trumpesnis | Paleidau `./mvnw test` (30/30), naršyklėje prisijungiau kaip `petras` ir gavau 403 keičiant nustatymus, laukiamas kainas perskaičiavau ranka |

**AI kaip sistemos funkcija:** nenaudojamas. Kainos turi būti tikslios ir pasikartojančios.
