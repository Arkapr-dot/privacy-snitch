# Zásady ochrany soukromí

Platí od 22. 12. 2026 pro aplikaci Privacy Snitch (com.privacysnitch.app). Vydavatelem je vývojář s účtem Arkapr-dot na GitHubu.

## Stručně

Privacy Snitch zpracovává údaje v tvém telefonu a vývojáři je neposílá. Nemá vlastní server, účty, reklamy ani analytické nástroje.

## Co aplikace čte

- Seznam aplikací, které jí Android zpřístupní: název, ikonu, název balíčku, čas poslední aktualizace, stav oprávnění a to, zda má zapnutou službu usnadnění nebo přístup k oznámením. Slouží k přehledu oprávnění.
- Typ aplikace: kategorii, kterou uvedl její tvůrce, a to, zda aplikace slouží jako prohlížeč, fotoaparát nebo jako výchozí aplikace pro zprávy či telefon. Slouží k posouzení, zda přístup k takové aplikaci patří.
- Instalační soubor jiné aplikace, když v jejím detailu otevřeš část Reklamní a analytické knihovny. Hledá v něm názvy známých knihoven a jejich výchozí nastavení. Výsledek neukládá.
- Informace o telefonu: výrobce, model, verzi Androidu, úroveň API a datum bezpečnostní záplaty. Slouží k zobrazení na obrazovce Telefon a systém.
- Objem dat přenesených aplikacemi a součástmi systému, podle zvoleného období za 24 hodin až 30 dní. Čte ho, jen když jí v nastavení Androidu povolíš přístup k údajům o používání.

Aplikace nečte tvoje zprávy, fotky ani dokumenty.

## Sledování kamery a mikrofonu

Tato funkce je volitelná a na začátku je vypnutá. Když ji zapneš, běží na pozadí, ukazuje trvalé oznámení a po restartu telefonu se znovu spustí. Zaznamenává:

- kdy se kamera nebo mikrofon začaly a přestaly používat a o kterou kameru šlo,
- která aplikace byla v tu chvíli na obrazovce, pokud máš povolený přístup k údajům o používání,
- které aplikace si v časové ose označíš jako v pořádku.

Privacy Snitch při tom nic nefotí ani nenahrává. Android mu neřekne, kdo kameru nebo mikrofon použil, proto záznam není důkazem o konkrétní aplikaci. Sledování vypneš v časové ose nebo přímo v oznámení.

## Uložení a smazání

Výsledky skenu a objemy dat drží aplikace jen v paměti. Po jejím ukončení zmizí.

Záznamy sledování ukládá do databáze v telefonu, ke které ostatní aplikace nemají přístup. Po 7 dnech je smaže, při vypnutém sledování až při dalším otevření aplikace. Dřív je smažeš na časové ose tlačítkem Smazat historii. Označení aplikací jako v pořádku zůstane, dokud ho nezrušíš nebo nesmažeš historii. Všechno zmizí také po odinstalování. Nic z toho se neukládá do zálohy Androidu.

Přístup k údajům o používání můžeš kdykoli vypnout v nastavení Androidu. Protože vývojář žádné tvoje údaje nemá, nemá ani co smazat.

## Sdílení

Vývojář tvoje údaje nemá, takže je nemůže prodat ani předat. Žádost nebo námitku pro vydavatele jiné aplikace Privacy Snitch jen připraví. Text předá aplikaci, kterou vybereš, a odeslání je na tobě. Odkaz na zdroj se otevře v prohlížeči až po klepnutí. Pro otevřenou stránku pak platí zásady jejího provozovatele.

Pokud aplikaci nainstaluješ z Google Play, může Google podle nastavení tvého telefonu poskytnout vývojáři souhrnné statistiky a hlášení o pádech. Tyto údaje zpracovává Google, Privacy Snitch je sám nesbírá.

## Změny a kontakt

Když se změní práce s údaji, změní se i tento text a datum nahoře. Dotazy k soukromí můžeš poslat přes https://github.com/Arkapr-dot/privacy-snitch/issues. Dotazy jsou tam veřejné, proto do nich nepiš osobní údaje.
