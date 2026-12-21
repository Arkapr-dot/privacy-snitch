# Příprava vydání na Google Play

Pravidla ověřena 21. 12. 2026. Rozhodnutí o zveřejnění zatím nepadlo. Nic nebylo odesláno a žádný účet nebyl založen.

Aplikace od verze 0.5.0 obsahuje volitelné sledování dotazů na servery přes místní VPN. **Text do obchodu a odpovědi níže platí pro doporučenou verzi bez této funkce. Taková verze zatím neexistuje**, viz [VPN](#vpn). Zásady soukromí popisují současnou aplikaci včetně VPN.

## Co brání zveřejnění

| Co | Stav |
| --- | --- |
| Vývojářský účet | Chybí. Registrace je placená a vyžaduje ověření totožnosti. Obchod veřejně ukazuje právní jméno, zemi a vývojářský e-mail. U aplikací s příjmy i celou adresu. [Zdroj](https://support.google.com/googleplay/android-developer/answer/13628312?hl=en) |
| Uzavřený test | Nový osobní účet potřebuje aspoň 12 testerů přihlášených 14 dní v kuse, teprve pak lze žádat o ostré vydání. [Zdroj](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en) |
| Klíč pro nahrávání | Vytvoří si ho vydavatel, viz [Podepisování](#podepisování). |
| Snímky obrazovky | Aspoň 2 z telefonu. Zatím chybí. Skutečný telefon na nich ukáže nainstalované aplikace. |
| Videa ke kontrole | Jedno k trvalé službě (sledování kamery a mikrofonu). |
| Verze bez VPN | Zatím neexistuje. Bez ní neplatí odpovědi v Data safety ani text do obchodu. |
| Vyzkoušení na telefonu | Objem dat ani sledování zatím na skutečném telefonu nikdo neověřil. |

## Pravidla, která se aplikace týkají

- **Seznam aplikací.** Google ho považuje za osobní a citlivý údaj. Aplikace používá jen cílené dotazy `<queries>`, nikoli `QUERY_ALL_PACKAGES`. To je potřeba zachovat, protože široké oprávnění vyžaduje zvláštní schválení a je zakázané, pokud stačí užší způsob. [Zdroj](https://support.google.com/googleplay/android-developer/answer/10158779?hl=en)
- **Vyjmenované systémové služby.** `<queries>` obsahuje i několik konkrétních balíčků, aby přehled dat znal jejich názvy. Pořád jde o cílený dotaz. Seznam nerozšiřuj víc, než přehled potřebuje.
- **Čtení souborů jiných aplikací.** Kvůli hledání knihoven aplikace čte v telefonu instalační soubor vybrané aplikace. Zákaz jsme v prošlých pravidlech nenašli. Výsledek patří k údajům o nainstalovaných aplikacích, a proto nesmí opustit telefon.
- **Přístup k údajům o používání.** Samostatný formulář jsme v pravidlech nenašli. Platí obecná zásada: jen pro hlavní funkci, s vysvětlením a nejmenším rozsahem. [Zdroj](https://support.google.com/googleplay/android-developer/answer/16558241?hl=en)
- **Služba na pozadí.** Musí být užitečná, spuštěná uživatelem nebo viditelná a musí jít vypnout. Typ `specialUse` Google posuzuje. [Kritéria](https://support.google.com/googleplay/android-developer/answer/16559646), [formulář](https://support.google.com/googleplay/android-developer/answer/13392821)
- **Sledovací aplikace.** Pravidla míří na sledování jiné osoby. Text v obchodě proto uvádí, že je funkce jen pro vlastní telefon. Příznak `isMonitoringTool` podle našeho výkladu není potřeba, stránka ale tento případ výslovně neřeší. [Zdroj](https://support.google.com/googleplay/android-developer/answer/12955211?hl=en)
- **Cílová verze.** Nové aplikace musí cílit aspoň na API 36. Aplikace cílí na 37. [Zdroj](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en)
- **Zásady soukromí.** Povinné v Play Console i v aplikaci, na veřejné adrese a ne jako PDF. [Zdroj](https://support.google.com/googleplay/android-developer/answer/10144311)

## Zásady ochrany soukromí

Jediný zdroj je [`privacy_policy.md`](../../app/src/main/res/raw/privacy_policy.md). Aplikace zobrazuje přímo tento soubor. Po sloučení do `main` může do Play Console přijít adresa:

`https://github.com/Arkapr-dot/privacy-snitch/blob/main/app/src/main/res/raw/privacy_policy.md`

Vydavatel uvedený v textu musí odpovídat jménu v obchodě. Před zveřejněním ho podle účtu uprav. Kontaktem jsou GitHub Issues, takže text neobsahuje osobní e-mail. S každou změnou práce s údaji uprav i datum.

## Data safety

Google za sběr považuje odeslání údajů z telefonu. Zpracování jen v telefonu se neuvádí. [Zdroj](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en)

| Otázka | Odpověď |
| --- | --- |
| Sbírá nebo sdílí aplikace některý z uvedených typů údajů? | Ne |
| Šifrování při přenosu, žádost o smazání | Při odpovědi Ne se neuplatní. |

Odpověď platí jen pro verzi bez VPN, která nemá oprávnění `INTERNET`. Knihovny pro reklamu a analytiku aplikace neobsahuje. Před vydáním ověř ve výsledném manifestu, že tam `INTERNET` ani `BIND_VPN_SERVICE` není:

```powershell
.\gradlew.bat :app:processReleaseMainManifest
Select-String -Path app\build\intermediates\merged_manifests\release\*\AndroidManifest.xml -Pattern "uses-permission|BIND_VPN_SERVICE"
```

## Další formuláře v Play Console

| Formulář | Odpověď |
| --- | --- |
| Reklamy | Ne |
| Přístup k aplikaci | Vše je dostupné bez přihlášení. |
| Kategorie | Nástroje |
| Cílová skupina | 18 a více. Aplikace není určená dětem. |
| Zdravotní, finanční, zpravodajské a vládní funkce | Ne |
| Status obchodníka | Rozhodne vydavatel podle své situace. |
| Dotazník k hodnocení obsahu | Bez násilí, sexu, hazardu, komunikace mezi uživateli a nákupů. |

**Trvalá služba, typ `specialUse`**

- Popis: *User-enabled monitoring that notes on the device when a camera or the microphone is in use, so the user can review it. It never opens the camera or records audio.*
- Dopad přerušení: *Camera and microphone use during the interruption is missed and cannot be recovered later, so the user's timeline would be incomplete.*
- Video: otevřít Časovou osu, zapnout sledování, potvrdit vysvětlení, ukázat trvalé oznámení, použít fotoaparát, ukázat záznam a sledování vypnout z oznámení.

## Text a grafika

Vše je ve [`fastlane/metadata/android/cs-CZ`](../../fastlane/metadata/android/cs-CZ): název, krátký a dlouhý popis, ikona 512 × 512 a hlavní grafika 1024 × 500. Obojí vychází ze stávajícího loga. Aplikace je jen česky, proto chybí anglický text.

Doporučené snímky: přehled soukromí, detail aplikace se čtyřmi vrstvami, podklady vydavatele, kdo odesílá nejvíc dat a časová osa. Povoleno je 2 až 8 snímků, delší strana nejvýš 2,3násobek kratší. [Zdroj](https://support.google.com/googleplay/android-developer/answer/9866151?hl=en)

## Podepisování

Google podepisuje aplikaci pro uživatele svým klíčem. Vydavatel má jen klíč pro nahrávání a při ztrátě může požádat o nový. [Zdroj](https://developer.android.com/studio/publish/app-signing)

1. Vytvoř klíč mimo složku projektu. Příkaz se zeptá na heslo, nepiš ho do příkazu:

   ```powershell
   mkdir "$HOME\privacy-snitch-klic"
   keytool -genkeypair -keystore "$HOME\privacy-snitch-klic\upload.p12" -storetype PKCS12 -alias upload -keyalg RSA -keysize 4096 -validity 10000
   ```

   Když systém `keytool` nenajde, je ve složce `jbr\bin` Android Studia.

2. Do souboru `%USERPROFILE%\.gradle\gradle.properties` přidej řádky níže. Soubor je mimo repozitář. V cestě používej `/`.

   ```properties
   privacySnitchStoreFile=C:/Users/JMENO/privacy-snitch-klic/upload.p12
   privacySnitchStorePassword=HESLO
   privacySnitchKeyAlias=upload
   ```

3. Zálohuj klíč i heslo na bezpečné místo mimo počítač.

4. Sestav balíček. Bude v `app\build\outputs\bundle\release\app-release.aab`:

   ```powershell
   .\gradlew.bat :app:testDebugUnitTest :app:lintRelease :app:bundleRelease
   ```

Bez těchto hodnot vznikne nepodepsaný balíček. Když některá chybí, sestavení skončí chybou s jejím názvem. Klíče a hesla nikdy nepatří do Gitu. `.gitignore` běžné přípony klíčů vynechává, je to ale jen pojistka.

Každé nahrání potřebuje vyšší `versionCode`.

## VPN

Sledování dotazů na servery přes `VpnService` je pro Google Play nejrizikovější část aplikace:

- Rozhraní je určené pro aplikace, jejichž hlavní funkcí je VPN. Výjimky, například sledování používání aplikací nebo síťové nástroje, pravidla spojují s potřebou vzdáleného serveru. Ten tu není. [Zdroj](https://support.google.com/googleplay/android-developer/answer/12564964?hl=en)
- Přenos ke koncovému bodu VPN musí být šifrovaný. Jak by Google posoudil VPN, která končí přímo v telefonu, není jisté.
- Je potřeba samostatný formulář, videa a zmínka v popisu. Vlastní souhlas s možností odmítnout už aplikace má.
- Dotazy po předání systému opouštějí telefon. Není jisté, zda to Google považuje za sběr. Opatrná odpověď v Data safety je uvést historii prohlížení jako volitelnou, pro funkci aplikace. Šifrování při přenosu nejde slíbit, protože závisí na nastavení soukromého DNS.

**Doporučení:** první vydání na Google Play připravit bez VPN a tuto funkci nechat ve verzi instalované mimo obchod.

Pokud by se VPN přesto odesílala, musí v popisu být například tento odstavec:

> Volitelné sledování dotazů na servery používá rozhraní Androidu VpnService. Místní VPN v telefonu prochází jen dotazy na názvy serverů, aby bylo vidět, které servery si aplikace vyhledávají. Ostatní provoz jí neprochází a tvoji polohu ani připojení neskrývá. Funkce je na začátku vypnutá a zapne se až po tvém souhlasu.

Verze pro obchod by vynechala `DomainMonitorService` a `INTERNET` z manifestu, obrazovku Dotazy na servery s tlačítkem na úvodní obrazovce, `ACCESS_NETWORK_STATE` a část o serverech v detailu aplikace. Měla by i vlastní znění zásad soukromí bez této části.
