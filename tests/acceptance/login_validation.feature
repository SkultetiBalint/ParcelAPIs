Feature: Bejelentkezés mezőszintű validációja
  A US-01 felhasználói történethez tartozó AC-1.3 automatizált tesztje.

  Scenario: Üres felhasználónév és jelszó
    Given a bejelentkező űrlapon vagyok
    When elküldöm a kérést üres "username" és "password" mezőkkel
    Then 400 Bad Request hibát kapok
    And a válasz tartalmazza a "fieldErrors" tömböt
    And a "fieldErrors" tartalmazza a "username" és "password" mezők hibaüzenetét

  Scenario: Túl rövid jelszó
    Given a bejelentkező űrlapon vagyok
    When elküldöm a kérést "apiuser" és "ab" értékekkel
    Then 400 Bad Request hibát kapok
    And a "fieldErrors" tartalmaz egy "password" mezőre vonatkozó hibát
