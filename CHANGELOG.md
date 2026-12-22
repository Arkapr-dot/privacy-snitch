# Historie změn

## Připravuje se

- Nový úvod při prvním spuštění ve třech krocích řekne, co Privacy Snitch ukáže, co ukázat nemůže a co si přečte a uloží. První kontrola začne, až když s tím souhlasíš. Úvod můžeš kdykoli znovu otevřít dole na hlavní obrazovce.
- Volitelné povolení se vysvětlí až tam, kde je potřeba: proč, co všechno umožní a co udělat v nastavení. Když ho nezapneš, aplikace řekne, že zbytek funguje dál.
- Když Android skrývá oznámení, sledování i denní kontrola na to upozorní a odkážou do nastavení.
- Srozumitelnější texty: čtyři části detailu se jmenují Co říká vydavatel, Co má povoleno, Co jsme zaznamenali a Kolik dat odeslala. Místo skenu se všude píše kontrola.
- Opraveno: Nepoužívané aplikace zůstaly navždy na „Načítání…“, když se kontrola nedokončila.

## v0.5.0 – Časová osa a dotazy na servery

- Nová stránka **Co se změnilo** porovná každý sken s předchozím a ukáže nové aplikace, nově povolené a odebrané přístupy. Co Android nepřečetl, to se za změnu nevydává.
- Volitelná denní kontrola na pozadí upozorní, jen když některá aplikace získá citlivý přístup.
- Přehled **Nepoužívané aplikace** ukazuje stažené aplikace s citlivým přístupem, které podle Androidu nikdo neotevřel aspoň 30 dní, s odkazem do nastavení.
- Volitelné sledování kamery a mikrofonu zapisuje, kdy se používaly a která aplikace byla přitom na obrazovce. Android neprozrazuje, kdo je skutečně použil, a aplikace to u každého záznamu uvádí.
- Časová osa záznamů za 7 dní. Upozornění přijde nejvýš jednou denně pro stejnou aplikaci a senzor, a jen když použití neodpovídá druhu aplikace. Očekávané použití jde označit.
- Upozornění, časová osa a detail aplikace zohledňují typ aplikace podle Androidu a uvádějí důvod. Například u hry je zadní kamera možná, přední neobvyklá.
- Nový blok Souvislosti v detailu porovnává povolené přístupy s typem aplikace, s účelem podle vydavatele a se zaznamenaným použitím.
- Úvodní obrazovka začíná aplikacemi, jejichž přístup jejich typ nevysvětluje. Při prvním spuštění krátce řekne, k čemu Privacy Snitch je.
- Seznam aplikací je kratší. Zdroje podkladů jsou v detailu, takže klepnutí na řádek vždy otevře aplikaci a ne web.
- Část Pozorováno v detailu ukazuje poslední záznamy použití kamery a mikrofonu.
- Volitelné sledování dotazů na servery přes místní VPN (Android 10 a novější). VPN prochází jen vyhledávání adres serverů, ostatní provoz ne. Ukládá se název serveru, aplikace, den a počet.
- U známých domén je uvedeno, komu patří a zda slouží reklamě, analytice nebo hlášení chyb. Dotazy na reklamní služby se porovnají s tvrzením vydavatele, bez verdiktu.
- S nastaveným poskytovatelem soukromého DNS sledování dotazů nejde zapnout, protože by telefon ztratil připojení k internetu.
- Obě sledování jsou vypnutá, dokud je po vysvětlení nezapneš. Záznamy zůstávají v telefonu a jdou smazat.
- Tmavý režim podle nastavení telefonu.
- Velké písmo, malé displeje a tablety: odkazy na více řádků už nemají uříznutá písmena, filtry a tlačítka se zalomí na další řádek a na širokém displeji zůstává text v čitelné šířce.
- TalkBack oznámí název otevřené obrazovky, konec skenu i chyby, čte související řádky najednou a texty jako české i v telefonu nastaveném na jiný jazyk.
- Aplikace má dvě sestavení. Verze pro Google Play je bez sledování dotazů na servery a bez oprávnění k internetu. Verze `full` ho potřebuje, aby mohla předat dotazy sledované přes místní VPN.
- Nový přehled **Kdo odesílá nejvíc dat** řadí aplikace, systém Android a předinstalované služby podle odeslaného objemu za 24 hodin, 7 nebo 30 dní. Ukazuje jen objemy, ne obsah ani příjemce.
- Hledání aplikací nerozlišuje háčky a čárky.
- Opraveno: tlačítko Zobrazit všechny aplikace otevřelo naposledy použitý filtr nebo hledání, přehled dat ztratil místo po návratu z detailu a blok Souvislosti chyběl u aplikací bez povolených přístupů.
- Opraveno: při rychlém přepnutí kamery mohl záznam uvést druhou z nich a při dlouho otevřené aplikaci se mohlo ukázat, že na obrazovce nic nebylo.
- Mezi vysvětlená oprávnění patří reklamní identifikátor a zdroj instalace.
- Detail aplikace ukazuje známé reklamní a analytické knihovny, které aplikace obsahuje, a u některých i výchozí nastavení sběru dat. U služeb, které podle dokumentace umějí předávat události reklamním partnerům ze serveru, je to uvedeno s odkazem. Knihovna nedokazuje odeslání údajů.
- Katalog vydavatelů se rozrostl z 10 na 106 aplikací, včetně českých bank, operátorů, obchodů a médií. Vrstva Deklarováno nově ukazuje typy údajů a identifikátory, účel, příjemce a podmínky podle zásad vydavatele, vždy s pasáží, odkazem a datem ověření.
- Nová stránka Sdílení mezi servery vysvětluje, co telefon nemůže vidět, kde si sdílení ověřit u Mety a TikToku a jak ztížit spojení údajů. Připraví také text žádosti o přístup k údajům nebo námitky proti reklamě, který odesíláš ty.

## v0.4.0 – Čtyři vrstvy důkazů

- Detail aplikace rozděluje informace na Deklarováno, Povoleno, Pozorováno a Odesláno. Každá vrstva uvádí, co je doložené a co Privacy Snitch nezjišťuje nebo zjistit nemůže.
- U oprávnění je vidět čas, kdy je Android nahlásil.
- Kategorie podkladů mají neutrální názvy. Dřívější nadpis „Sbírá historii prohlížení“ zahrnoval i volitelnou synchronizaci.
- Katalog vydavatelů nově obsahuje YouTube, Google, Mapy Google, Spotify, Netflix, Firefox, Telegram a WhatsApp.
- Odstraněn nepoužívaný a duplicitní kód.
- Zapnutá služba usnadnění přístupu a čtení oznámení se nově počítají mezi citlivé přístupy a jsou vidět v detailu.
- Mezi sledované přístupy patří i zdravotní údaje z Health Connect, účty, zvukové soubory, všechny soubory, údaje o používání a zařízení v okolí.
- Stav zvláštních přístupů čteme od Androidu 11 přímo ze systému. Na starších verzích zůstává nedostupný.
- Aplikace pro Android 5.1 a starší už se neoznačují jako povolené, pokud jim uživatel přístup vypnul.
- Poloha na pozadí je součástí souhrnu polohy.
- Souhrn odeslaných dat uvádí, když zahrnuje jen Wi-Fi nebo více aplikací. Selhání statistik se už nezobrazí jako nulový přenos.
- Ikona, kterou nelze vykreslit, už neshodí seznam ani detail. Jedna nečitelná aplikace neukončí celý sken.
- Obsah nezakrývá klávesnice ani výřez displeje. Seznam systémových aplikací se po návratu z detailu zobrazí hned.

## v0.3.1 – Osobní údaje a přenesená data

- Mezi citlivá oprávnění nově patří SMS, historie hovorů, telefon, kalendář a tělesné senzory. Aplikace s těmito přístupy se dříve zobrazovaly jako bez uděleného citlivého oprávnění.
- Zvláštní přístupy s vlastním přepínačem v nastavení, například zobrazení přes ostatní aplikace, už se neoznačují jako neudělené. Jejich stav je uveden jako nedostupný.
- Detail aplikace umí po povolení přístupu k údajům o používání ukázat objem odeslaných a přijatých dat za 7 dní, včetně podílu na pozadí.
- Telefon a systém odkazuje na nastavení soukromí Androidu se záznamem skutečných přístupů (Android 12 a novější).

## [v0.3.0](https://github.com/Arkapr-dot/privacy-snitch/tree/v0.3.0) – Telefon a systém

- Přehled zařízení a dostupných systémových aplikací s odkazy do detailu oprávnění.
- Interaktivní kruhový graf otevírá filtrované výsledky. Návrat z detailu obnoví filtr a pozici seznamu.
- Rozbalovací skupiny v detailu rozlišují způsob udělování a aktuální stav oprávnění. Rozšířený český katalog popisuje například AdServices, služby v popředí a synchronizaci.
- Údaj o přesnosti polohy je označen jako souhrn skupiny Poloha.

## [v0.2.0](https://github.com/Arkapr-dot/privacy-snitch/tree/v0.2.0) – Material 3 Redesign

- Nový **Přehled soukromí** s kruhovým grafem citlivých oprávnění, kompaktním seznamem aplikací a odkazem na všechny výsledky.
- Stručnější zobrazení kategorií podkladů vydavatelů se zachováním informace o pokrytí.
- Průběh skenu je přímo v tlačítku se stabilní výškou. Během skenu jsou další klepnutí blokována.
- Rozdělení větších souborů Compose a vyčlenění navigace a sdílených komponent.

## [v0.1.0-alpha.2](https://github.com/Arkapr-dot/privacy-snitch/tree/v0.1.0-alpha.2)

- Sjednocený výklad udělených oprávnění v seznamu a detailu, včetně polohy, médií a Bluetooth. Neurčený rozsah přístupu je označen.
- Po návratu ze systémového nastavení se obnoví stav aplikace v detailu i ve výsledcích. Při chybě skenu zůstává poslední úspěšný výsledek s upozorněním.
- Vydavatelské nálezy zachovávají podmínky a odkazy už v seznamu. Nález u Chrome vychází z volitelné synchronizace historie.

## [v0.1.0-alpha.1](https://github.com/Arkapr-dot/privacy-snitch/tree/v0.1.0-alpha.1)

- První alfa pro Android s lokálním skenem aplikací a jejich oprávnění.
- Filtrované výsledky kontroly, detail aplikace a přehled skupin oprávnění.
- Lokální katalog podkladů vydavatelů, kategorie nálezů a odkazy na zdroje.
