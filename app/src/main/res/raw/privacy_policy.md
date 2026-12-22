# Zásady ochrany soukromí

Platí od 22. 12. 2026 pro aplikaci Privacy Snitch (com.privacysnitch.app). Vydavatelem je vývojář s účtem Arkapr-dot na GitHubu.

## Stručně

Privacy Snitch zpracovává údaje v tvém telefonu a vývojáři je neposílá. Nemá vlastní server, účty, reklamy ani analytické nástroje. Oprávnění k internetu má jen kvůli volitelnému sledování dotazů na servery.

## Co aplikace čte

- Seznam aplikací, které jí Android zpřístupní: název, ikonu, název balíčku, čas poslední aktualizace, typ podle Androidu, například hra, stav oprávnění a to, zda má zapnutou službu usnadnění nebo přístup k oznámením. Zjistí také, která aplikace je výchozí pro SMS a hovory a které umějí otevřít libovolný web. Slouží k přehledu oprávnění a k posouzení, který přístup se u daného typu dá čekat.
- Instalační soubor jiné aplikace, když v jejím detailu otevřeš část Reklamní a analytické knihovny. Hledá v něm názvy známých knihoven a jejich výchozí nastavení. Výsledek neukládá.
- Informace o telefonu: výrobce, model, verzi Androidu a datum bezpečnostní záplaty. Slouží k zobrazení na obrazovce Telefon a systém.
- Objem dat přenesených aplikacemi a součástmi systému, podle zvoleného období za 24 hodin až 30 dní. Čte ho, jen když jí v nastavení Androidu povolíš přístup k údajům o používání.

## Sledování kamery a mikrofonu

Tato funkce je volitelná a na začátku je vypnutá. Když ji zapneš, běží na pozadí, ukazuje trvalé oznámení a po restartu telefonu se znovu spustí. Zaznamenává:

- kdy se kamera nebo mikrofon začaly a přestaly používat a o kterou kameru šlo,
- která aplikace byla v tu chvíli na obrazovce, pokud máš povolený přístup k údajům o používání,
- které aplikace si v časové ose označíš jako v pořádku.

Privacy Snitch při tom nic nefotí ani nenahrává. Android mu neřekne, kdo kameru nebo mikrofon použil, proto záznam není důkazem o konkrétní aplikaci. Sledování vypneš v časové ose nebo přímo v oznámení.

Aplikace nečte tvoje zprávy, fotky ani dokumenty. Ze síťového provozu čte jen dotazy na servery, a to pouze po zapnutí sledování popsaného níže.

## Sledování dotazů na servery

Tato funkce je volitelná, na začátku je vypnutá a vyžaduje Android 10 nebo novější. Před zapnutím tě požádá o souhlas aplikace i Android. Použije místní VPN v telefonu, kterou procházejí jen dotazy na názvy serverů (DNS). Ukládá:

- název serveru, například example.com,
- aplikaci, které Android dotaz přiřadí,
- den a počet dotazů.

Z názvů serverů se dá poznat, jaké aplikace a weby používáš. Privacy Snitch předá každý dotaz systému Android, který ho vyřídí podle nastavení tvé sítě a soukromého DNS. Dostane ho poskytovatel DNS, kterého telefon používá, například tvůj operátor. Zda je šifrovaný, záleží na nastavení telefonu. Vývojář ho nedostane. Aplikace také zjistí, zda je v telefonu nastavený poskytovatel soukromého DNS, protože sledování s ním nejde použít. Tuto informaci neukládá.

Ostatní provoz touto VPN neprochází, proto neskrývá tvou polohu ani připojení. Sledování vypneš v aplikaci nebo v oznámení. Po restartu telefonu zůstane vypnuté.

## Uložení a smazání

Výsledky skenu a objemy dat drží aplikace jen v paměti. Po jejím ukončení zmizí.

Záznamy sledování ukládá do databází v telefonu, ke kterým ostatní aplikace nemají přístup. Po 7 dnech je smaže, při vypnutém sledování až při dalším otevření aplikace. Dřív je smažeš na časové ose tlačítkem Smazat historii a na obrazovce Dotazy na servery tlačítkem Smazat záznamy serverů. Označení aplikací jako v pořádku zůstane, dokud ho nezrušíš nebo nesmažeš historii. Všechno zmizí také po odinstalování. Nic z toho se neukládá do zálohy Androidu.

Přístup k údajům o používání můžeš kdykoli vypnout v nastavení Androidu. Protože vývojář žádné tvoje údaje nemá, nemá ani co smazat.

## Sdílení

Vývojář tvoje údaje nemá, takže je nemůže prodat ani předat. Žádost nebo námitku pro vydavatele jiné aplikace Privacy Snitch jen připraví. Text předá aplikaci, kterou vybereš, a odeslání je na tobě. Odkaz na zdroj se otevře v prohlížeči až po klepnutí. Pro otevřenou stránku pak platí zásady jejího provozovatele.

Pokud aplikaci nainstaluješ z Google Play, může Google podle nastavení tvého telefonu poskytnout vývojáři souhrnné statistiky a hlášení o pádech. Tyto údaje zpracovává Google, Privacy Snitch je sám nesbírá.

## Změny a kontakt

Když se změní práce s údaji, změní se i tento text a datum nahoře. Dotazy k soukromí můžeš poslat přes https://github.com/Arkapr-dot/privacy-snitch/issues. Dotazy jsou tam veřejné, proto do nich nepiš osobní údaje.
