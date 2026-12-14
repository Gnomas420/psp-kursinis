# Automatinių testų rezultatai

**Paleista:** 2026-12-14, komanda `./mvnw test`, Java 27 (projektas kompiliuojamas Java 21).

```
Tests run: 30, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

**Visi 30 testų praėjo.**

| Testų klasė | Testų | Praėjo | Ką tikrina |
|---|---|---|---|
| `PricingEngineTest` | 11 | 11 | pagrindinis modulis: taisyklės R1–R5 |
| `BatchApiTest` | 4 | 4 | visas scenarijus per API |
| `TenantIsolationTest` | 5 | 5 | saugumas: klientų izoliacija ir prisijungimas |
| `RolesAndSettingsTest` | 3 | 3 | saugumas: rolės; kliento nustatymai |
| `MarketPriceCostAllocationTest` | 4 | 4 | nauja taisyklė: savikaina pagal rinkos kainą |
| `SeasonalMarkdownPolicyTest` | 3 | 3 | nauja taisyklė: sezoninis mažinimas |
| **Iš viso** | **30** | **30** | |

## Kaip pakartoti

```bash
./mvnw test
```

Arba IntelliJ: dešiniu pelės klavišu ant `src/test/java` → **Run 'All Tests'**. Maven ataskaitos sukuriamos aplanke `target/surefire-reports/`.

## Reikalavimų atitikimas

| Reikalavimas | Testas |
|---|---|
| II: įprastas atvejis | `PricingEngineTest.typicalBatch` |
| II: ribinis atvejis | `PricingEngineTest.roundingKeepsEveryCent`, `markdownStopsAtMinimumPrice` |
| II: konfliktas | `PricingEngineTest.marketPriceBelowMinimum` |
| II: klaida | `PricingEngineTest.manualCostsExceedingBatchCostAreRejected` |
| II: klientų izoliacija | `TenantIsolationTest` (5 testai) |
| III: rolė leidžia / draudžia | `RolesAndSettingsTest.assistantCanReadButCannotChangeSettings` |
| III: kliento nustatymas keičia tik jo rezultatus | `RolesAndSettingsTest.changingLobisSettingChangesOnlyLobisPrices` |
| III: kokybės atributas (keičiamumas) | `MarketPriceCostAllocationTest`, `SeasonalMarkdownPolicyTest`; seni testai nepakeisti ir praeina |

---

## Kiekvieno testo paaiškinimas

### `PricingEngineTest`: pagrindinis modulis (11/11)

Testuojamas `PricingEngine` be serverio ir duomenų bazės. Nustatymai: antkainis 100 %, minimalus 20 %, mokestis 0 %.

| Testas | Rezultatas | Įvestis | Ką tikrina |
|---|---|---|---|
| `typicalBatch` | ✅ | 180 € + 20 € pristatymas; striukė ranka 50 €, 3 džinsai (svoris 2), 9 marškinėliai (svoris 1) | **Įprastas atvejis (R1, R3).** Savikainos 50 / 20 / 10 €, kainos 100 / 40 / 20 €, minimalios 60 / 24 / 12 €, suma lygiai 200 € |
| `roundingKeepsEveryCent` | ✅ | 100 €, 3 vienodos prekės | **Ribinis: apvalinimas (R2).** 33,34 + 33,33 + 33,33, suma lygiai 100,00 €, centas neprarandamas |
| `markdownStopsAtMinimumPrice` | ✅ | kaina 40 €, minimali 24 €, praėjo 70 d. | **Ribinis: atpiginimas (R4).** 36 → 32 → 28 → 25 → 24 (ne 22), žyma „reikia peržiūrėti“ |
| `markdownAfterTwentyEightDays` | ✅ | kaina 40 €, praėjo 28 d. | Du kartus po −10 %: kaina 32 €, peržiūrėti dar nereikia |
| `noMarkdownBeforeFirstInterval` | ✅ | kaina 40 €, praėjo 13 d. | Iki 14 dienos kaina nemažinama |
| `marketPriceBelowMinimum` | ✅ | savikaina 10 €, rinkos kaina 9 € | **Konfliktas (R5).** Kaina 12 € (minimali), žyma „nuostolinga rizika“ |
| `marketPriceBetweenMinimumAndRecommended` | ✅ | savikaina 10 €, rinkos kaina 15 € | Kaina nuleidžiama iki rinkos kainos, 15 €, be žymos |
| `channelFeeIsIncludedInPrice` | ✅ | savikaina 20 €, antkainis 80 %, mokestis 5 % | Mokestis įtraukiamas: 20 · 1,8 / 0,95 = 37,89 → 38 € |
| `manualCostsExceedingBatchCostAreRejected` | ✅ | partija 200 €, ranka 120 € + 90 € | **Klaida.** „Rankinės savikainos (210,00 €) viršija partijos savikainą (200,00 €)“ |
| `allManualCostsMustCoverBatchCost` | ✅ | partija 200 €, vienintelė prekė ranka 150 € | Klaida: likę 50 € neturi kam atitekti |
| `emptyBatchIsRejected` | ✅ | partija be prekių | Klaida „Partijoje turi būti bent viena prekė“ |

### `BatchApiTest`: visas scenarijus per API (4/4)

Paleidžiamas tikras Spring serveris su H2 duomenų baze. Užklausos siunčiamos prisijungus kaip „Vintažo lobio“ vartotojas.

| Testas | Rezultatas | Ką tikrina |
|---|---|---|
| `createsAndCalculatesBatch` | ✅ | `POST /api/batches` → **201**. Grąžinta 13 prekių, savikaina 200 €, džinsai 20 € / 40 € / 24 € |
| `rejectsManualCostsAboveTotalAndSavesNothing` | ✅ | Rankinės savikainos per didelės → **422** su klaidos tekstu. Partijų skaičius DB nepasikeitė, **niekas neišsaugota** |
| `rejectsUnknownCategory` | ✅ | Kategorija „batai“ (lobis jos neturi) → **422** „Nežinoma kategorija: batai“ |
| `repricingListShowsJeansAfterTwentyEightDays` | ✅ | „Šiandien perkainoti“: po 28 d. trims džinsams kaina 32 €, po dar 42 d. 24 € ir „reikia peržiūrėti“ |

### `TenantIsolationTest`: saugumas, klientų izoliacija (5/5)

Du klientai: „Vintažo lobis“ ir „Antra spinta“. Tikrinama, kad vienas negali pasiekti kito duomenų, net nurodęs svetimą ID.

| Testas | Rezultatas | Ką tikrina |
|---|---|---|
| `apiDoesNotReturnOtherTenantsBatch` | ✅ | Lobis savo partiją gauna (**200**). Spinta tą pačią partiją pagal ID gauna **404** „Partija … nerasta“, taip pat ir jos perkainojimą |
| `listContainsOnlyOwnBatches` | ✅ | Spintos sąraše yra tik „Siunta iš Vokietijos“, lobio „Outlet dėžė #1“ nėra |
| `otherTenantCannotDeleteBatch` | ✅ | Spinta bando ištrinti lobio partiją → **404**, partija DB lieka |
| `serviceDoesNotReturnOtherTenantsBatch` | ✅ | Izoliacija veikia ir `BatchService` lygmenyje, ne tik API: su spintos `tenantId` metama `NotFoundException` |
| `notLoggedInOrWrongPasswordIsRejected` | ✅ | Be prisijungimo ir su blogu slaptažodžiu → **401** |

### `RolesAndSettingsTest`: saugumas, rolės ir kliento nustatymai (3/3)

| Testas | Rezultatas | Ką tikrina |
|---|---|---|
| `assistantCanReadButCannotChangeSettings` | ✅ | Padėjėjas nustatymus perskaityti gali (**200**), bet pakeisti negali: **403** „Šiam veiksmui neturite teisių“ |
| `assistantCanCreateBatch` | ✅ | Padėjėjas partijas kurti gali (**201**) |
| `changingLobisSettingChangesOnlyLobisPrices` | ✅ | Prieš: lobio džinsai 40 €, spintos 38 €. Lobis antkainį pakeičia į 50 %. Po: lobio 30 €, **spintos lieka 38 €** |

### `MarketPriceCostAllocationTest`: nauja taisyklė (4/4)

Savikaina paskirstoma ne pagal svorį, o pagal rinkos kainą. Pridėta III etape kaip nauja klasė, senų nekeičiant.

| Testas | Rezultatas | Ką tikrina |
|---|---|---|
| `splitsCostByMarketPrice` | ✅ | 100 €, rinkos kainos 30 / 10 / 10 € → savikainos 60 / 20 / 20 € |
| `manualCostStaysAndRestIsSplitByMarketPrice` | ✅ | Ranka 40 € lieka, likę 60 € dalinami pagal rinkos kainas 20 / 10 € → 40 / 20 € |
| `roundingKeepsEveryCent` | ✅ | 100 € ir 3 vienodos rinkos kainos → 33,34 + 33,33 + 33,33 |
| `itemWithoutMarketPriceIsRejected` | ✅ | Prekė be rinkos kainos → klaida |

### `SeasonalMarkdownPolicyTest`: nauja taisyklė (3/3)

Kovo–gegužės mėnesiais kaina mažinama 20 %. Pridėta III etape kaip nauja klasė.

| Testas | Rezultatas | Ką tikrina |
|---|---|---|
| `priceDropsTwentyPercentInSpring` | ✅ | Balandžio 15 d.: 40 € → 32 € |
| `priceStaysTheSameOutsideSaleSeason` | ✅ | Liepos 1 d.: kaina lieka 40 € |
| `priceDoesNotGoBelowMinimum` | ✅ | 25 € −20 % = 20 €, bet minimali 24 € → 24 € ir „reikia peržiūrėti“ |
