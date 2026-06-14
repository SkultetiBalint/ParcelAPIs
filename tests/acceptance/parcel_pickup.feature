Feature: Csomag átvétele pickup kóddal
  A US-05 felhasználói történethez tartozó AC-5.1, AC-5.2, AC-5.3 automatizált tesztjei.

  Background:
    Given egy aktív APM "APM-BP01" létezik
    And egy READY_FOR_PICKUP csomag "PCL-DEMO01" pickup kóddal "DEMO1234"

  Scenario: Sikeres átvétel érvényes kóddal
    Given a csomag pickup_deadline-ja a jövőben van
    When PATCH /api/parcels/{id}/pickup hívás történik "DEMO1234" kóddal
    Then a válasz 200 OK
    And a csomag státusza "PICKED_UP"-ra vált
    And az APM currentLoad eggyel csökken

  Scenario: Hibás pickup kód
    Given a csomag pickup_deadline-ja a jövőben van
    When PATCH /api/parcels/{id}/pickup hívás történik "WRONG999" kóddal
    Then a válasz 400 Bad Request
    And az ownStatusCode 2004 (INVALID_PICKUP_CODE)
    And a csomag státusza változatlan (READY_FOR_PICKUP)

  Scenario: Lejárt pickup deadline
    Given a csomag pickup_deadline-ja a múltban van
    When PATCH /api/parcels/{id}/pickup hívás történik "DEMO1234" kóddal
    Then a válasz 400 Bad Request
    And a csomag státusza "EXPIRED"-re vált
    And az üzenet tartalmazza a "expired" szót
