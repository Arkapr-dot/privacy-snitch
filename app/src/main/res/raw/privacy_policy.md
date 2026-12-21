# Zásady ochrany soukromí

Platí od 21. 12. 2026 pro aplikaci Privacy Snitch (com.privacysnitch.app). Vydavatelem je vývojář s účtem Arkapr-dot na GitHubu.

## Stručně

Privacy Snitch zpracovává údaje jen v tvém telefonu. Vývojáři ani nikomu dalšímu je neposílá. Nemá účty, reklamy ani analytické nástroje.

## Co aplikace čte

- Seznam aplikací, které jí Android zpřístupní: název, ikonu, název balíčku, čas poslední aktualizace a stav oprávnění. Slouží k přehledu oprávnění.
- Informace o telefonu: výrobce, model, verzi Androidu, úroveň API a datum bezpečnostní záplaty. Slouží k zobrazení na obrazovce Telefon a systém.
- Objem dat přenesených aplikacemi za posledních 7 dní. Čte ho, jen když jí v nastavení Androidu povolíš přístup k údajům o používání.

## Sledování kamery a mikrofonu

Tato funkce je volitelná a na začátku je vypnutá. Když ji zapneš, běží na pozadí, ukazuje trvalé oznámení a po restartu telefonu se znovu spustí. Zaznamenává:

- kdy se kamera nebo mikrofon začaly a přestaly používat a o kterou kameru šlo,
- která aplikace byla v tu chvíli na obrazovce, pokud máš povolený přístup k údajům o používání,
- které aplikace si v časové ose označíš jako v pořádku.

Privacy Snitch při tom nic nefotí ani nenahrává. Android mu neřekne, kdo kameru nebo mikrofon použil, proto záznam není důkazem o konkrétní aplikaci. Sledování vypneš v časové ose nebo přímo v oznámení.

Aplikace nečte obsah zpráv, souborů ani síťového provozu.

## Uložení a smazání

Výsledky skenu a objemy dat drží aplikace jen v paměti. Po jejím ukončení zmizí.

Záznamy o kameře a mikrofonu ukládá do databáze v telefonu, ke které ostatní aplikace nemají přístup. Záznamy starší než 7 dní neukazuje a smaže je nejpozději s dalším záznamem. Celou historii i označení aplikací smažeš v časové ose tlačítkem Smazat historii. Všechno zmizí také po odinstalování. Nic z toho se neukládá do zálohy Androidu.

Přístup k údajům o používání můžeš kdykoli vypnout v nastavení Androidu. Protože vývojář žádné tvoje údaje nemá, nemá ani co smazat.

## Sdílení

Aplikace údaje nikomu neprodává ani nepředává. Odkaz na zdroj se otevře v prohlížeči až po klepnutí. Pro otevřenou stránku pak platí zásady jejího provozovatele.

Pokud aplikaci nainstaluješ z Google Play, může Google podle nastavení tvého telefonu poskytnout vývojáři souhrnné statistiky a hlášení o pádech. Tyto údaje zpracovává Google, Privacy Snitch je sám nesbírá.

## Změny a kontakt

Když se změní práce s údaji, změní se i tento text a datum nahoře. Dotazy k soukromí můžeš poslat přes https://github.com/Arkapr-dot/privacy-snitch/issues. Dotazy jsou tam veřejné, proto do nich nepiš osobní údaje.
