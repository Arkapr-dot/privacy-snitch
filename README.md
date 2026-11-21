# Privacy Snitch

Privacy Snitch je aplikace pro Android, která ukazuje, jaká oprávnění mají aplikace v telefonu a co jejich vydavatelé veřejně uvádějí o práci s údaji. Sken probíhá lokálně.

První alfa je dostupná pod tagem [v0.1.0-alpha.1](https://github.com/Arkapr-dot/privacy-snitch/tree/v0.1.0-alpha.1).

## Co alfa umí

- Načte aplikace, které Android zpřístupní k analýze, a zobrazí jejich stav oprávnění.
- Ve **Výsledcích kontroly** zvýrazní aplikace s povoleným sledovaným citlivým přístupem nebo doloženým nálezem vydavatele. Přes **Všechny** lze hledat podle názvu.
- V detailu vysvětlí jednotlivá oprávnění. Pokud má k přístupu odpovídající podklad vydavatele, zobrazí jeho vysvětlení, odkaz, pasáž a datum ověření.
- Ve čtyřech kategoriích zvlášť zobrazí doložené nálezy k personalizaci reklam, sdílení s reklamními partnery, historii prohlížení a aktivitě v aplikaci.

## Zdroje a pokrytí

Alfa používá malý lokální katalog podkladů pro **Chrome** a **Angry Birds 2**. Do přehledu se započítají, pokud jsou na telefonu dostupné k analýze. Chybějící podklad znamená, že stav dané kategorie zatím nebyl ověřen.

Oprávnění ukazuje, jaký přístup Android aplikaci povoluje. Podklady popisují, co vydavatel uvádí a za jakých podmínek. Alfa automaticky nestahuje zásady soukromí ani EULA a neměří síťový provoz či skutečný přenos dat.

## Spuštění

Projekt používá Kotlin a Jetpack Compose. K sestavení je potřeba Android SDK 37. Aplikace běží od Androidu 8.0 (API 26).

1. Otevři klon repozitáře v Android Studiu a nech proběhnout synchronizaci Gradlu.
2. Vyber konfiguraci `app` a spusť ji na emulátoru nebo zařízení.

Debug sestavení a jednotkové testy lze spustit i z PowerShellu:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```
