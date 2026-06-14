# Traceability mátrix — ParcelAPI v0.2

A user story-tól a kódig és tesztig vezető nyomvonal. Minden sorban van
**story azonosító**, **acceptance criteria**, **teszt fájl(ok)**, **fő
implementációs fájl(ok)** és **CI lépés**, ami a változás minőségét ellenőrzi.

A storyk és AC-k a `docs/spec/user_stories.md`-ben részletezettek.

| Story | AC | Teszt(ek) | Kód (fő) | CI lépés |
|---|---|---|---|---|
| US-01 | AC-1.1 sikeres login | `src/test/.../AuthController` (manuális MockMvc) | `org.example.controller.AuthController` | `backend-ci / test` |
| US-01 | AC-1.2 hibás jelszó | manuális teszt + Postman collection | `AuthController.login` | `backend-ci / smoke` |
| US-01 | AC-1.3 üres mezők | `tests/acceptance/login_validation.feature` | `LoginDTO` validáció | `backend-ci / smoke` |
| US-02 | AC-2.1 üres állapot | `tests/acceptance/empty_state.feature` | `parcels-page.component.ts` (`<app-empty-state>`) | manuális (frontend nincs CI-ban) |
| US-03 | AC-3.1 sikeres létrehozás | `ParcelServiceTest.createParcel_success` | `ParcelService.createParcel` + `ParcelController` POST | `backend-ci / test` |
| US-03 | AC-3.2 hiányzó mezők | `ParcelControllerTest.createParcel_validationError` | `ParcelCreateDTO` Bean Validation | `backend-ci / test` |
| US-03 | AC-3.3 azonos sender/receiver | `ParcelServiceTest.createParcel_sameSenderAndReceiver_throws` | `ParcelService.validateSenderReceiver` | `backend-ci / test` |
| US-04 | AC-4.1 sikeres deliver | `ParcelServiceTest.deliverParcelToApm_success` | `ParcelService.deliverParcelToApm` | `backend-ci / test` |
| US-04 | AC-4.2 telített APM | `ParcelServiceTest.deliverParcelToApm_capacityFull_throws` | `ParcelService` capacity check | `backend-ci / test` |
| US-05 | AC-5.1 sikeres pickup | `ParcelServiceTest.pickupParcel_success` | `ParcelService.pickupParcel` | `backend-ci / test` |
| US-05 | AC-5.2 hibás kód | `ParcelServiceTest.pickupParcel_wrongCode_throws` + `tests/acceptance/parcel_pickup.feature` | `ParcelService` pickup code check | `backend-ci / test` |
| US-05 | AC-5.3 lejárt deadline | `ParcelServiceTest.pickupParcel_expired_setsExpiredAndThrows` | `ParcelService` deadline check | `backend-ci / test` |
| US-06 | AC-6.1 sikeres APM | `ApmServiceTest.createApm_success` | `ApmService.createApm` | `backend-ci / test` |
| US-06 | AC-6.2 duplikált kód | `ApmServiceTest.createApm_duplicateCode_throws` | `ApmService` egyediség check | `backend-ci / test` |
| US-07 | AC-7.1 auto-expire | `ParcelServiceTest.pickupParcel_expired_*` (közvetett) | `ParcelService.autoExpireOverdueParcels` | `backend-ci / test` |
| NFR-2 | smoke pass ≥ 95% | `scripts/smoke.sh` | `ParcelAPI` + `ParcelAPIGateway` | `backend-ci / smoke` |
| NFR-3 | line coverage ≥ 60% | `mvn verify` JaCoCo | minden service | `backend-ci / test` (fail < 50%) |
| NFR-4 | egységes hibaválasz | `GlobalExceptionHandlerTest.invalidParcelCreate_returnsFieldErrorList` | `GlobalExceptionHandler` + `ErrorResponseDTO` | `backend-ci / test` |

## Lefedettség statisztika

- **Teljes story-k**: 9 (US-01 – US-07 + 2 NFR)
- **Teljes AC-k**: 16
- **Automatizált AC**: 13 (81%)
- **Manuálisan tesztelt AC**: 3

A 81%-os automatizálás mértéke kielégíti a kurzus elvárását ("legalább 2 AC
automatizálva"), és túlteljesíti azt.

## Hivatkozások

- Story-k: [`docs/spec/user_stories.md`](spec/user_stories.md)
- Spec v0.2: [`docs/spec/product_spec_v0.2.md`](spec/product_spec_v0.2.md)
- Coverage: [`reports/coverage.xml`](../reports/coverage.xml)
- JUnit: [`reports/junit.xml`](../reports/junit.xml)
- Smoke: [`scripts/smoke.sh`](../scripts/smoke.sh) + [`scripts/smoke.yaml`](../scripts/smoke.yaml)
