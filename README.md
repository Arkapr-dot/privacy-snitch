# Privacy Snitch

Privacy Snitch je aplikace pro Android, která ukazuje, jaká oprávnění mají aplikace v telefonu a co jejich vydavatelé veřejně uvádějí o práci s údaji. Sken probíhá lokálně.

Aktuální alfa je dostupná pod tagem [v0.1.0-alpha.2](https://github.com/Arkapr-dot/privacy-snitch/tree/v0.1.0-alpha.2).

## Co alfa umí

- Tlačítko **Skenovat** lokálně načte aplikace se spouštěcí aktivitou, které Android zpřístupní. Samotný Privacy Snitch se do skenu nezahrnuje.
- Ve **Výsledcích kontroly** zvýrazní aplikace s povoleným sledovaným citlivým přístupem nebo doloženým nálezem vydavatele. Přes **Všechny** lze hledat podle názvu.
- V detailu odděluje povolená, nepovolená a neznámá oprávnění. Po návratu ze systémového nastavení obnoví stav dané aplikace i ve výsledcích. Pokud existuje odpovídající podklad vydavatele, zobrazí vysvětlení, odkaz, pasáž a datum ověření.
- Ve čtyřech kategoriích zvlášť zobrazí doložené nálezy k personalizaci reklam, sdílení s reklamními partnery, historii prohlížení a aktivitě v aplikaci.

## Co se změnilo v alfa.2

- Seznam a detail používají stejná pravidla pro polohu, fotky a videa. Pokud Android hlásí přístup, ale jeho přesný rozsah nejde určit, aplikace to uvede.
- U Bluetooth se do výsledků započítávají povolené přístupy k vyhledávání, připojování nebo zviditelnění pro okolní zařízení od Androidu 12. Starší obecná oprávnění zůstávají v detailu.
- Podmínky a odkazy na zdroje jsou vidět už ve výsledcích. Nález u Chrome vychází z volitelné synchronizace historie po přihlášení a zapnutí volby **Historie a karty**.
- Při neúspěšném skenu zůstane dostupný poslední úspěšný výsledek s časem a upozorněním.

## Zdroje a pokrytí

Alfa používá malý lokální katalog podkladů pro **Chrome** a **Angry Birds 2**. Do přehledu se započítají, pokud jsou na telefonu dostupné k analýze. Chybějící podklad znamená, že stav dané kategorie zatím nebyl ověřen.

Oprávnění ukazuje, jaký přístup Android aplikaci povoluje. Podklady popisují, co vydavatel uvádí a za jakých podmínek. Výsledky skenu jsou v paměti aplikace a nezálohují se. Alfa automaticky nestahuje zásady soukromí ani EULA a neměří síťový provoz či skutečný přenos dat.

## Spuštění

Projekt používá Kotlin a Jetpack Compose. K sestavení je potřeba Android SDK 37. Aplikace běží od Androidu 8.0 (API 26).

1. Otevři klon repozitáře v Android Studiu a nech proběhnout synchronizaci Gradlu.
2. Vyber konfiguraci `app` a spusť ji na emulátoru nebo zařízení.

Sestavení, Android Lint a jednotkové testy lze spustit i z PowerShellu. Instrumentované testy vyžadují připojené zařízení nebo spuštěný emulátor.

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleRelease :app:lintDebug :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```
