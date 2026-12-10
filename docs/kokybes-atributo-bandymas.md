# Kokybės atributo bandymas: keičiamumas

## Tikslas (iš I etapo)

Pridėti dvi naujas kainodaros taisykles:

- savikainos paskirstymą **pagal rinkos kainą**;
- **sezoninį** kainos mažinimą (pavasarį −20 %).

Sėkmė, jei:

1. Naujos taisyklės yra naujos klasės.
2. Esamose taisyklių klasėse (`WeightedCostAllocation`, `FixedIntervalMarkdownPolicy`, `PriceCalculator`) ir `PricingEngine` pakeista **0 eilučių**.
3. Visi ankstesni testai praeina nepakeisti.
4. Kiekvienai naujai taisyklei yra bent 3 testai.

## Kaip pakartoti

Pakeitimas padarytas atskirame commit'e `f12aa98`. Prieš jį buvo `888de65`.

```bash
git diff --stat 888de65 f12aa98
```

```bash
git checkout 888de65
./mvnw test
git checkout main
./mvnw test
```

## Rezultatas

`git diff --stat 888de65 f12aa98`:

```
 .../lt/partijapro/pricing/CostAllocationType.java  |  3 +-
 .../java/lt/partijapro/pricing/MarkdownType.java   |  3 +-
 .../pricing/MarketPriceCostAllocation.java         | 21 ++++++++
 .../partijapro/pricing/SeasonalMarkdownPolicy.java | 34 ++++++++++++
 .../pricing/MarketPriceCostAllocationTest.java     | 62 ++++++++++++++++++++++
 .../pricing/SeasonalMarkdownPolicyTest.java        | 38 +++++++++++++
 6 files changed, 159 insertions(+), 2 deletions(-)
```

- `CostAllocationType` ir `MarkdownType` yra sąrašai (enum), iš kurių klientas pasirenka taisyklę. Juose pridėta po vieną eilutę: `PAGAL_RINKOS_KAINA` ir `SEZONINIS`.
- `PricingEngine`, `WeightedCostAllocation`, `FixedIntervalMarkdownPolicy`, `PriceCalculator` - **nepakeisti** (jų nėra sąraše).
- Seni testų failai **nepakeisti**.

Testai:

| | Prieš (`888de65`) | Po (`f12aa98`) |
|---|---|---|
| Testų | 23 | 30 |
| Nepavyko | 0 | 0 |
| Naujų taisyklių testai | - | `MarketPriceCostAllocationTest` 4, `SeasonalMarkdownPolicyTest` 3 |

## Išvada

| Kriterijus | Rezultatas | Pasiekta? |
|---|---|---|
| Naujos taisyklės = naujos klasės | `MarketPriceCostAllocation`, `SeasonalMarkdownPolicy` | Taip |
| 0 eilučių pakeista esamose taisyklėse ir `PricingEngine` | 0 | Taip |
| Seni testai praeina nepakeisti | 23 iš 23 | Taip |
| Bent 3 testai naujai taisyklei | 4 ir 3 | Taip |

Tikslas pasiektas. Padėjo Strategy šablonas: `PricingEngine` žino tik sąsajas `CostAllocationStrategy` ir `MarkdownPolicy`, todėl nauja taisyklė yra tiesiog nauja klasė, kuri tas sąsajas įgyvendina.
