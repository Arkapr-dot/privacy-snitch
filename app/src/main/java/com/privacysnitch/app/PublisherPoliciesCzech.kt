package com.privacysnitch.app

import com.privacysnitch.app.DeclaredCondition.CONSENT
import com.privacysnitch.app.DeclaredCondition.OPTIONAL
import com.privacysnitch.app.DeclaredCondition.PERMISSION
import com.privacysnitch.app.DeclaredData.ACCOUNT_ID
import com.privacysnitch.app.DeclaredData.ADDRESS_BOOK
import com.privacysnitch.app.DeclaredData.ADVERTISING_ID
import com.privacysnitch.app.DeclaredData.APPROXIMATE_LOCATION
import com.privacysnitch.app.DeclaredData.BIOMETRIC
import com.privacysnitch.app.DeclaredData.CONTACT_DETAILS
import com.privacysnitch.app.DeclaredData.DEVICE_ID
import com.privacysnitch.app.DeclaredData.INSTALLATION_ID
import com.privacysnitch.app.DeclaredData.INSTALLED_APPS
import com.privacysnitch.app.DeclaredData.IN_APP_ACTIVITY
import com.privacysnitch.app.DeclaredData.LOCATION
import com.privacysnitch.app.DeclaredData.MESSAGES
import com.privacysnitch.app.DeclaredData.PAYMENT_DATA
import com.privacysnitch.app.DeclaredData.PRECISE_LOCATION
import com.privacysnitch.app.DeclaredData.PURCHASE_HISTORY
import com.privacysnitch.app.DeclaredData.SEARCH_HISTORY
import com.privacysnitch.app.DeclaredPurpose.ADVERTISING
import com.privacysnitch.app.DeclaredPurpose.ANALYTICS
import com.privacysnitch.app.DeclaredPurpose.MARKETING
import com.privacysnitch.app.DeclaredPurpose.PERSONALIZATION
import com.privacysnitch.app.DeclaredPurpose.SECURITY
import com.privacysnitch.app.DeclaredPurpose.SERVICE
import com.privacysnitch.app.DeclaredRecipient.AD_PARTNERS
import com.privacysnitch.app.DeclaredRecipient.ANALYTICS_PROVIDERS
import com.privacysnitch.app.DeclaredRecipient.BUSINESS_PARTNERS
import com.privacysnitch.app.DeclaredRecipient.GROUP_COMPANIES
import com.privacysnitch.app.DeclaredRecipient.OTHER_USERS
import com.privacysnitch.app.DeclaredRecipient.SERVICE_PROVIDERS
import com.privacysnitch.app.PublisherCategory.ACTIVITY
import com.privacysnitch.app.PublisherCategory.AD_SHARING
import com.privacysnitch.app.PublisherCategory.AD_TARGETING

/** Czech apps and Czech editions of apps. Short passages are quoted from each publisher's own document. */
internal fun czechPolicies(): List<PublisherPolicy> = listOf(
    policy(
        "cz.alza.eshop", "Alza",
        "https://www.alza.cz/privacy-policy",
        "2026-08-31"
    ) {
        reports(AD_TARGETING, "Personalizaci a cílenou reklamu si můžete kdykoliv vypnout v Nastavení soukromí.")
        reports(ACTIVITY, "pomocí historie vašich objednávek a chování na webu dokážeme nabídnout relevantnější nabídky")
        declares(
            LOCATION, "Pokud aplikaci povolíte používat lokační údaje, můžeme používat i polohy vašeho přístroje",
            setOf(SERVICE, PERSONALIZATION), condition = PERMISSION
        )
        declares(
            PURCHASE_HISTORY, "pomocí historie vašich objednávek a chování na webu dokážeme nabídnout relevantnější nabídky",
            setOf(PERSONALIZATION)
        )
    },
    policy(
        "at.billa.international.czech", "BILLA",
        "https://www.billa.cz/ochrana-osobnich-udaju"
    ) {
        reports(AD_TARGETING, "segmenty s konkrétními skupinami zákazníků, kterým je pak adresována personalizovaná reklama", CONSENT)
        reports(ACTIVITY, "předpovídáme vaše osobní preference, zájmy, (nákupní) chování, interakci s našimi kanály", CONSENT)
        declares(
            APPROXIMATE_LOCATION, "Geolokační údaje: poštovní směrovací číslo, město, stát",
            setOf(ADVERTISING, PERSONALIZATION), condition = CONSENT
        )
        declares(
            PURCHASE_HISTORY, "zpracováváme Data zákaznického klubu a Nákupní údaje (nákupní chování)",
            setOf(PERSONALIZATION), condition = CONSENT
        )
        declares(ACCOUNT_ID, "je veden pod jedinečným číslem zákazníka", setOf(SERVICE))
    },
    policy(
        "cz.citymove", "Citymove",
        "https://www.citymove.app/en/privacy-policy",
        "2024-04-01"
    ) {
        declares(
            PRECISE_LOCATION, "location data based on GPS, location data derived from other operations",
            setOf(SERVICE), setOf(GROUP_COMPANIES, SERVICE_PROVIDERS, ANALYTICS_PROVIDERS), condition = PERMISSION
        )
        declares(
            IN_APP_ACTIVITY, "Location data, device details, details of the service used",
            setOf(MARKETING), setOf(BUSINESS_PARTNERS), condition = CONSENT
        )
        declares(CONTACT_DETAILS, "e-mail address, telephone number", setOf(SERVICE), setOf(GROUP_COMPANIES, SERVICE_PROVIDERS))
    },
    policy(
        "com.datart.production", "DATART",
        "https://www.datart.cz/napoveda/zasady-ochrany-osobnich-udaju"
    ) {
        reports(ACTIVITY, "zpracováváme údaje o Vámi provedeném nákupu či o poskytnutých službách")
        declares(ACCOUNT_ID, "Tento kód slouží jako identifikátor zákazníka")
        declares(
            PURCHASE_HISTORY, "odešleme informace o Vámi zakoupeném zboží spolu s Vaší emailovou adresou službě heureka.cz",
            recipients = setOf(BUSINESS_PARTNERS), condition = CONSENT, namedRecipients = "Heureka.cz"
        )
        declares(
            CONTACT_DETAILS, "budeme využívat Vaši e-mailovou adresu nebo telefonní číslo",
            setOf(MARKETING), condition = CONSENT
        )
    },
    policy(
        "cz.gov.edoklady", "eDoklady",
        "https://edoklady.gov.cz/osobni-udaje-a-cookies"
    ) {
        declares(LOCATION, "geolokace zařízení v geodetickém standartu WGS84", setOf(SERVICE), condition = PERMISSION)
        declares(
            DEVICE_ID, "IP adresa nebo jiný identifikátor zařízení dostupný v daném technickém toku",
            setOf(SECURITY), setOf(SERVICE_PROVIDERS)
        )
    },
    policy(
        "cz.seznam.email", "Email.cz",
        "https://o-seznam.cz/pravni-informace/ochrana-udaju/email/"
    ) {
        declares(MESSAGES, "Data poskytnutá v těle a hlavičce e-mailu", setOf(SERVICE))
        declares(CONTACT_DETAILS, "Alternativní e-mail", setOf(SECURITY))
    },
    policy(
        "cz.fio.sb2", "Fio Smartbanking",
        "https://www.fio.cz/docs/cz/fio_informacni_memorandum.pdf",
        "2026-12-11"
    ) {
        declares(DEVICE_ID, "identifikace zařízení, ze kterého se klient připojuje")
        declares(
            BIOMETRIC, "Banka shromažďuje, zpracovává a uchovává biometrickou charakteristiku elektronického podpisu klienta.",
            condition = CONSENT
        )
    },
    policy(
        "cz.ulikeit.damejidlo", "foodora",
        "https://www.foodora.cz/contents/privacy.htm"
    ) {
        reports(AD_TARGETING, "zobrazujeme cílené reklamy na naší platformě a na mediálních platformách třetích stran", CONSENT)
        reports(ACTIVITY, "interakcí s platformou, jako jsou položky přidané do košíku, a dalších údajů získaných")
        declares(
            PRECISE_LOCATION, "Údaje o poloze včetně adresy, PSČ, města, země, zeměpisné délky a šířky",
            setOf(SERVICE, PERSONALIZATION, MARKETING, ADVERTISING)
        )
        declares(
            PURCHASE_HISTORY, "Údaje o objednávce a doručení včetně údajů o doručení, historie objednávek, názvů produktů",
            setOf(SERVICE, PERSONALIZATION, MARKETING, ADVERTISING, ANALYTICS)
        )
        declares(
            IN_APP_ACTIVITY, "interakcí s platformou, jako jsou položky přidané do košíku, a dalších údajů získaných",
            setOf(PERSONALIZATION, ADVERTISING, ANALYTICS)
        )
        declares(PAYMENT_DATA, "Údaje o platbě včetně údajů o platební metodě, částky platby")
    },
    policy(
        "cz.csas.georgego", "George (Česká spořitelna)",
        "https://www.csas.cz/static_internet/cs/Systemy_a_aplikace/Extranet/MSF/Prilohy/zasady_zpracovani_osobnich_udaju_cs.pdf"
    ) {
        declares(
            LOCATION, "povolili přístup k údajům např. lokalizace zařízení, wifi, k níž je připojeno",
            setOf(SECURITY), condition = PERMISSION
        )
        declares(INSTALLED_APPS, "seznam nainstalovaných aplikací", setOf(SECURITY))
        declares(
            BIOMETRIC, "záznam hlasu a zpracování osobních údajů, které jsou spojené s biometrickými charakteristikami vašeho hlasu",
            setOf(SECURITY), condition = CONSENT
        )
    },
    policy(
        "cz.ursimon.heureka.client.android", "Heureka.cz",
        "https://heureka.group/cs/podminky-pouzivani/ochrana-osobnich-udaju-na-portalech-heureka-group-a-s",
        "2025-10-01"
    ) {
        reports(AD_TARGETING, "využíváme k tomu, abychom Vám mohli zobrazovat či zasílat nabídky přizpůsobené pro Vás na míru", CONSENT)
        reports(AD_SHARING, "Údaje o Vašem chování na našem portálu můžeme předávat reklamním a sociálním sítím", CONSENT)
        reports(ACTIVITY, "údaje o Vašem chování na našem portálu (zejména zboží a služby, které si zobrazujete")
        declares(
            APPROXIMATE_LOCATION, "IP adresa a z ní odvozená poloha, identifikace zařízení, jeho technické parametry",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(
            DEVICE_ID, "IP adresa a z ní odvozená poloha, identifikace zařízení, jeho technické parametry",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(
            IN_APP_ACTIVITY, "Údaje o Vašem chování na našem portálu můžeme předávat reklamním a sociálním sítím",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(
            PAYMENT_DATA, "celé číslo Vaší platební karty bude uloženo u poskytovatele platebních metod",
            setOf(SERVICE), setOf(BUSINESS_PARTNERS), condition = OPTIONAL
        )
    },
    policy(
        "com.johnniek.inpocasi.widget", "In-počasí",
        "https://www.in-pocasi.cz/o-webu/app-en.php"
    ) {
        reports(ACTIVITY, "to analyze the use of the In-počasí application")
        declares(
            LOCATION, "our Company uses your location to get weather data and display the weather forecast",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(
            IN_APP_ACTIVITY, "We use tools (Google Analytics and Firebase) to analyze the use",
            setOf(ANALYTICS), setOf(ANALYTICS_PROVIDERS), namedRecipients = "Google Analytics, Firebase"
        )
    },
    policy(
        "cz.mafra.jizdnirady", "Jízdní řády IDOS",
        "https://idos.cz/pp/ppi.e.html",
        "2024-11-04"
    ) {
        declares(ADVERTISING_ID, "advertising ID - purpose of use: advertising", setOf(ADVERTISING))
        declares(LOCATION, "location - purpose of use: whispering nearby stops, finding connections by location", setOf(SERVICE))
        declares(CONTACT_DETAILS, "e-mail - purpose of use: communication with the customer", setOf(SERVICE))
    },
    policy(
        "cz.kb.ndb", "KB+",
        "https://www.kb.cz/getmedia/ac23494a-ce5e-475c-b296-955bf44faf7f/Informace-o-zpracovani-osobnich-udaju.pdf",
        "2026-12-01"
    ) {
        reports(ACTIVITY, "Z těchto dat odvozujeme např. Vaše transakční chování a přizpůsobujeme mu naši nabídku")
        declares(LOCATION, "informace o Vaší poloze, IP adrese, informace o Vaší aktivitě na našich webových stránkách")
        declares(DEVICE_ID, "sériová a výrobní čísla zařízení (MAC adresa)", setOf(SECURITY))
        declares(
            PURCHASE_HISTORY, "transakční údaje o platbách kartou, výběrech a vkladech realizovaných prostřednictvím bankomatů",
            setOf(PERSONALIZATION)
        )
        declares(
            BIOMETRIC, "Pro Vaše ověření na dálku s využitím biometrických údajů tváře z fotografie",
            setOf(SECURITY), condition = CONSENT
        )
    },
    policy(
        "cz.kosik", "Košík.cz",
        "https://www.kosik.cz/osobni-udaje/ochrana-udaju-zakazniku"
    ) {
        reports(AD_TARGETING, "vytváření přizpůsobených nabídek a cílených reklam, které vám zobrazíme na webu")
        reports(AD_SHARING, "také předáváme reklamním a sociálním sítím údaje o vašem chování na webu", CONSENT)
        reports(ACTIVITY, "kdy jej prohlížíte přes naši mobilní aplikaci, zejména zboží a služby, které si zobrazujete")
        declares(
            APPROXIMATE_LOCATION, "pro tento účel zpracováváme také vaši IP adresu a z ní odvozenou polohu",
            setOf(PERSONALIZATION)
        )
        declares(DEVICE_ID, "IP adresa a z ní odvozená poloha, identifikace zařízení, jeho technické parametry")
        declares(
            IN_APP_ACTIVITY, "také předáváme reklamním a sociálním sítím údaje o vašem chování na webu",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(
            PURCHASE_HISTORY, "předávat informace o zakoupeném zboží a vaši e-mailovou adresu",
            recipients = setOf(SERVICE_PROVIDERS)
        )
    },
    policy(
        "cz.kupi", "Kupi.cz",
        "https://o-seznam.cz/pravni-informace/ochrana-udaju/kupi-cz/"
    ) {
        reports(AD_TARGETING, "pro vylepšování stránek a cílení reklamy informace o tom, které stránky jste si prohlédli", CONSENT)
        reports(ACTIVITY, "držíme ho kvůli navázání věcí, co u nás uživatelé dělají")
        declares(LOCATION, "Základní lokalita se vám nastaví pomocí prohlížeče nebo pomocí IP adresy", setOf(SERVICE))
        declares(ACCOUNT_ID, "RUS účet je pro Kupi čistě numerické ID", setOf(SERVICE))
        declares(
            IN_APP_ACTIVITY, "pro vylepšování stránek a cílení reklamy informace o tom, které stránky jste si prohlédli",
            setOf(ADVERTISING, ANALYTICS), condition = CONSENT
        )
        declares(CONTACT_DETAILS, "použijeme vaši e-mailovou adresu pro zaslání", setOf(SERVICE, MARKETING), condition = OPTIONAL)
    },
    policy(
        "com.adleritech.app.liftago.passenger", "Liftago",
        "https://www.liftago.cz/en/personal-data-processing-and-cookie-policy"
    ) {
        reports(AD_TARGETING, "Personalization of advertising and other marketing activities", CONSENT)
        reports(AD_SHARING, "Persons with whom we cooperate in our marketing activities and analytics")
        declares(
            PRECISE_LOCATION, "location data (GPS coordinates from ordering until the end of the ride)",
            setOf(SERVICE, MARKETING)
        )
        declares(PAYMENT_DATA, "one-way payment card hash", setOf(SERVICE))
    },
    policy(
        "cz.seznam.mapy", "Mapy.com",
        "https://o-seznam.cz/pravni-informace/ochrana-udaju/mapy-com/"
    ) {
        reports(ACTIVITY, "Výrazy, které jste v minulosti hledali")
        declares(
            LOCATION, "Data o vaší poloze jsou používána pro zobrazení vaší pozice na mapě",
            setOf(SERVICE, PERSONALIZATION), condition = PERMISSION
        )
        declares(
            LOCATION, "sbíráme vaše polohová data, a to i v případě, že aplikaci právě nepoužíváte",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(
            LOCATION, "budeme zasílat informaci o vaší aktuální poloze vámi vybraným osobám",
            setOf(SERVICE), setOf(OTHER_USERS), condition = OPTIONAL
        )
        declares(SEARCH_HISTORY, "Výrazy, které jste v minulosti hledali", setOf(SERVICE))
        declares(IN_APP_ACTIVITY, "jak často a jakým způsobem používáte jejich funkce", setOf(SERVICE))
    },
    policy(
        "cz.mbank", "mBank",
        "https://www.mbank.cz/informace-k-produktum/dokumenty-ke-stazeni/dokumenty/zasady-ochrany-osobnich-udaju-pro-mobilni-aplikace.pdf"
    ) {
        reports(ACTIVITY, "Analytické identifikátory – používáme je ke sledování chování uživatelů")
        declares(
            ADVERTISING_ID, "Reklamní identifikátory – umožňují nám přizpůsobit marketingový obsah",
            setOf(ADVERTISING, MARKETING), condition = CONSENT
        )
        declares(DEVICE_ID, "značce, modelu a hardwarovém identifikátoru mobilního zařízení", setOf(SECURITY))
        declares(
            LOCATION, "poloha (např. při hledání nejbližšího bankomatu nebo pobočky)",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(ADDRESS_BOOK, "kontakty (např. při provádění plateb)", setOf(SERVICE), condition = PERMISSION)
        declares(
            IN_APP_ACTIVITY, "Analytické identifikátory – používáme je ke sledování chování uživatelů",
            setOf(ANALYTICS), setOf(ANALYTICS_PROVIDERS)
        )
        declares(BIOMETRIC, "biometrie (např. při přihlašování nebo autorizaci operací)", setOf(SECURITY), condition = PERMISSION)
    },
    policy(
        "cz.o2.moje", "Moje O2",
        "https://www.o2.cz/soukromi/zasady-zpracovani-osobnich-udaju"
    ) {
        reports(AD_TARGETING, "relevantního zacílení reklamy produktů a služeb na konkrétní zákazníky", CONSENT)
        reports(ACTIVITY, "záznamy o transakcích ve webových či mobilních aplikacích")
        declares(
            LOCATION, "provozní a lokalizační údaje (jsou zpracovány u zákazníků služeb O2 na základě souhlasu",
            setOf(MARKETING), condition = CONSENT
        )
        declares(DEVICE_ID, "IMEI koncového zařízení")
    },
    policy(
        "cz.airbank.android", "My Air (Air Bank)",
        "https://www.airbank.cz/file-download/zasady-ochrany-osobnich-udaju-my-air"
    ) {
        reports(ACTIVITY, "podrobnosti o tom, jakým způsobem jste naši službu použili")
        declares(DEVICE_ID, "jedinečné identifikátory zařízení", setOf(SECURITY, SERVICE))
        declares(IN_APP_ACTIVITY, "podrobnosti o tom, jakým způsobem jste naši službu použili", setOf(SERVICE, SECURITY))
    },
    policy(
        "cz.albert.app", "Můj Albert",
        "https://www.albert.cz/zasady-zpracovani-osobnich-udaju",
        "2026-11-30"
    ) {
        reports(AD_SHARING, "můžeme se společností Google Ireland Limited také sdílet údaje z trackingu pro potřeby vyhodnocení", CONSENT, namedRecipients = "Google Ireland")
        reports(ACTIVITY, "údaje získané o Vašem užívání aplikace Můj Albert a údaje získané z historie")
        declares(
            INSTALLATION_ID, "instalační ID a další trackovací funkcionality",
            setOf(PERSONALIZATION, MARKETING, ANALYTICS), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(
            LOCATION, "údaje o aktuální nebo obvyklé poloze koncového zařízení uživatele",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(PURCHASE_HISTORY, "účtenky a historie nákupů", setOf(SERVICE, PERSONALIZATION, MARKETING, ANALYTICS, SECURITY))
        declares(
            IN_APP_ACTIVITY, "recepty a ingredience (uživatelem vyhledané či oblíbené nebo jemu doporučené)",
            setOf(PERSONALIZATION, MARKETING, ANALYTICS)
        )
        declares(
            INSTALLED_APPS, "ověření, zda máte ve svém zařízení nainstalovanou aplikaci příslušné banky",
            condition = OPTIONAL
        )
    },
    policy(
        "cz.tmobile.oneapp", "Můj T-Mobile",
        "https://www.t-mobile.cz/dcpublic/Informace-o-ochrane-osobnich-udaju-pro-pouziti-aplikace-Muj-T-Mobile.pdf",
        "2026-08-17"
    ) {
        reports(AD_TARGETING, "pro účely optimalizace zobrazované reklamy", CONSENT)
        reports(AD_SHARING, "Naše aplikace využívá služby společnosti Facebook Customer Audience a Facebook Pixel", CONSENT, namedRecipients = "Facebook")
        reports(ACTIVITY, "Tyto nástroje nám pomáhají pochopit, jakým způsobem se používá naše aplikace", CONSENT)
        declares(
            LOCATION, "Aplikace vyžaduje informace o Vaší aktuální poloze pro účely odeslání relevantních nabídek",
            setOf(MARKETING), condition = CONSENT
        )
        declares(
            ADDRESS_BOOK, "Aplikace vyžaduje přístup ke kontaktům/adresáři pro účely personalizace Vašeho seznamu služeb",
            setOf(PERSONALIZATION), condition = PERMISSION
        )
        declares(
            ACCOUNT_ID, "Unikátní ID uživatele pro účely identifikování celého profilu a spravovaných služeb",
            setOf(SERVICE)
        )
        declares(
            PURCHASE_HISTORY, "Provedené objednávky (prodejní transakce)",
            setOf(MARKETING), setOf(AD_PARTNERS), condition = CONSENT
        )
    },
    policy(
        "com.vodafone.core.digiopcocz.react", "Můj Vodafone+",
        "https://www.vodafone.cz/o-vodafonu/ke-stazeni/ochrana-soukromi/doplnujici-informace-konkretni-sluzby-a-produkty/zpracovani-osobnich-udaju-muj-vodafone/"
    ) {
        declares(
            LOCATION, "zaznamenaná poloha zpracovávána pouze v Aplikaci v rámci telefonního přístroje",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(DEVICE_ID, "číslo IMEI, zašifrované a maskované", setOf(ANALYTICS), condition = CONSENT)
        declares(INSTALLED_APPS, "jaké aplikace máte v telefonu nainstalovány", setOf(ANALYTICS), condition = CONSENT)
    },
    policy(
        "com.pragonauts.notino", "Notino",
        "https://www.notino.cz/ochrana-osobnich-udaju/",
        "2020-09-15"
    ) {
        reports(AD_TARGETING, "provozovatelům marketingových nástrojů pro zobrazení cílené reklamy na dalších webových stránkách", CONSENT)
        reports(AD_SHARING, "S vaším souhlasem můžeme vaše osobní údaje předat taktéž sociálním sítím či provozovatelům marketingových nástrojů", CONSENT)
        reports(ACTIVITY, "Údaje vzniklé na základě trvání smlouvy, konkrétně zakoupené produkty")
        declares(PURCHASE_HISTORY, "Údaje vzniklé na základě trvání smlouvy, konkrétně zakoupené produkty", setOf(SERVICE))
        declares(
            CONTACT_DETAILS, "s vámi může Notino Partner komunikovat, konkrétně e-mailová adresa a telefonní číslo",
            setOf(SERVICE), setOf(BUSINESS_PARTNERS), condition = OPTIONAL
        )
    },
    policy(
        "cz.seznam.novinky", "Novinky.cz",
        "https://o-seznam.cz/pravni-informace/ochrana-udaju/novinky-cz/aplikace/"
    ) {
        reports(ACTIVITY, "prostřednictvím nichž získáváme představu o tom, jakým způsobem je aplikace využívána")
    },
    policy(
        "net.cme.voyo.cz", "Oneplay",
        "https://tv.nova.cz/gdpr/informace-o-zpracovani-osobnich-udaju-oneplay",
        "2026-08-17"
    ) {
        reports(AD_TARGETING, "za účelem maximálního možného přizpůsobení zobrazované reklamy")
        reports(AD_SHARING, "partnerů, na základě Vámi poskytnutého souhlasu, za účelem personalizace obchodních sdělení", CONSENT)
        reports(ACTIVITY, "údaje o vašem uživatelském chování při sledování videoobsahu")
        declares(ADVERTISING_ID, "reklamní identifikátor mobilního zařízení", setOf(SECURITY))
        declares(
            APPROXIMATE_LOCATION, "údaje o zeměpisné poloze stanovené na úrovni konkrétního města/obce dle IP adresy",
            setOf(SERVICE, SECURITY)
        )
        declares(
            IN_APP_ACTIVITY, "údaje o vašem uživatelském chování při sledování videoobsahu",
            setOf(SERVICE, PERSONALIZATION, ANALYTICS)
        )
        declares(CONTACT_DETAILS, "vaše jméno, adresu, e-mail, telefonní číslo", setOf(SERVICE, MARKETING))
    },
    policy(
        "cz.zasilkovna.app", "Packeta (Zásilkovna)",
        "https://www.packeta.com/privacy-policy",
        "2026-10-29"
    ) {
        declares(
            LOCATION, "use information about your current location when you hand over a parcel for transport",
            setOf(MARKETING), condition = CONSENT
        )
        declares(
            ACCOUNT_ID, "The main identifier of a user in the Zásilkovna application is the telephone number",
            setOf(SERVICE)
        )
    },
    policy(
        "cz.penny.app", "PENNY",
        "https://www.penny.cz/Ochrana-osobnich-udaju"
    ) {
        reports(ACTIVITY, "údaje o nákupu a košíku, (2) hlavní údaje o zákazníkovi")
        declares(
            PURCHASE_HISTORY, "údaje o nákupu a košíku, (2) hlavní údaje o zákazníkovi",
            setOf(MARKETING, PERSONALIZATION), setOf(SERVICE_PROVIDERS), condition = CONSENT
        )
        declares(
            IN_APP_ACTIVITY, "(8) údaje o interakci a reakci",
            setOf(MARKETING, PERSONALIZATION), setOf(SERVICE_PROVIDERS), condition = CONSENT
        )
        declares(CONTACT_DETAILS, "zaregistrovali zadáním své e-mailové adresy (slouží jako uživatelské jméno)", setOf(SERVICE))
    },
    policy(
        "cz.chmu.pocasi", "Počasí ČHMÚ",
        "https://www.chmi.cz/o-chmu/povinne-zverejnovane-informace/zasady-soukromi-aplikace-pocasi-chmu"
    ) {
        excludes(AD_TARGETING, "nezobrazuje reklamu ani inzerci", R.string.policy_no_ads)
        excludes(AD_SHARING, "nejsou využívána k marketingovým účelům ani nejsou sdílena s třetími stranami", R.string.policy_no_ad_sharing)
        reports(ACTIVITY, "plně anonymizovaná statistická data o přístupech na jednotlivé obrazovky")
        declares(APPROXIMATE_LOCATION, "přibližná geografická poloha", setOf(SERVICE), setOf(SERVICE_PROVIDERS))
        declares(DEVICE_ID, "identifikátor zařízení", setOf(SERVICE), setOf(SERVICE_PROVIDERS))
    },
    policy(
        "cz.iprima.app", "prima+",
        "https://www.iprima.cz/informacni-memorandum-o-zpracovavani-osobnich-udaju-uzivatelu-internetovych-stranek",
        "2024-12-16"
    ) {
        reports(AD_TARGETING, "Pro účely personalizované reklamy na Platformách jsou Vaše osobní údaje zpracovávány", CONSENT)
        reports(ACTIVITY, "typ, počet a četnost shlédnutí jednotlivých prvků obsahu", CONSENT)
        declares(LOCATION, "ověřování polohy Vašeho zařízení z důvodů teritoriálního omezení licenčních práv", setOf(SERVICE))
        declares(
            IN_APP_ACTIVITY, "typ, počet a četnost shlédnutí jednotlivých prvků obsahu",
            setOf(ANALYTICS), condition = CONSENT
        )
        declares(
            PAYMENT_DATA, "v rámci poskytování služeb za úplatu budeme zpracovávat také informace o Vašich platbách",
            setOf(SERVICE), condition = OPTIONAL
        )
    },
    policy(
        "cz.rb.app.smartphonebanking", "Raiffeisenbank",
        "https://www.rb.cz/attachments/gdpr/gdpr-informacni-memorandum.pdf",
        "2026-12-08"
    ) {
        reports(ACTIVITY, "monitoringem chování návštěvníků našich webových stránek a aplikací", CONSENT)
        declares(
            DEVICE_ID, "anonymní identifikátor zařízení pro ověření, zda je aplikace spuštěna na stejném zařízení",
            setOf(SECURITY)
        )
        declares(LOCATION, "geolokační údaje jako například údaje o geografické poloze, domovské pobočce, místě pořízení platebního příkazu")
        declares(INSTALLED_APPS, "metadata potenciálně škodlivých aplikací a nastavení oznámení", setOf(SECURITY))
        declares(
            BIOMETRIC, "budeme zpracovávat také vaše biometrické údaje odvozené ze záznamu vaší podoby",
            setOf(SECURITY), condition = OPTIONAL
        )
        declares(PURCHASE_HISTORY, "údaje o provedených platebních transakcích, údaje o použití platebních prostředků")
    },
    policy(
        "cz.rohlik.app", "Rohlik.cz",
        "https://www.rohlik.cz/stranka/zasady-zpracovani-zakaznici"
    ) {
        reports(AD_TARGETING, "za účelem přizpůsobení naší reklamy a reklamy našich partnerů vašim zájmům", CONSENT)
        reports(ACTIVITY, "využívá číslo vašeho zákaznického účtu a nákupní historii pro zobrazení přizpůsobeného obsahu")
        declares(ACCOUNT_ID, "použít jedinečný identifikátor (ID uživatele) ke sledování vašeho chování", condition = CONSENT)
        declares(
            PURCHASE_HISTORY, "využívá číslo vašeho zákaznického účtu a nákupní historii pro zobrazení přizpůsobeného obsahu",
            setOf(PERSONALIZATION)
        )
        declares(
            PURCHASE_HISTORY, "pro zájmové a behaviorální cílení se používají údaje o vašich předchozích nákupech",
            setOf(ADVERTISING), condition = CONSENT
        )
    },
    policy(
        "cz.etnetera.mobile.rossmann", "ROSSMANN CLUB",
        "https://www.rossmann.cz/obsah/soukromi-a-podminky/prohlaseni-o-ochrane-osobnich-udaju",
        "2024-11-18"
    ) {
        reports(ACTIVITY, "budeme pracovat s vašimi údaji o předchozích nákupech tak, aby vám naše nabídky", CONSENT)
        declares(
            PURCHASE_HISTORY, "budeme pracovat s vašimi údaji o předchozích nákupech tak, aby vám naše nabídky",
            setOf(PERSONALIZATION, MARKETING), condition = CONSENT
        )
        declares(CONTACT_DETAILS, "můžeme vaši e-mailovou adresu použít pro rozesílku ROSSMANN novinek", setOf(MARKETING))
    },
    policy(
        "cz.seznam.sbazar", "Sbazar.cz",
        "https://o-seznam.cz/pravni-informace/ochrana-udaju/sbazar-cz/"
    ) {
        declares(CONTACT_DETAILS, "Tento mechanismus slouží k ověření identity Inzerenta", setOf(SECURITY))
        declares(MESSAGES, "Text poptávky a navazující konverzace mezi Zájemcem a Inzerentem", setOf(SECURITY))
    },
    policy(
        "cz.seznam.sreality", "Sreality.cz",
        "https://o-seznam.cz/pravni-informace/ochrana-udaju/sreality-cz/aplikace/"
    ) {
        reports(ACTIVITY, "získáváme představu o tom, jakým způsobem je aplikace využívaná")
        declares(ACCOUNT_ID, "jsou nám známé přihlašovací údaje do služby", setOf(SERVICE))
        declares(IN_APP_ACTIVITY, "získáváme představu o tom, jakým způsobem je aplikace využívaná", setOf(ANALYTICS))
    },
    policy(
        "cz.tesco.clubcard", "Tesco Clubcard",
        "https://www.itesco.cz/help/pages/dokumenty/pravidla-pro-ochranu-osobnich-udaju-a-cookies/pravidla-pro-ochranu-osobnich-udaju-a-cookies",
        "2026-07-27"
    ) {
        reports(ACTIVITY, "zdali jste nakoupili v obchodě anebo online, popř. informace v kterém obchodě, nákupní košík")
        declares(
            LOCATION, "udělili souhlas ke geolokaci, používáme tuto funkci, abychom Vám na základě Vaší aktuální polohy",
            setOf(SERVICE), condition = CONSENT
        )
        declares(ACCOUNT_ID, "login a heslo, datum registrace, číslo Clubcard", setOf(SERVICE))
        declares(
            PURCHASE_HISTORY, "zpracovává informace o nákupu za účelem přidělení kupónů a voucherů",
            setOf(MARKETING, ANALYTICS), setOf(SERVICE_PROVIDERS)
        )
        declares(
            IN_APP_ACTIVITY, "zpracovávat analytické informace o způsobu Vašeho použití aplikace",
            setOf(ANALYTICS), condition = CONSENT
        )
    },
    policy(
        "hr.asseco.android.jimba.mUCI.cz", "UniCredit Smart Banking",
        "https://www.unicreditbank.cz/content/dam/cee2020-pws-cz/cz-dokumenty/o-bance/dulezite-dokumenty/UCB_GDPR_Pouceni_II_CZ_V06.pdf"
    ) {
        reports(ACTIVITY, "můžeme získat informace například o vaší poloze, kontaktech nebo způsobu používání aplikací", PERMISSION)
        declares(
            LOCATION, "můžeme získat informace například o vaší poloze, kontaktech nebo způsobu používání aplikací",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(
            ADDRESS_BOOK, "můžeme získat informace například o vaší poloze, kontaktech nebo způsobu používání aplikací",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(
            BIOMETRIC, "Se souhlasem klienta zpracováváme také jeho biometrické osobní údaje",
            setOf(SECURITY), condition = CONSENT
        )
    },
    policy(
        "cz.csob.smart", "ČSOB Smart",
        "https://www.csob.cz/csob/ochrana-osobnich-udaju",
        "2026-04-01"
    ) {
        reports(ACTIVITY, "Vyhodnocujeme, jak používáte svůj účet a o jaké služby máte zájem.")
        declares(
            LOCATION, "mohou sbírat údaje o poloze vašich mobilních zařízení, pokud je využíváte k čerpání služeb",
            setOf(SECURITY)
        )
        declares(
            INSTALLED_APPS, "metadata všech nainstalovaných aplikací pro vyhodnocení potencionálně škodlivých aplikací v zařízení",
            setOf(SECURITY)
        )
        declares(BIOMETRIC, "na základě vašeho souhlasu – některé biometrické údaje", condition = CONSENT)
    }
)
