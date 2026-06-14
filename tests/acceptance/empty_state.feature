Feature: Üres állapot megjelenítése a Csomagok oldalon
  A US-02 felhasználói történethez tartozó AC-2.1 automatizált tesztje.

  Scenario: Új rendszer, nincs csomag
    Given a "operator" szerepkörrel be vagyok jelentkezve
    And nincs aktív csomag a rendszerben
    When megnyitom a Csomagok oldalt
    Then látok egy "Nincs még csomag" üzenetet
    And látok egy "Új csomag" gombot

  Scenario: Címzett szerepkör — operátori funkciók nem láthatók
    Given a "client" szerepkörrel be vagyok jelentkezve
    And nincs aktív csomag a rendszerben
    When megnyitom a Csomagok oldalt
    Then látok egy "Nincs még csomag" üzenetet
    And NEM látom az "Új csomag" gombot
