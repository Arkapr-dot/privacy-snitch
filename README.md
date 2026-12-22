# Privacy Snitch

Privacy Snitch je nástroj pro Android, který pomáhá porozumět soukromí v telefonu. Ukazuje, co o práci s údaji uvádějí vydavatelé aplikací a jaká oprávnění těmto aplikacím udělil Android. Sken probíhá lokálně.

Poslední označené vydání v Gitu je [v0.3.0 – Telefon a systém](https://github.com/Arkapr-dot/privacy-snitch/tree/v0.3.0). Historii změn najdeš v [CHANGELOG.md](CHANGELOG.md).

## Co umí v0.5.0

- **Telefon a systém** lokálně zobrazuje výrobce, model, verzi Androidu a dostupné datum bezpečnostní záplaty. Nabízí také seznam systémových aplikací viditelných pro Privacy Snitch, počet udělených oprávnění a detail. Android může seznam omezit.
- **Úvod** při prvním spuštění ve třech krocích řekne, co aplikace ukáže, co ukázat nemůže a že vše zůstává v telefonu. Jde přeskočit a kontrola mezitím běží. Volitelná povolení se vysvětlují až na stránce, která je potřebuje.
- **Přehled soukromí** v Material 3 nabízí sken, čas poslední kontroly, aplikace s přístupem, který jejich typ sám nevysvětluje, a odkazy na ostatní přehledy.
- **Kruhový graf** rozděluje analyzované aplikace do tří skupin podle sledovaných citlivých oprávnění. Každou aplikaci započítá jednou. Zahrnuje i zapnutou službu usnadnění přístupu a čtení oznámení. Klepnutí na segment nebo legendu otevře odpovídající výsledky. Potvrzené udělení má přednost, u ostatních graf rozlišuje známý stav bez udělení a neúplné údaje.
- **Co se změnilo** porovnává každý sken s předchozím: nové aplikace, nově povolené a odebrané přístupy a aplikace, které zmizely. Volitelná denní kontrola na pozadí upozorní, jen když některá aplikace získá citlivý přístup. První sken a první sken po aktualizaci Androidu nebo Privacy Snitch slouží u přístupů jen jako výchozí stav.
- **Nepoužívané aplikace** ukazují stažené aplikace s citlivým přístupem, které nikdo neotevřel aspoň 30 dní. Vyžadují přístup k údajům o používání a mlčí, dokud Android nemá dost starých záznamů.
- **Souvislosti** v detailu aplikace porovnají povolené přístupy s typem aplikace podle Androidu, s účelem podle vydavatele a se zaznamenaným použitím. Například u hry je poloha možná a SMS nevysvětlené. Není to verdikt a u aplikací bez uvedeného typu se nic neodhaduje.
- **Aplikace** jdou filtrovat podle citlivého přístupu nebo hledat podle názvu. Detail dělí informace do čtyř vrstev důkazů, používá rozbalovací skupiny a rozlišuje uživatelská, technická a systémová oprávnění podle metadat Androidu. Stav udělení, popis a technický identifikátor jsou k dispozici v detailu oprávnění. Po návratu ze systémového nastavení obnoví stav dané aplikace i ve výsledcích.
- **Přenesená data** v detailu aplikace ukazují objem odeslaných a přijatých dat za 7 dní. Funkce je volitelná a vyžaduje přístup k údajům o používání. Před Androidem 10 zahrnuje jen Wi-Fi.
- **Kdo odesílá nejvíc dat** řadí podle odeslaného objemu aplikace i systém Android, předinstalované služby výrobce a sdílení připojení. Vyžaduje stejný přístup k údajům o používání. Služby, jejichž název Android nezpřístupní, uvádí jen pod číslem.
- **Časová osa** ukazuje použití kamery a mikrofonu za 7 dní a aplikaci, která byla přitom na obrazovce. Sledování je volitelné a běží na pozadí s trvalým oznámením. V sestavení `full` ukazuje také denní souhrn dotazů na servery. Použití, které typ aplikace nevysvětluje, například přední kamera ve hře, vyvolá nejvýš jedno upozornění denně pro stejnou aplikaci a senzor.
- **Dotazy na servery** ukazují, které servery si aplikace vyhledávají. Jsou jen v sestavení `full`. Sledování je volitelné, vyžaduje Android 10 a používá místní VPN, kterou prochází jen DNS dotazy. Současně s jinou VPN fungovat nemůže a po restartu telefonu zůstane vypnuté.
- **Reklamní a analytické knihovny** v detailu aplikace vycházejí z jejího instalačního souboru, který se čte v telefonu. Knihovna nedokazuje, že se používá ani že něco odeslala. Seznam zahrnuje jen známé knihovny a přejmenovanou nemusí poznat.
- **Sdílení mimo telefon**, například přes Meta Conversions API, neprochází telefonem a Privacy Snitch ho nevidí. Stránka ukazuje, kde ho ověřit nebo omezit, a připraví text žádosti či námitky pro vydavatele.
- **Co říkají vydavatelé** pokrývají personalizaci reklam, sdílení s reklamními partnery, historii prohlížení a aktivitu v aplikaci. Detail uvádí dostupné podmínky, pasáž, odkaz a datum ověření.

## Jak číst výsledky

**Co říká vydavatel, Co má povoleno, Co jsme zaznamenali a Kolik dat odeslala** jsou čtyři samostatné otázky. Každá vyžaduje vlastní podklad.

| Úroveň | Co znamená | Stav ve v0.5.0 |
| --- | --- | --- |
| Co říká vydavatel | Co vydavatel veřejně uvádí o zpracování údajů a za jakých podmínek. | Lokální katalog. |
| Co má povoleno | Jaká oprávnění Android aplikaci aktuálně hlásí jako udělená. | Lokální sken. |
| Co jsme zaznamenali | K jakým přístupům na zařízení skutečně došlo. | Volitelně použití kamery a mikrofonu s aplikací na obrazovce, což není důkaz, kdo je použil. Jinak odkaz na záznam Androidu. |
| Kolik dat odeslala | Jaké údaje zařízení skutečně odeslalo a kam. | Objem dat a volitelně názvy serverů, na které se aplikace ptá. Obsah nezjišťuje a dotaz nedokazuje odeslání údajů. |

Sken zahrnuje aplikace se spouštěcí aktivitou, které Android zpřístupní, s výjimkou samotného Privacy Snitch. Úplné výsledky skenu zůstávají v paměti aplikace. Pro porovnání se v databázi v telefonu drží seznam aplikací a citlivých přístupů z posledního skenu a změny za 30 dní. Nic z toho se nezálohuje. Záznamy sledování jsou v databázi v telefonu, také se nezálohují a po 7 dnech se mažou, při vypnutém sledování až při dalším otevření aplikace.

Sestavení pro Google Play nemá oprávnění k internetu. V sestavení `full` slouží jen k předání sledovaných DNS dotazů systému Android. Privacy Snitch nic neposílá na vlastní server.

Katalog obsahuje podklady pro 106 aplikací, včetně českých bank, operátorů, obchodů a médií. Kromě čtyř kategorií uvádí, jaké údaje a identifikátory vydavatel jmenuje, k jakému účelu a komu je podle zásad předává. Každý údaj má krátkou pasáž, odkaz a datum ověření; co pasáž neříká, označujeme jako neuvedené. Příjemce uvádíme jménem jen tehdy, když ho jmenuje vydavatel. Chybějící podklad znamená neověřený stav. Zásady soukromí ani EULA se automaticky nestahují. Aplikace nečte obsah síťového provozu a nezjišťuje osobní souhlas uživatele.

## Plán vývoje

- **Před v1.0** — ověřit sledování na skutečných telefonech, hlavně přiřazení DNS dotazů k aplikacím.
- **v1.0** — stabilizovat dostupné funkce a zdokumentovat jejich pokrytí a omezení.

## Spuštění

Projekt používá Kotlin, Jetpack Compose a Material 3. K sestavení je potřeba Android SDK 37. Aplikace běží od Androidu 8.0 (API 26).

1. Otevři repozitář v Android Studiu a synchronizuj Gradle.
2. Spusť konfiguraci `Privacy_Snitch.app` pro modul `:app` na zařízení nebo emulátoru.

Projekt má dvě sestavení se stejným ID. `play` je určené pro Google Play, `full` přidává sledování dotazů na servery přes místní VPN. V Android Studiu je přepneš v panelu Build Variants. Postup vydání popisuje [příprava pro Google Play](docs/play/priprava-vydani.md).

Příkazy z kořene projektu v PowerShellu. Instrumentované testy vyžadují zařízení nebo spuštěný emulátor.

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleRelease :app:lintPlayDebug :app:lintFullDebug :app:testPlayDebugUnitTest :app:testFullDebugUnitTest
.\gradlew.bat :app:connectedFullDebugAndroidTest
```

Část jednotkových testů běží v simulovaném Androidu 8, 11 a 16 (Robolectric). První spuštění stáhne jeho knihovny.

Gradle používá `versionName = "0.5.0"` a `versionCode = 7`.
