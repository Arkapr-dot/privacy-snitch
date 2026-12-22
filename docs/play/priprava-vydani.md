# Příprava vydání na Google Play

Pravidla ověřena 22. 12. 2026. Cílem je vydat aplikaci na Google Play pro všechny. Nic zatím nebylo odesláno a žádný účet nebyl založen.

Projekt má dvě sestavení se stejným kódem i ID aplikace:

| Sestavení | Pro koho | Rozdíl |
| --- | --- | --- |
| `play` | Google Play | Bez místní VPN a bez oprávnění k internetu. |
| `full` | Instalace mimo obchod | Navíc volitelné sledování dotazů na servery přes místní VPN. |

Oprávnění a přístupné součásti sestavení `play` hlídá test `PlayManifestTest`. Když selže, zkontroluj nejdřív zásady soukromí, text do obchodu a Data safety.

Text do obchodu a všechny odpovědi níže platí pro `play`. Vynechání VPN je [naše doporučení](#vpn).

## Kroky vydavatele

Seřazené podle toho, co trvá nejdéle. Účet, podmínky, platbu a odeslání vyřizuje vydavatel sám.

1. **Testeři.** Nový osobní účet potřebuje uzavřený test s aspoň 12 lidmi přihlášenými 14 dní v kuse. Pak lze požádat o ostré vydání a posouzení obvykle trvá do 7 dnů. Každý potřebuje telefon s Androidem 8 nebo novějším a účet Google. [Zdroj](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
2. **Vývojářský účet.** Jednorázově 25 USD kartou, která není předplacená, věk aspoň 18 let. Jméno na dokladu musí přesně odpovídat platebnímu profilu. Obchod veřejně ukazuje právní jméno, zemi a vývojářský e-mail, u aplikací s příjmy i celou adresu. [Registrace](https://support.google.com/googleplay/android-developer/answer/6112435?hl=en), [ověření totožnosti](https://support.google.com/googleplay/android-developer/answer/10841920?hl=en), [veřejné údaje](https://support.google.com/googleplay/android-developer/answer/13628312?hl=en)
3. **Ověření zařízení.** Nový osobní účet musí v mobilní aplikaci Play Console potvrdit přístup ke skutečnému telefonu s Androidem 10 nebo novějším, který není rootnutý. iPhone ani emulátor nestačí. Vydavatel se v aplikaci přihlásí jako vlastník účtu. O půjčeném telefonu pravidla výslovně nemluví. Jedno zařízení ale může ověřit více účtů, proto by podle nás půjčený měl stačit. [Zdroj](https://support.google.com/googleplay/android-developer/answer/14316361?hl=en)
4. **Klíč pro nahrávání.** Viz [Podepisování](#podepisování).
5. **Zásady soukromí.** Sloučit změny do `main`, aby fungovala veřejná adresa, a sladit jméno vydavatele s účtem.
6. **Formuláře a nahrání.** Odpovědi jsou níže.

Snímky obrazovky a video ke kontrole jsou hotové. Vznikly v emulátoru Androidu 15 ze sestavení `play`. Snímky musí ukazovat skutečné prostředí aplikace. Zákaz emulátoru jsme v pravidlech pro snímky nenašli. Objem dat ani sledování zatím nikdo neověřil na skutečném telefonu, první příležitostí bude uzavřený test.

## Pravidla, která se aplikace týkají

- **Seznam aplikací.** Google ho považuje za osobní a citlivý údaj. Aplikace používá jen cílené dotazy `<queries>`, nikoli `QUERY_ALL_PACKAGES`. To je potřeba zachovat, protože široké oprávnění vyžaduje zvláštní schválení a je zakázané, pokud stačí užší způsob. [Zdroj](https://support.google.com/googleplay/android-developer/answer/10158779?hl=en)
- **Zbývající riziko u seznamu aplikací.** Dotaz na aplikace s ikonou ve spouštěči vrátí skoro všechny stažené aplikace. Pravidla ho výslovně nepovolují ani nezakazují, takže posouzení je na Googlu. Seznam navíc aplikace po první kontrole ukládá, a proto ji spustí až po vysvětlení a souhlasu v úvodu. To musí zůstat. [Zásady pro údaje uživatelů](https://support.google.com/googleplay/android-developer/answer/10144311)
- **Vyjmenované systémové služby.** `<queries>` obsahuje i několik konkrétních balíčků, aby přehled dat znal jejich názvy. Pořád jde o cílený dotaz. Seznam nerozšiřuj víc, než přehled potřebuje.
- **Čtení souborů jiných aplikací.** Kvůli hledání knihoven aplikace čte v telefonu instalační soubor vybrané aplikace. Zákaz jsme v prošlých pravidlech nenašli. Výsledek patří k údajům o nainstalovaných aplikacích, a proto nesmí opustit telefon.
- **Spuštění po restartu.** `RECEIVE_BOOT_COMPLETED` jen obnoví sledování a denní kontrolu, které uživatel sám zapnul. Samostatný formulář jsme nenašli.
- **Přístup k údajům o používání.** Samostatný formulář jsme v pravidlech nenašli. Platí obecná zásada: jen pro hlavní funkci, s vysvětlením a nejmenším rozsahem. Přístup slouží třem funkcím, proto je společné vysvětlení `UsageAccessRequest` vyjmenuje všude, kde o něj aplikace žádá. S novým použitím ho doplň. [Zdroj](https://support.google.com/googleplay/android-developer/answer/16558241?hl=en)
- **Služba na pozadí.** Musí být užitečná, spuštěná uživatelem nebo viditelná a musí jít vypnout. Typ `specialUse` Google posuzuje a může ho odmítnout. Kdyby se to stalo, jde sledování kamery a mikrofonu vynechat a zbytek aplikace funguje dál. [Kritéria](https://support.google.com/googleplay/android-developer/answer/16559646), [formulář](https://support.google.com/googleplay/android-developer/answer/13392821)
- **Sledovací aplikace.** Pravidla míří na sledování jiné osoby. Text v obchodě proto uvádí, že je funkce jen pro vlastní telefon. Příznak `isMonitoringTool` podle našeho výkladu není potřeba, stránka ale tento případ výslovně neřeší. [Zdroj](https://support.google.com/googleplay/android-developer/answer/12955211?hl=en)
- **Cílová verze.** Nové aplikace musí cílit aspoň na API 36. Aplikace cílí na 37. [Zdroj](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en)
- **Paměť.** Od 15. února 2027 musí aplikace zůstat pod limity paměti. Google je měří na telefonech uživatelů, takže první čísla ukáže až Play Console. Limit pro kód se týká až aplikací s více než 10 MB kódu. [Přehled termínů](https://developer.android.com/distribute/play-policies)
- **Zásady soukromí.** Povinné v Play Console i v aplikaci, na veřejné adrese a ne jako PDF. [Zdroj](https://support.google.com/googleplay/android-developer/answer/10144311)

## Zásady ochrany soukromí

Jediný zdroj je [`privacy_policy.md`](../../app/src/main/res/raw/privacy_policy.md). Aplikace zobrazuje přímo tento soubor. Sestavení `full` za něj přidá dodatek o dotazech na servery. Po sloučení do `main` může do Play Console přijít adresa:

`https://github.com/Arkapr-dot/privacy-snitch/blob/main/app/src/main/res/raw/privacy_policy.md`

Vydavatel uvedený v textu musí odpovídat jménu v obchodě. Před zveřejněním ho podle účtu uprav. Kontaktem jsou GitHub Issues, takže text neobsahuje osobní e-mail. S každou změnou práce s údaji uprav i datum.

## Data safety

Google za sběr považuje odeslání údajů z telefonu. Zpracování jen v telefonu se neuvádí. [Zdroj](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en)

| Otázka | Odpověď |
| --- | --- |
| Sbírá nebo sdílí aplikace některý z uvedených typů údajů? | Ne |
| Šifrování při přenosu, žádost o smazání | Při odpovědi Ne se neuplatní. |

Odpověď platí jen pro sestavení `play`, které nemá oprávnění `INTERNET`. Knihovny pro reklamu a analytiku aplikace neobsahuje. Před vydáním ověř ve výsledném manifestu, že tam `INTERNET`, `ACCESS_NETWORK_STATE` ani `BIND_VPN_SERVICE` není:

```powershell
.\gradlew.bat :app:processPlayReleaseMainManifest
Select-String -Path app\build\intermediates\merged_manifests\playRelease\*\AndroidManifest.xml -Pattern "uses-permission|BIND_VPN_SERVICE"
```

## Další formuláře v Play Console

| Formulář | Odpověď |
| --- | --- |
| Reklamy | Ne |
| Přístup k aplikaci | Vše je dostupné bez přihlášení. |
| Kategorie | Nástroje |
| Cílová skupina | 18 a více. Aplikace není určená dětem. |
| Zdravotní, finanční, zpravodajské a vládní funkce | Ne |
| Status obchodníka | Rozhodne vydavatel podle své situace. Nový účet ho musí uvést hned při založení. U obchodníka se od 1. března 2027 veřejně ukáže i adresa a telefon. [Zdroj](https://support.google.com/googleplay/android-developer/answer/17594752?hl=en) |
| Dotazník k hodnocení obsahu | Bez násilí, sexu, hazardu, komunikace mezi uživateli a nákupů. |

**Trvalá služba, typ `specialUse`**

- Popis: *User-enabled monitoring that notes on the device when a camera or the microphone is in use, so the user can review it. It never opens the camera or records audio.*
- Dopad přerušení: *Camera and microphone use during the interruption is missed and cannot be recovered later, so the user's timeline would be incomplete.*
- Video: otevřít Časovou osu, zapnout sledování, potvrdit vysvětlení, ukázat trvalé oznámení, použít fotoaparát, ukázat záznam a sledování vypnout z oznámení. Hotové je v souborech projektu jako `play/sledovani-kamery-a-mikrofonu.mp4`, v repozitáři není.

## Text a grafika

Vše je ve [`fastlane/metadata/android/cs-CZ`](../../fastlane/metadata/android/cs-CZ): název, krátký a dlouhý popis, ikona 512 × 512 a hlavní grafika 1024 × 500. Obojí vychází ze stávajícího loga. Aplikace je jen česky, proto chybí anglický text.

Pět snímků 1080 × 2400 je v `images/phoneScreenshots`: přehled soukromí, detail aplikace, podklady vydavatele, kdo odesílá nejvíc dat a časová osa. Aplikace Sonda na nich je naše testovací. Chrome je na dvou z nich jako příklad předinstalované aplikace. Když se obrazovky změní, pořiď nové. Povoleno je 2 až 8 snímků, delší strana nejvýš 2,3násobek kratší. [Zdroj](https://support.google.com/googleplay/android-developer/answer/9866151?hl=en)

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

4. Sestav balíček. Bude v `app\build\outputs\bundle\playRelease\app-play-release.aab`:

   ```powershell
   .\gradlew.bat :app:testPlayDebugUnitTest :app:lintPlayRelease :app:bundlePlayRelease
   ```

Bez těchto hodnot vznikne nepodepsaný balíček. Když některá chybí, sestavení skončí chybou s jejím názvem. Klíče a hesla nikdy nepatří do Gitu. `.gitignore` běžné přípony klíčů vynechává, je to ale jen pojistka.

Každé nahrání potřebuje vyšší `versionCode`.

## VPN

Sledování dotazů na servery přes `VpnService` je pro Google Play nejrizikovější část aplikace:

- Rozhraní je určené pro aplikace, jejichž hlavní funkcí je VPN. Výjimky, například sledování používání aplikací nebo síťové nástroje, pravidla spojují s potřebou vzdáleného serveru. Ten tu není. [Zdroj](https://support.google.com/googleplay/android-developer/answer/12564964?hl=en)
- Přenos ke koncovému bodu VPN musí být šifrovaný. Jak by Google posoudil VPN, která končí přímo v telefonu, není jisté.
- Je potřeba samostatný formulář, videa a zmínka v popisu. Vlastní souhlas s možností odmítnout už aplikace má.
- Dotazy po předání systému opouštějí telefon. Není jisté, zda to Google považuje za sběr. Opatrná odpověď v Data safety je uvést historii prohlížení jako volitelnou, pro funkci aplikace. Šifrování při přenosu nejde slíbit, protože závisí na nastavení soukromého DNS.

**Doporučení:** na Google Play vydat sestavení `play` bez VPN a tuto funkci nechat v `full`.

Pokud by se VPN přesto odesílala, musí v popisu být například tento odstavec:

> Volitelné sledování dotazů na servery používá rozhraní Androidu VpnService. Místní VPN v telefonu prochází jen dotazy na názvy serverů, aby bylo vidět, které servery si aplikace vyhledávají. Ostatní provoz jí neprochází a tvoji polohu ani připojení neskrývá. Funkce je na začátku vypnutá a zapne se až po tvém souhlasu.

Kdyby se rozhodnutí změnilo, stačí na Google Play nahrát sestavení `full` a podle tohoto oddílu upravit popis, Data safety i zásady soukromí na veřejné adrese. Sdílený kód se funkce dotýká jen přes `NetworkFeature`, který má v každém sestavení vlastní podobu.
