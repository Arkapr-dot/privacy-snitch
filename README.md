# Privacy Snitch

Privacy Snitch je nástroj pro Android, který pomáhá porozumět soukromí v telefonu. Ukazuje, co o práci s údaji uvádějí vydavatelé aplikací a jaká oprávnění těmto aplikacím udělil Android. Sken probíhá lokálně.

Poslední označené vydání v Gitu je [v0.3.0 – Telefon a systém](https://github.com/Arkapr-dot/privacy-snitch/tree/v0.3.0). Historii změn najdeš v [CHANGELOG.md](CHANGELOG.md).

## Co umí v0.4.0

- **Telefon a systém** lokálně zobrazuje výrobce, model, verzi Androidu, úroveň API a dostupné datum bezpečnostní záplaty. Nabízí také seznam systémových aplikací viditelných pro Privacy Snitch, jejich typ, počet udělených oprávnění a detail. Android může seznam omezit.
- **Přehled soukromí** v Material 3 nabízí sken, čas poslední kontroly, stručný seznam aplikací a odkaz na všechny výsledky.
- **Kruhový graf** rozděluje analyzované aplikace do tří skupin podle sledovaných citlivých oprávnění. Každou aplikaci započítá jednou. Klepnutí na segment nebo legendu otevře odpovídající výsledky. Potvrzené udělení má přednost, u ostatních graf rozlišuje známý stav bez udělení a neúplné údaje.
- **Výsledky kontroly** umožňují filtrovat aplikace s nálezem nebo hledat podle názvu ve všech výsledcích. Detail dělí informace do čtyř vrstev důkazů, používá rozbalovací skupiny a rozlišuje uživatelská, technická a systémová oprávnění podle metadat Androidu. Stav udělení, popis a technický identifikátor jsou k dispozici v detailu oprávnění. Po návratu ze systémového nastavení obnoví stav dané aplikace i ve výsledcích.
- **Přenesená data** v detailu aplikace ukazují objem odeslaných a přijatých dat za 7 dní. Funkce je volitelná a vyžaduje přístup k údajům o používání. Před Androidem 10 zahrnuje jen Wi-Fi.
- **Kdo odesílá nejvíc dat** řadí podle odeslaného objemu aplikace i systém Android, předinstalované služby výrobce a sdílení připojení. Vyžaduje stejný přístup k údajům o používání. Služby, jejichž název Android nezpřístupní, uvádí jen pod číslem.
- **Podklady vydavatelů** pokrývají personalizaci reklam, sdílení s reklamními partnery, historii prohlížení a aktivitu v aplikaci. Detail uvádí dostupné podmínky, pasáž, odkaz a datum ověření.

## Jak číst výsledky

**Deklarováno, Povoleno, Pozorováno a Odesláno** jsou čtyři samostatné otázky. Každá vyžaduje vlastní podklad.

| Úroveň | Co znamená | Stav ve v0.4.0 |
| --- | --- | --- |
| Deklarováno | Co vydavatel veřejně uvádí o zpracování údajů a za jakých podmínek. | Lokální katalog. |
| Povoleno | Jaká oprávnění Android aplikaci aktuálně hlásí jako udělená. | Lokální sken. |
| Pozorováno | K jakým přístupům na zařízení skutečně došlo. | Odkaz na záznam Androidu. Ostatním aplikacím ho systém nezpřístupňuje. |
| Odesláno | Jaké údaje zařízení skutečně odeslalo a kam. | Jen objem dat. Obsah ani příjemce aplikace nezjišťuje. |

Sken zahrnuje aplikace se spouštěcí aktivitou, které Android zpřístupní, s výjimkou samotného Privacy Snitch. Výsledky skenu zůstávají v paměti aplikace a nezálohují se.

Katalog obsahuje podklady pro **Chrome**, **YouTube**, **Google**, **Mapy Google**, **Spotify**, **Netflix**, **Firefox**, **Telegram**, **WhatsApp** a **Angry Birds 2**, pokud jsou tyto aplikace dostupné k analýze. Chybějící podklad znamená neověřený stav. Zásady soukromí ani EULA se automaticky nestahují. Aplikace neměří skutečné přístupy, nečte obsah síťového provozu a nezjišťuje osobní souhlas uživatele.

## Plán vývoje

- **v0.5–v0.9** — prověřit další možnosti pozorování síťové komunikace v mezích Androidu.
- **v1.0** — stabilizovat dostupné funkce a zdokumentovat jejich pokrytí a omezení.

## Spuštění

Projekt používá Kotlin, Jetpack Compose a Material 3. K sestavení je potřeba Android SDK 37. Aplikace běží od Androidu 8.0 (API 26).

1. Otevři repozitář v Android Studiu a synchronizuj Gradle.
2. Spusť konfiguraci `Privacy_Snitch.app` pro modul `:app` na zařízení nebo emulátoru.

Příkazy z kořene projektu v PowerShellu. Instrumentované testy vyžadují zařízení nebo spuštěný emulátor.

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleRelease :app:lintDebug :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

Gradle používá `versionName = "0.4.0"` a `versionCode = 6`.
