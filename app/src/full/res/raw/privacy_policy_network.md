## Doplněk: sledování dotazů na servery

Tato část platí jen pro úplnou verzi aplikace, která se instaluje mimo Google Play. Kvůli tomuto sledování má oprávnění k internetu.

Tato funkce je volitelná, na začátku je vypnutá a vyžaduje Android 10 nebo novější. Před zapnutím tě požádá o souhlas aplikace i Android. Použije místní VPN v telefonu, kterou procházejí jen dotazy na názvy serverů (DNS). Ukládá:

- název serveru, například example.com,
- aplikaci, které Android dotaz přiřadí,
- den a počet dotazů.

Z názvů serverů se dá poznat, jaké aplikace a weby používáš. Privacy Snitch předá každý dotaz systému Android, který ho vyřídí podle nastavení tvé sítě a soukromého DNS. Dostane ho poskytovatel DNS, kterého telefon používá, například tvůj operátor. Zda je šifrovaný, záleží na nastavení telefonu. Vývojář ho nedostane. Aplikace také zjistí, zda je v telefonu nastavený poskytovatel soukromého DNS, protože sledování s ním nejde použít. Tuto informaci neukládá.

Ostatní provoz touto VPN neprochází, proto neskrývá tvou polohu ani připojení. Sledování vypneš v aplikaci nebo v oznámení. Po restartu telefonu zůstane vypnuté.

Záznamy ukládá do databáze v telefonu, ke které ostatní aplikace nemají přístup, a nezálohuje je. Po 7 dnech je smaže, při vypnutém sledování až při dalším otevření aplikace. Dřív je smažeš na obrazovce Dotazy na servery tlačítkem Smazat záznamy serverů.
