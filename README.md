# PartijaPro

Sistema drabužių perpardavėjams (Vinted ir pan.): nupirktos partijos kainą paskirsto kiekvienai prekei, pasiūlo pardavimo kainas ir pasako, kada prekę atpiginti.

PSP kursinis darbas.

- I etapas: [projektavimo dokumentas](docs/projektavimo-dokumentas.md)
- III etapas: [architektūros dokumentas](docs/architekturos-dokumentas.md)
- III etapas: [kokybės atributo bandymas](docs/kokybes-atributo-bandymas.md)
- [Testų rezultatai ir paaiškinimai](docs/testu-rezultatai.md)

## Paleidimas su Docker (viena komanda)

Reikia: **Docker Desktop** (Docker Compose v2).

Pirmą kartą:

```bash
cp .env.example .env
```

Paleisti:

```bash
docker compose up --build
```

Atidaryti http://localhost:8080

Paleidžiami 2 konteineriai: `db` (PostgreSQL 17) ir `app` (Spring Boot). Visa konfigūracija yra `.env` faile:

| Kintamasis | Kam |
|---|---|
| `APP_PORT` | kuriuo portu atidaryti programą |
| `DB_NAME`, `DB_USER`, `DB_PASSWORD` | PostgreSQL duomenų bazė |
| `DEMO_DATA` | `true` - paleidžiant sukuriami demo klientai |
| `DEMO_PASSWORD` | demo vartotojų slaptažodis |

`docker-compose.yml` šiuos kintamuosius perduoda konteineriui, o `src/main/resources/application.properties` juos skaito (`${DB_URL:...}`).

## Paleidimas be Docker

Reikia: **JDK 21** arba naujesnio. Maven diegti nereikia (`mvnw`). Naudojama H2 atmintyje.

```bash
./mvnw spring-boot:run
```

Windows: `mvnw.cmd spring-boot:run`

Jei Windows vartotojo aplanke yra lietuviškų raidžių ir serveris nepasileidžia (`Unable to establish loopback connection`):

```powershell
$env:JAVA_TOOL_OPTIONS="-Djdk.net.unixdomain.tmpdir=C:\Users\Public"; .\mvnw.cmd spring-boot:run
```

## Testai

```bash
./mvnw test
```

Turi būti `Tests run: 30, Failures: 0, Errors: 0` ir `BUILD SUCCESS`.

| Testas | Ką tikrina |
|---|---|
| `PricingEngineTest` | pagrindinis modulis, 5 scenarijai iš I etapo |
| `BatchApiTest` | visas scenarijus per API, klaidos |
| `TenantIsolationTest` | vienas klientas negali skaityti, matyti ar trinti kito partijų; be prisijungimo 401 |
| `RolesAndSettingsTest` | padėjėjas negali keisti nustatymų (403); lobio nustatymas keičia tik lobio kainas |
| `MarketPriceCostAllocationTest` | nauja taisyklė: savikaina pagal rinkos kainą |
| `SeasonalMarkdownPolicyTest` | nauja taisyklė: pavasarį −20 % |

## Demo vartotojai

Slaptažodis visiems: `demo123` (keičiamas `DEMO_PASSWORD`).

| Vartotojas | Organizacija | Rolė |
|---|---|---|
| `ona` | `lobis` (Vintažo lobis) | SAVININKAS |
| `petras` | `lobis` (Vintažo lobis) | PADEJEJAS |
| `jonas` | `spinta` (Antra spinta) | SAVININKAS |

| Organizacija | Nustatymai | Kategorijos | Partijos |
|---|---|---|---|
| `lobis` | antkainis 100 %, min 20 %, mokestis 0 % | striukė 3, džinsai 2, marškinėliai 1, suknelė 2 | Outlet dėžė #1, Urmo maišas |
| `spinta` | antkainis 80 %, min 15 %, mokestis 5 % | striukė 4, džinsai 2, marškinėliai 1, batai 3 | Siunta iš Vokietijos |

## Demo žingsniai

1. Prisijungti `ona`. Atidaryti „Outlet dėžė #1“: savikainos 50 / 20 / 10, kainos 100 / 40 / 20, min 60 / 24 / 12.
2. „Šiandien perkainoti“: 3 džinsai, nauja kaina 32.
3. „+ Nauja partija“ → „Klaidos pavyzdys“ → „Apskaičiuoti“: klaida, niekas neišsaugoma.
4. **Izoliacija:** atsijungti, prisijungti `jonas`. Matosi tik jo partija. „Atidaryti pagal ID“ → `1` → „Partija 1 nerasta“.
5. **Rolės:** prisijungti `petras` → „Nustatymai“ → „Išsaugoti“ → „Šiam veiksmui neturite teisių“.
6. **Kliento nustatymas:** prisijungti `ona` → „Nustatymai“ → antkainis 50 → „Išsaugoti“. Sukurti partiją „Pavyzdys“: džinsų kaina 30 vietoj 40. Prisijungus `jonas` jo kainos nepasikeitė.
7. **Nauja taisyklė:** `ona` → „Nustatymai“ → kainos mažinimas `SEZONINIS` → „Išsaugoti“. Atidaryti „Outlet dėžė #1“, „Šiandien perkainoti“ datą pakeisti į balandžio mėnesį: visos prekės −20 % (džinsai 40 → 32).
8. `./mvnw test`

Per curl:

```bash
curl -u ona:demo123 http://localhost:8080/api/batches/1
```

```bash
curl -u jonas:demo123 http://localhost:8080/api/batches/1
```

Pirmas grąžina partiją, antras `404 {"error":"Partija 1 nerasta"}`.

## API

Visur reikia prisijungimo (HTTP Basic). Organizacija nustatoma pagal prisijungusį vartotoją.

| Endpoint | Ką daro |
|---|---|
| `GET /api/me` | kas prisijungęs |
| `GET /api/settings` | organizacijos nustatymai |
| `PUT /api/settings` | pakeisti nustatymus (tik SAVININKAS) |
| `GET /api/strategies` | kokias taisykles galima pasirinkti |
| `GET /api/categories` | organizacijos kategorijos |
| `GET /api/conditions` | būklės |
| `GET /api/batches` | organizacijos partijos |
| `POST /api/batches` | sukuria ir suskaičiuoja partiją (klaida → 422) |
| `GET /api/batches/{id}` | partija su kainomis |
| `GET /api/batches/{id}/repricing?date=YYYY-MM-DD` | „šiandien perkainoti“ |
| `DELETE /api/batches/{id}` | ištrina partiją |

## Struktūra

```
src/main/java/lt/partijapro/
  pricing/   pagrindinis modulis, be Spring ir DB
    PricingEngine                - skaičiuoja partiją ir kainos mažinimą
    CostAllocationStrategy       - sąsaja: kaip dalinti savikainą
      WeightedCostAllocation     - pagal svorį (R1, R2)
      MarketPriceCostAllocation  - pagal rinkos kainą (III etapas)
    MarkdownPolicy               - sąsaja: kaip mažinti kainą
      FixedIntervalMarkdownPolicy- kas 14 d. −10 % (R4)
      SeasonalMarkdownPolicy     - pavasarį −20 % (III etapas)
    CostAllocationType, MarkdownType - iš ko klientas renkasi
    PriceCalculator              - kaina su antkainiu, rinkos kaina (R3, R5)
  batch/     BatchController (REST), BatchService, DB lentelės
  tenant/    organizacija, jos nustatymai ir kategorijos
  user/      vartotojai, rolės, SecurityConfig
  web/       klaidos → JSON
  demo/      demo duomenys
src/main/resources/static/   sąsaja (HTML + JS)
```
