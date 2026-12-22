# Měření výkonu

Workflow `Performance` sestaví dvě verze aplikace, nainstaluje je střídavě do stejného emulátoru a porovná start, sken, posouvání, paměť a zátěž sledování na pozadí. V emulátoru je navíc 120 vygenerovaných aplikací, aby měl sken co číst.

- `prepare.py` přidá do dočasné kopie zdrojů značky, které zapíší dobu skenu a jeho částí a okamžik, kdy jsou vidět výsledky. Do vydané aplikace se nedostanou.
- `apps.sh` vytvoří zkušební aplikace.
- `measure.py` měří a vypíše tabulku.

Emulátor je jiný než telefon. Platí jen srovnání verzí v jednom běhu, ne samotné časy.
