# Zásady ochrany soukromí

Platí od 22. 12. 2026 pro aplikaci Privacy Snitch (com.privacysnitch.app). Vydavatelem je vývojář s účtem Arkapr-dot na GitHubu.

## Stručně

Privacy Snitch zpracovává údaje v tvém telefonu a vývojáři je neposílá. Nemá vlastní server, účty, reklamy ani analytické nástroje.

## Co aplikace čte

- Seznam aplikací, které jí Android zpřístupní: název, ikonu, název balíčku, čas poslední aktualizace, typ podle Androidu, například hra, stav oprávnění a to, zda má zapnutou službu usnadnění nebo přístup k oznámením. Zjistí také, která aplikace je výchozí pro SMS a hovory a které umějí otevřít libovolný web nebo pořídit fotku. Slouží k přehledu oprávnění a k posouzení, který přístup se u daného typu dá čekat.
- Instalační soubor jiné aplikace, když v jejím detailu otevřeš část Reklamní a analytické knihovny. Hledá v něm názvy známých knihoven a jejich výchozí nastavení. Výsledek neukládá.
- Informace o telefonu: výrobce, model, verzi Androidu a datum bezpečnostní záplaty. Slouží k zobrazení na obrazovce Telefon a systém.
- Objem dat přenesených aplikacemi a součástmi systému, podle zvoleného období za 24 hodin až 30 dní. Čte ho, jen když jí v nastavení Androidu povolíš přístup k údajům o používání.
- Čas instalace aplikací a kdy byly naposledy otevřené, když otevřeš přehled Nepoužívané aplikace nebo Úklid přístupů. Také potřebuje přístup k údajům o používání a výsledek neukládá.

Aplikace nečte tvoje zprávy, fotky ani dokumenty.

## Sledování kamery a mikrofonu

Tato funkce je volitelná a na začátku je vypnutá. Když ji zapneš, běží na pozadí, ukazuje trvalé oznámení a po restartu telefonu se znovu spustí. Zaznamenává:

- kdy se kamera nebo mikrofon začaly a přestaly používat a o kterou kameru šlo,
- která aplikace byla v tu chvíli na obrazovce, pokud máš povolený přístup k údajům o používání,
- které aplikace si v časové ose označíš jako v pořádku.

Privacy Snitch při tom nic nefotí ani nenahrává. Android mu neřekne, kdo kameru nebo mikrofon použil, proto záznam není důkazem o konkrétní aplikaci. Sledování vypneš v časové ose nebo přímo v oznámení.

## Změny mezi kontrolami

Aby aplikace poznala, co se změnilo, uloží si po každém skenu seznam nalezených aplikací, jejich názvy a citlivé přístupy, které mají povolené. Při dalším skenu ho porovná a zapíše nové a odebrané aplikace a přístupy.

Denní kontrola je volitelná a na začátku je vypnutá. Když ji zapneš, sken přibližně jednou denně proběhne na pozadí. Oznámení přijde, jen když některá aplikace získala citlivý přístup. Kontrolu vypneš na stránce Co se změnilo.

## Úklid přístupů

Průvodce otevírá nastavení Androidu, ale sám žádný přístup nemění. Když u aplikace zvolíš Ponechat a příště se neptat, uloží si název balíčku a druhy ponechaných přístupů, aby je znovu nenabízel. Volbu zrušíš na úvodní stránce průvodce tlačítkem Znovu nabízet. Po odinstalování aplikace se smaže při dalším otevření průvodce.

## Uložení a smazání

Úplné výsledky skenu a objemy dat drží aplikace jen v paměti. Po jejím ukončení zmizí.

Seznam z posledního skenu a zjištěné změny jsou v databázi v telefonu, ke které ostatní aplikace nemají přístup. Každý další sken seznam nahradí. Změny se po 30 dnech smažou, nejpozději při dalším otevření aplikace nebo další kontrole. Dřív je smažeš tlačítkem Smazat změny. Seznam z posledního skenu přitom zůstane, aby bylo s čím porovnat, a smažeš ho odinstalováním nebo vymazáním dat aplikace v nastavení Androidu.

Záznamy sledování ukládá také do databáze v telefonu, která není ostatním aplikacím přístupná. Po 7 dnech je smaže, při vypnutém sledování až při dalším otevření aplikace. Dřív je smažeš na časové ose tlačítkem Smazat historii. Označení aplikací jako v pořádku zůstane, dokud ho nezrušíš nebo nesmažeš historii. Volby z Úklidu přístupů jsou uložené také jen v telefonu. Všechno zmizí i po odinstalování. Nic z toho se neukládá do zálohy Androidu.

Přístup k údajům o používání můžeš kdykoli vypnout v nastavení Androidu. Protože vývojář žádné tvoje údaje nemá, nemá ani co smazat.

## Sdílení

Vývojář tvoje údaje nemá, takže je nemůže prodat ani předat. Žádost nebo námitku pro vydavatele jiné aplikace Privacy Snitch jen připraví. Text předá aplikaci, kterou vybereš, a odeslání je na tobě. Odkaz na zdroj se otevře v prohlížeči až po klepnutí. Pro otevřenou stránku pak platí zásady jejího provozovatele.

Pokud aplikaci nainstaluješ z Google Play, může Google podle nastavení tvého telefonu poskytnout vývojáři souhrnné statistiky a hlášení o pádech. Tyto údaje zpracovává Google, Privacy Snitch je sám nesbírá.

## Změny a kontakt

Když se změní práce s údaji, změní se i tento text a datum nahoře. Dotazy k soukromí můžeš poslat přes https://github.com/Arkapr-dot/privacy-snitch/issues. Dotazy jsou tam veřejné, proto do nich nepiš osobní údaje.
