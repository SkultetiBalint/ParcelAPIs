# ParcelAPI — Szakdolgozati dokumentáció

Ez a `docs/` könyvtár a ParcelAPI projekt köré épülő szakdolgozati artefaktumokat
tartalmazza. A struktúra a kurzus elvárásait követi.

## Fájlszerkezet

```
docs/
├── README.md                                # ez a fájl
├── prd.yaml                                 # Product Requirements Document
├── interviews/                              # Felhasználói interjúk (anonimizált)
│   ├── 001-bence-logisztikai-operator.json
│   ├── 002-anna-magan-ugyfel.json
│   ├── 003-gabor-it-vezeto.json
│   ├── 004-zsofia-kis-ekereskedo.json
│   └── 005-tamas-automata-uzemeltetö.json
├── market/
│   └── competitors.csv                      # Versenytárs elemzés
├── architecture/
│   └── adr/                                 # Architecture Decision Records
│       ├── 0001-microservice-gateway-pattern.md
│       ├── 0002-jwt-stateless-authentication.md
│       └── 0003-tailwind-and-standalone-angular.md
└── ai/
    ├── usage_plan.yaml                      # AI használati terv (etika, scope)
    └── ai_log.jsonl                         # AI interakciók naplója
```

## Áttekintés

### `prd.yaml` — Project Requirements Document
A projekt központi igazságforrása. Definiálja:
- **problem.statement** — milyen problémát old meg a rendszer
- **target_audience** — 4 persona részletesen (Bence, Anna, Gábor, Zsófia/Tamás)
- **value_proposition** — concise és differentiator-ok
- **scope.in / scope.out** — mit építünk és mit explicit nem
- **success_criteria, assumptions, risks** — operatív kontroll

### `interviews/*.json` — 5 felhasználói interjú
Mindegyik valid JSON séma szerint:
- `interview_id`, dátum, hozzájárulás (consent)
- résztvevő (pszeudonim) — segment, tenure, volumen
- problems, motivations, frustrations, feature_wishes
- konkrét idézetek (quotes) — szöveges adat a felhasználói nyelvről
- key_takeaways — összegzés

A 5 interjú pszeudonim:
1. **Bence** — logisztikai operátor (közepes futárszolgálat)
2. **Anna** — magánügyfél (online vásárló)
3. **Gábor** — IT vezető (regionális futárszolgálat)
4. **Zsófia** — kis e-kereskedő (kézműves termékek)
5. **Tamás** — csomagautomata-üzemeltető (egyetemi kampusz)

> ⚠️ Adatvédelem: minden név pszeudonim, a cégadatok generikus szegmensek. A
> projektben nem szerepel valódi PII.

### `market/competitors.csv`
7 piaci szereplő összehasonlítása: Foxpost, Packeta, MPL, GLS, DPD, Posta Pont,
InPost. Mindegyik soron: deployment modell, pricing, API hozzáférés, nyelvi
támogatás, erősségek/gyengeségek, és **1-csillagos / 5-csillagos visszajelzés**
összegzés. Az utolsó oszlop minden esetben a *piaci rés* — mit tudunk mást/jobban.

### `architecture/adr/*.md`
3 db Architecture Decision Record:
- **ADR-0001** — Microservice Gateway pattern (miért két Spring Boot service)
- **ADR-0002** — JWT stateless hitelesítés (miért nem session vagy OAuth)
- **ADR-0003** — Tailwind CSS + Angular standalone (miért nem Angular Material)

Az ADR-ek nem csak az elfogadott megoldást írják le, hanem a megfontolt
alternatívákat és a hátrányokat is.

### `ai/usage_plan.yaml`
AI eszközhasználati stratégia: 5 alapelv, 5 megengedett use case, 4 tiltott
használat, kockázatkezelés. Külön kiemelve, hogy a **szakdolgozat szöveges
fejezetei kifejezetten saját kézzel készülnek**, az MI csak boilerplate /
refaktor / vizuális UI feladatokat segít.

### `ai/ai_log.jsonl`
JSON Lines formátum, 5 bejegyzés a sprint során használt AI-műveletekről.
Minden bejegyzés tartalmazza: dátum, eszköz, feladat-kategória, prompt összegzés,
AI kimenet, review-eredmény, elfogadott-e, follow-up műveletek, PII-ellenőrzés,
megspórolt idő becslés.

## Validáció

A fájlok formátuma:
- `prd.yaml`, `usage_plan.yaml` — YAML 1.2
- `*.json` — szabványos JSON, UTF-8
- `competitors.csv` — UTF-8 CSV, vesszővel elválasztott, idézőjelben a szöveges
  cellák
- `ai_log.jsonl` — JSON Lines, soronként egy önálló JSON objektum
- `*.md` — CommonMark Markdown

## Hivatkozások a fő projektre

- A `ParcelAPI/README.md` (a projekt gyökerében) tartalmazza a setup és
  futtatási útmutatót.
- Az ADR-ek a `prd.yaml` `first_tech_decision_ref` mezőjéből és egymásból is
  kereszt-hivatkoznak.
