package com.privacysnitch.app

import com.privacysnitch.app.DeclaredCondition.CONSENT
import com.privacysnitch.app.DeclaredCondition.OPTIONAL
import com.privacysnitch.app.DeclaredCondition.PERMISSION
import com.privacysnitch.app.DeclaredData.ACCOUNT_ID
import com.privacysnitch.app.DeclaredData.ADDRESS_BOOK
import com.privacysnitch.app.DeclaredData.ADVERTISING_ID
import com.privacysnitch.app.DeclaredData.APPROXIMATE_LOCATION
import com.privacysnitch.app.DeclaredData.AUDIO
import com.privacysnitch.app.DeclaredData.BIOMETRIC
import com.privacysnitch.app.DeclaredData.CONTACT_DETAILS
import com.privacysnitch.app.DeclaredData.DEVICE_ID
import com.privacysnitch.app.DeclaredData.HEALTH_FITNESS
import com.privacysnitch.app.DeclaredData.INSTALLATION_ID
import com.privacysnitch.app.DeclaredData.INSTALLED_APPS
import com.privacysnitch.app.DeclaredData.IN_APP_ACTIVITY
import com.privacysnitch.app.DeclaredData.LOCATION
import com.privacysnitch.app.DeclaredData.MESSAGES
import com.privacysnitch.app.DeclaredData.PHOTOS_VIDEOS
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
import com.privacysnitch.app.PublisherCategory.BROWSING

/** Apps used in Czechia and elsewhere. Short passages are quoted from each publisher's own document. */
internal fun globalPolicies(): List<PublisherPolicy> = listOf(
    policy(
        "com.accuweather.android", "AccuWeather",
        "https://legal.accuweather.com/privacy-policy/",
        "2025-10-31"
    ) {
        reports(AD_TARGETING, "Deliver to You targeted or contextual advertising We and our advertising Providers believe")
        reports(AD_SHARING, "Providers may use information about Your visits to AccuWeather Sites and other web sites")
        reports(BROWSING, "certain information regarding Your internet viewing behaviors or practices, over periods of time")
        declares(PRECISE_LOCATION, "we collect, use and disclose your precise geolocation", condition = CONSENT)
        declares(ADVERTISING_ID, "Advertising ID (AAID) or ID for Advertising (IDFA)")
        declares(
            PURCHASE_HISTORY, "products or services purchased, obtained, or considered, or other purchasing or consuming histories",
            setOf(SERVICE, PERSONALIZATION, ADVERTISING, ANALYTICS, SECURITY), setOf(AD_PARTNERS, ANALYTICS_PROVIDERS)
        )
    },
    policy(
        "com.adobe.reader", "Adobe Acrobat Reader",
        "https://www.adobe.com/privacy/policy.html",
        "2025-10-24"
    ) {
        reports(AD_TARGETING, "in order to show you more relevant ads, we disclose with social media platforms", CONSENT)
        reports(AD_SHARING, "information about actions you take on our websites and apps, such as which pages", CONSENT)
        reports(ACTIVITY, "Use and navigation of Services and Software, including how you interact")
        declares(
            IN_APP_ACTIVITY, "information about actions you take on our websites and apps, such as which pages",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(DEVICE_ID, "browser and device type, settings, unique identifiers, version, language settings, and configuration")
        declares(
            PRECISE_LOCATION, "Precise geolocation (e.g., when you add location data about where a picture was taken",
            condition = OPTIONAL
        )
        declares(
            PHOTOS_VIDEOS, "receive through device-based settings (e.g., photos, location and camera)",
            setOf(SERVICE), condition = PERMISSION
        )
    },
    policy(
        "com.airbnb.android", "Airbnb",
        "https://www.airbnb.cz/help/article/3175",
        "2026-02-05"
    ) {
        reports(AD_TARGETING, "show, personalize, measure, and improve our advertising")
        reports(ACTIVITY, "interactions on the Airbnb Platform, search and booking history, and profile information")
        declares(
            PRECISE_LOCATION, "precise or approximate location determined from your IP address, mobile or other device’s GPS",
            condition = PERMISSION
        )
        declares(ADVERTISING_ID, "device and advertising identifiers, hardware and software information")
        declares(
            SEARCH_HISTORY, "interactions on the Airbnb Platform, search and booking history, and profile information",
            setOf(PERSONALIZATION)
        )
        declares(
            BIOMETRIC, "facial recognition data derived from photos and identification documents you submit for verification",
            setOf(SECURITY), condition = CONSENT
        )
        declares(ADDRESS_BOOK, "import or manually enter address book contacts", condition = OPTIONAL)
    },
    policy(
        "com.innersloth.spacemafia", "Among Us",
        "https://www.innersloth.com/privacy-policy/",
        "2023-07-01"
    ) {
        reports(ACTIVITY, "(such as your Internet Protocol address, device information, purchase history, and game play information)")
        declares(
            PURCHASE_HISTORY, "we may receive your purchase history from Itch, Epic Games, Google, Microsoft, Apple",
            setOf(SERVICE), condition = OPTIONAL
        )
        declares(
            IN_APP_ACTIVITY, "device information, purchase history, and game play information",
            setOf(ANALYTICS), setOf(ANALYTICS_PROVIDERS)
        )
    },
    policy(
        "com.bereal.ft", "BeReal",
        "https://bereal.com/privacy",
        "2026-12-08"
    ) {
        reports(AD_TARGETING, "Serving advertising tailored to your preferences and interests", CONSENT)
        reports(AD_SHARING, "These partners may collect information directly from your device or your use of the")
        reports(ACTIVITY, "Content viewed, Content interactions")
        declares(
            ADVERTISING_ID, "we may share mobile advertising IDs, device identifiers and advertising-exposure data with measurement partners",
            setOf(ANALYTICS), setOf(AD_PARTNERS)
        )
        declares(
            PRECISE_LOCATION, "by default, your precise location (street level) is shared but you can switch it",
            condition = OPTIONAL
        )
        declares(APPROXIMATE_LOCATION, "we infer your country, region and city based on your IP address", setOf(ANALYTICS))
        declares(
            ADDRESS_BOOK, "allow BeReal to access your address book to identify the friends",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(IN_APP_ACTIVITY, "Content viewed, Content interactions", setOf(SERVICE, ANALYTICS, SECURITY))
    },
    policy(
        "ee.mtakso.client", "Bolt",
        "https://bolt.eu/en/privacy/rides/privacy-for-riders/",
        "2025-04-11"
    ) {
        reports(AD_TARGETING, "market and advertise Bolt services and those of partners according to your preferences")
        reports(AD_SHARING, "We may also share your personal data with third parties")
        reports(ACTIVITY, "details of journeys (date and time, pick-up and drop-off addresses, journey distances and routes)")
        declares(
            PRECISE_LOCATION, "We collect data about your precise and/or approximate geolocation",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(ADVERTISING_ID, "unique device identifiers (such as your UUID and advertising identifiers)")
    },
    policy(
        "com.booking", "Booking.com",
        "https://www.booking.com/content/privacy.cs.html"
    ) {
        reports(AD_SHARING, "(např. identifikátory) můžeme prostřednictvím třetích stran sdílet s reklamními partnery")
        declares(DEVICE_ID, "Identifikátor mobilního zařízení (při používání našich mobilních aplikací)")
        declares(LOCATION, "můžete povolit sdílení aktuální polohy s Booking.com", setOf(SERVICE), condition = PERMISSION)
    },
    policy(
        "com.brave.browser", "Brave",
        "https://brave.com/privacy/browser/",
        "2026-09-23"
    ) {
        reports(AD_TARGETING, "Brave Ads work by matching relevant advertisements to you, inside the Brave Browser")
        declares(
            ACCOUNT_ID, "we assign your Brave browser a “Rewards Payment ID”",
            setOf(SERVICE, SECURITY), condition = OPTIONAL
        )
    },
    policy(
        "com.supercell.brawlstars", "Brawl Stars",
        "https://supercell.com/en/privacy-policy/",
        "2026-03-11"
    ) {
        reports(AD_TARGETING, "display and personalize in-game ads and serve behaviorally targeted advertising", CONSENT)
        reports(AD_SHARING, "This data is shared with your consent so that our ad partners can deliver", CONSENT)
        reports(ACTIVITY, "Data about your use of the Service, such as gameplay data, purchases made")
        declares(
            ADVERTISING_ID, "we may collect your advertising identifier (IDFA, GAID), vendor identifier, IP address, device ID",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(
            DEVICE_ID, "We share your device identifiers with selected partners for such ad delivery and personalization.",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(APPROXIMATE_LOCATION, "Approximate location data (as derived from IP address)")
        declares(
            IN_APP_ACTIVITY, "These partners may access data regarding your activities and your device",
            setOf(ADVERTISING), setOf(AD_PARTNERS)
        )
    },
    policy(
        "com.king.candycrushsaga", "Candy Crush Saga",
        "https://www.king.com/privacyPolicy",
        "2026-02-26"
    ) {
        reports(AD_TARGETING, "so that we can show you relevant third party ads in our Games", CONSENT)
        reports(AD_SHARING, "identifiers and other information from your device is collected and shared with our advertising partners")
        reports(ACTIVITY, "your progress through the Games, session time and duration")
        declares(
            ADVERTISING_ID, "We use ad identifiers and other information that we collect about you",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(DEVICE_ID, "identifiers such as IP address, device identifiers, ad identifiers, a King-specific player ID")
        declares(ACCOUNT_ID, "a randomly generated unique identifier known as a \"King Profile\"")
        declares(APPROXIMATE_LOCATION, "location information (state or country level) of your device settings")
        declares(
            ADDRESS_BOOK, "invite you to allow us to access your contacts to enable us to invite",
            setOf(SERVICE), condition = CONSENT
        )
        declares(MESSAGES, "Your messages will be used and stored by us", setOf(SERVICE, SECURITY), condition = OPTIONAL)
    },
    policy(
        "com.canva.editor", "Canva",
        "https://www.canva.com/policies/privacy-policy/",
        "2026-12-11"
    ) {
        reports(AD_TARGETING, "to deliver personalized advertisements (“ads”) on our Service and other sites")
        reports(AD_SHARING, "share certain information with our third party advertising partners, such as your email address, location")
        reports(ACTIVITY, "analyze your activity, content, media uploads and related data in your account")
        declares(
            LOCATION, "collect and use your location data for personalization, analytics, advertising and tax purposes",
            setOf(PERSONALIZATION, ANALYTICS, ADVERTISING), setOf(AD_PARTNERS)
        )
        declares(ADVERTISING_ID, "Device Identifiers used by Canva include the Android Advertising ID")
        declares(
            CONTACT_DETAILS, "such as your email address, location, cookie information and information relating to your use",
            setOf(ADVERTISING), setOf(AD_PARTNERS)
        )
    },
    policy(
        "com.openai.chatgpt", "ChatGPT",
        "https://openai.com/cs-CZ/policies/eu-privacy-policy/",
        "2026-08-24"
    ) {
        reports(AD_TARGETING, "k personalizaci reklam, které se vám zobrazují v našich službách", OPTIONAL)
        reports(ACTIVITY, "Shromažďujeme osobní údaje, které vložíte do našich Služeb")
        declares(DEVICE_ID, "Používání IP adresy a identifikátorů zařízení pro detekci zneužití.", setOf(SECURITY))
        declares(PRECISE_LOCATION, "například informace o poloze z GPS vašeho zařízení", condition = OPTIONAL)
        declares(ADDRESS_BOOK, "nahrajeme informace z adresářů vašeho zařízení", setOf(SERVICE), condition = OPTIONAL)
        declares(MESSAGES, "včetně vašich promptů a dalšího obsahu, který nahrajete")
    },
    policy(
        "com.supercell.clashofclans", "Clash of Clans",
        "https://supercell.com/en/privacy-policy/",
        "2026-03-11"
    ) {
        reports(AD_TARGETING, "display and personalize in-game ads and serve behaviorally targeted advertising", CONSENT)
        reports(AD_SHARING, "This data is shared with your consent so that our ad partners can deliver", CONSENT)
        reports(ACTIVITY, "Data about your use of the Service, such as gameplay data, purchases made")
        declares(
            ADVERTISING_ID, "we may collect your advertising identifier (IDFA, GAID), vendor identifier, IP address, device ID",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(
            DEVICE_ID, "We share your device identifiers with selected partners for such ad delivery and personalization.",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(APPROXIMATE_LOCATION, "Approximate location data (as derived from IP address)")
        declares(
            IN_APP_ACTIVITY, "These partners may access data regarding your activities and your device",
            setOf(ADVERTISING), setOf(AD_PARTNERS)
        )
    },
    policy(
        "com.supercell.clashroyale", "Clash Royale",
        "https://supercell.com/en/privacy-policy/",
        "2026-03-11"
    ) {
        reports(AD_TARGETING, "display and personalize in-game ads and serve behaviorally targeted advertising", CONSENT)
        reports(AD_SHARING, "This data is shared with your consent so that our ad partners can deliver", CONSENT)
        reports(ACTIVITY, "Data about your use of the Service, such as gameplay data, purchases made")
        declares(
            ADVERTISING_ID, "we may collect your advertising identifier (IDFA, GAID), vendor identifier, IP address, device ID",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(
            DEVICE_ID, "We share your device identifiers with selected partners for such ad delivery and personalization.",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(APPROXIMATE_LOCATION, "Approximate location data (as derived from IP address)")
        declares(
            IN_APP_ACTIVITY, "These partners may access data regarding your activities and your device",
            setOf(ADVERTISING), setOf(AD_PARTNERS)
        )
    },
    policy(
        "com.anthropic.claude", "Claude",
        "https://www.anthropic.com/legal/privacy",
        "2026-12-10"
    ) {
        reports(AD_TARGETING, "sharing your personal data for targeted advertising to promote our products and services")
        reports(AD_SHARING, "sharing your personal data for targeted advertising to promote our products and services")
        reports(ACTIVITY, "the dates and times of access, browsing history, search, information about the links you click")
        declares(
            PRECISE_LOCATION, "Consent (for example for precise device location or for health app integrations)",
            setOf(SERVICE), condition = CONSENT
        )
        declares(
            APPROXIMATE_LOCATION, "information about the location of the device derived from your IP address",
            setOf(SERVICE, MARKETING, SECURITY)
        )
        declares(
            ADVERTISING_ID, "identifiers (including device or advertising identifiers, probabilistic identifiers",
            setOf(SERVICE, MARKETING, SECURITY)
        )
        declares(
            IN_APP_ACTIVITY, "We may use your Inputs and Outputs to train and improve Anthropic AI models",
            setOf(SERVICE, SECURITY)
        )
        declares(
            AUDIO, "audio features, such as dictation, your speech is converted to a text Input",
            setOf(SERVICE), condition = OPTIONAL
        )
    },
    policy(
        "deezer.android.app", "Deezer",
        "https://www.deezer.com/legal/personal-datas"
    ) {
        reports(AD_TARGETING, "zobrazování cílených reklam na produkty, služby nebo obsah třetích stran", CONSENT)
        reports(ACTIVITY, "Interakce s produktem (včetně streamování, údajů o prohlížení)")
        declares(
            ACCOUNT_ID, "Identifikační číslo uživatele, které jsme vám přiřadili my při vaší registraci",
            setOf(SERVICE, PERSONALIZATION, MARKETING, ANALYTICS, SECURITY, ADVERTISING)
        )
        declares(
            DEVICE_ID, "identifikační čísla zařízení, která jsme shromáždili při používání služby Deezer",
            setOf(SERVICE, PERSONALIZATION, ANALYTICS, SECURITY, ADVERTISING)
        )
        declares(
            APPROXIMATE_LOCATION, "k určení hrubé polohy* (země, region nebo stát)",
            setOf(SERVICE, PERSONALIZATION, MARKETING, ANALYTICS, SECURITY, ADVERTISING)
        )
        declares(SEARCH_HISTORY, "Vyhledávání provedené ve službě Deezer*", setOf(SERVICE, PERSONALIZATION, MARKETING))
        declares(
            IN_APP_ACTIVITY, "Interakce s produktem (včetně streamování, údajů o prohlížení)",
            setOf(SERVICE, PERSONALIZATION, MARKETING, ANALYTICS, SECURITY, ADVERTISING)
        )
    },
    policy(
        "com.discord", "Discord",
        "https://discord.com/privacy",
        "2026-12-15"
    ) {
        reports(ACTIVITY, "Shromažďujeme údaje o tom, jak používáš Discord, a o tvých aktivitách v rámci služeb.")
        reports(AD_SHARING, "Omezené údaje také můžeme poskytovat reklamním platformám")
        declares(ADVERTISING_ID, "zahrnovat také ID zařízení, reklamní ID", condition = OPTIONAL)
        declares(
            IN_APP_ACTIVITY, "poskytovat informace partnerům provádějícím analýzy a měření",
            setOf(ANALYTICS), setOf(ANALYTICS_PROVIDERS), condition = OPTIONAL
        )
    },
    policy(
        "com.disney.disneyplus", "Disney+",
        "https://privacy.thewaltdisneycompany.com/en/current-privacy-policy/",
        "2025-09-30"
    ) {
        reports(AD_TARGETING, "Provide you with targeted advertising based on your activity on our sites and applications")
        reports(AD_SHARING, "we may share limited personal information about you, such as certain identifiers or hashed")
        reports(ACTIVITY, "Usage, viewing, technical, and device data when you visit our sites")
        declares(PRECISE_LOCATION, "including precise or approximate location information provided by a mobile or other device")
        declares(APPROXIMATE_LOCATION, "including precise or approximate location information provided by a mobile or other device")
        declares(DEVICE_ID, "including your browser or device type, unique device identifier, and IP address")
        declares(
            CONTACT_DETAILS, "certain identifiers or hashed email address, with third parties",
            setOf(ADVERTISING), setOf(AD_PARTNERS)
        )
    },
    policy(
        "com.dropbox.android", "Dropbox",
        "https://www.dropbox.com/privacy",
        "2025-05-30"
    ) {
        reports(ACTIVITY, "actions you take in your account (like sharing, editing, viewing, creating and moving files")
        declares(ADDRESS_BOOK, "You may choose to give us access to your contacts", setOf(SERVICE), condition = OPTIONAL)
        declares(DEVICE_ID, "identifiers associated with your devices", setOf(SECURITY))
        declares(
            LOCATION, "Your devices (depending on their settings) may also transmit location information to the Services",
            condition = PERMISSION
        )
        declares(
            IN_APP_ACTIVITY, "actions you take in your account (like sharing, editing, viewing, creating and moving files",
            setOf(SERVICE, MARKETING, SECURITY)
        )
        declares(PHOTOS_VIDEOS, "store your files, documents, photos, comments, messages", setOf(SERVICE))
    },
    policy(
        "com.duckduckgo.mobile.android", "DuckDuckGo",
        "https://duckduckgo.com/privacy",
        "2026-06-03"
    ) {
        excludes(BROWSING, "We don’t save or share your search, chat, or browsing history", R.string.policy_no_history)
        declares(
            APPROXIMATE_LOCATION, "sends us a random location nearish to you, which we also never log",
            setOf(SERVICE), condition = OPTIONAL
        )
    },
    policy(
        "com.duolingo", "Duolingo",
        "https://www.duolingo.com/privacy",
        "2026-05-26"
    ) {
        reports(AD_TARGETING, "for the purpose of providing you with personalized advertising")
        reports(AD_SHARING, "Duolingo may process and share your personal information")
        reports(ACTIVITY, "some of your activity will be logged by services called FullStory and Session Replay")
        declares(
            IN_APP_ACTIVITY, "third-party advertising networks, such as Unity, Meta, LiftOff, Pangle, Moloco, and Google",
            setOf(ADVERTISING), setOf(AD_PARTNERS), namedRecipients = "Unity, Meta, Liftoff, Pangle, Moloco, Google"
        )
        declares(ADDRESS_BOOK, "permission to access the contacts stored on your phone", setOf(SERVICE), condition = OPTIONAL)
        declares(
            AUDIO, "may be shared with AI vendors such as OpenAI and Google",
            setOf(SERVICE), setOf(SERVICE_PROVIDERS), condition = OPTIONAL, namedRecipients = "OpenAI, Google"
        )
    },
    policy(
        "com.ebay.mobile", "eBay",
        "https://www.ebay.co.uk/help/policies/member-behaviour-policies/user-privacy-notice-privacy-policy?id=4260",
        "2026-11-26"
    ) {
        reports(AD_TARGETING, "to provide you with personalised advertising and marketing communications", CONSENT)
        reports(AD_SHARING, "Third-party advertising partners such as Google, Meta, Microsoft, Pinterest, and TikTok", CONSENT, namedRecipients = "Google, Meta, Microsoft, Pinterest, TikTok")
        reports(ACTIVITY, "Data about the pages you visit, the access time, frequency and duration of visits")
        declares(
            PRECISE_LOCATION, "with your permission, the precise location data from your mobile device",
            setOf(SERVICE, SECURITY, ADVERTISING), condition = PERMISSION
        )
        declares(
            APPROXIMATE_LOCATION, "Processing of general location data (such as IP address or postal code)",
            setOf(SERVICE, PERSONALIZATION)
        )
        declares(ADVERTISING_ID, "device ID or individual device identifier, advertisement ID, individual device token")
        declares(
            BIOMETRIC, "processing of your biometric data to identify you or verify your age",
            setOf(SECURITY), condition = CONSENT
        )
    },
    policy(
        "com.flightradar24free", "Flightradar24",
        "https://www.flightradar24.com/privacy-policy",
        "2024-08-15"
    ) {
        reports(ACTIVITY, "information about your use of the Services")
        declares(
            PRECISE_LOCATION, "you may give us your authorization to gather the specific location of your mobile device",
            condition = PERMISSION
        )
        declares(
            DEVICE_ID, "your IP address, unique device ID, network and computer performance",
            setOf(SERVICE, PERSONALIZATION, MARKETING, ANALYTICS, SECURITY)
        )
        declares(
            CONTACT_DETAILS, "you are required to provide the following information; email address and password",
            setOf(SERVICE, PERSONALIZATION, MARKETING, ANALYTICS, SECURITY), condition = OPTIONAL
        )
    },
    policy(
        "com.google.android.apps.photos", "Fotky Google",
        "https://policies.google.com/privacy?hl=en-US",
        "2026-12-10"
    ) {
        declares(DEVICE_ID, "The information we collect includes unique identifiers, browser type and settings")
        declares(
            LOCATION, "Location information, such as may be determined by GPS, IP address, and other data",
            condition = PERMISSION
        )
    },
    policy(
        "com.garmin.android.apps.connectmobile", "Garmin Connect",
        "https://www.garmin.com/en-US/privacy/connect/policy/",
        "2026-01-09"
    ) {
        reports(ACTIVITY, "user behavior (e.g., features used, frequency of use)")
        declares(
            HEALTH_FITNESS, "activity, health, and wellness data (e.g., steps, distance, pace, activity time, calories burned, heart rate",
            setOf(SERVICE), condition = CONSENT
        )
        declares(
            LOCATION, "physical location of your device or connected mobile device will be collected",
            setOf(SERVICE), setOf(SERVICE_PROVIDERS), condition = OPTIONAL
        )
        declares(DEVICE_ID, "we collect device information such as device identifiers and settings", condition = OPTIONAL)
        declares(ADDRESS_BOOK, "grants us access to the contacts saved on their phone", setOf(SERVICE), condition = PERMISSION)
        declares(
            IN_APP_ACTIVITY, "user behavior (e.g., features used, frequency of use)",
            setOf(ANALYTICS, SECURITY, MARKETING), setOf(ANALYTICS_PROVIDERS)
        )
    },
    policy(
        "com.google.android.gm", "Gmail",
        "https://policies.google.com/privacy?hl=en-US",
        "2026-12-10"
    ) {
        declares(DEVICE_ID, "The information we collect includes unique identifiers, browser type and settings")
        declares(
            LOCATION, "Location information, such as may be determined by GPS, IP address, and other data",
            condition = PERMISSION
        )
    },
    policy(
        "com.google.android.googlequicksearchbox", "Google",
        "https://policies.google.com/privacy?hl=en-US",
        "2026-12-10"
    ) {
        declares(DEVICE_ID, "The information we collect includes unique identifiers, browser type and settings")
        declares(
            LOCATION, "Location information, such as may be determined by GPS, IP address, and other data",
            condition = PERMISSION
        )
    },
    policy(
        "com.google.android.apps.bard", "Google Gemini",
        "https://support.google.com/gemini/answer/13594961?hl=cs",
        "2026-12-14"
    ) {
        reports(ACTIVITY, "používá Google historii také k trénování modelů generativní umělé inteligence a personalizaci prostředí", OPTIONAL)
        declares(
            PRECISE_LOCATION, "S vaším souhlasem aplikace s Gemini zpracovávají také data z vašeho zařízení o přesné poloze",
            setOf(SERVICE), condition = CONSENT
        )
        declares(APPROXIMATE_LOCATION, "obecná oblast určená ze zařízení včetně IP adresy", setOf(SERVICE))
        declares(
            ADDRESS_BOOK, "protokoly hovorů a zpráv, kontakty (abyste mohli zůstat ve spojení), nainstalované aplikace",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(INSTALLED_APPS, "nainstalované aplikace (jako jsou Hodiny)", condition = PERMISSION)
        declares(AUDIO, "Historie zahrnuje zvuk, videa a sdílení obrazovky z Gemini Live", condition = OPTIONAL)
    },
    policy(
        "com.wbd.stream", "HBO Max",
        "https://www.wbdprivacy.com/policycenter/b2c/cs/",
        "2026-07-29"
    ) {
        reports(AD_TARGETING, "k cílení a poskytování marketingu a reklam ve službách předplatného s podporou reklam")
        reports(AD_SHARING, "WBD může informace sdílet s inzerenty, reklamními agenturami, reklamními sítěmi a platformami")
        reports(ACTIVITY, "Filmy, TV pořady a videa, která si prohlížíte (včetně titulu a žánru")
        declares(DEVICE_ID, "jedinečné identifikátory související s vaším zařízením, včetně IP adresy")
        declares(PRECISE_LOCATION, "přesná poloha pro omezené služby a/nebo nabídky pro konkrétní region", condition = OPTIONAL)
        declares(APPROXIMATE_LOCATION, "přibližná poloha (tj. informace odvozené z informací o zařízení")
        declares(SEARCH_HISTORY, "a hledání, které provedete")
        declares(IN_APP_ACTIVITY, "Filmy, TV pořady a videa, která si prohlížíte (včetně titulu a žánru")
    },
    policy(
        "de.komoot.android", "komoot",
        "https://www.komoot.com/cs-cz/privacy",
        "2026-12-02"
    ) {
        reports(AD_SHARING, "notifies Meta when someone who came from one of our Meta ads takes an action", CONSENT, namedRecipients = "Meta")
        reports(ACTIVITY, "we use data based on your use of komoot, your interactions with us")
        declares(
            PRECISE_LOCATION, "Only if you explicitly consent to share your precise location",
            setOf(SERVICE), condition = CONSENT
        )
        declares(
            APPROXIMATE_LOCATION, "we collect your IP address to determine your approximate location",
            setOf(SERVICE, ANALYTICS)
        )
        declares(DEVICE_ID, "Device IDs (e.g., IMEI, Android ID, or similar identifiers)", setOf(SERVICE, SECURITY))
        declares(
            HEALTH_FITNESS, "the komoot app can read the following health data on your device",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(
            IN_APP_ACTIVITY, "we use data based on your use of komoot, your interactions with us",
            setOf(MARKETING, PERSONALIZATION), setOf(SERVICE_PROVIDERS)
        )
    },
    policy(
        "com.lidl.eci.lidlplus", "Lidl Plus",
        "https://www.lidl.cz/static/assets/Prohlaseni_o_ochrane_osobnich_udaju_LidlPlus_duben_2026-2171000.pdf"
    ) {
        reports(AD_TARGETING, "K určení vašich zájmů používáme matematicko-statistické metody")
        reports(ACTIVITY, "a historii vašich nákupů a objednávek")
        declares(ADVERTISING_ID, "Reklamní identifikátory (iOS-IDFA, Android advertising ID nebo Huawei ID", setOf(ADVERTISING))
        declares(
            LOCATION, "zpracováváme na základě GPS a připojení k síti vaši polohu",
            setOf(PERSONALIZATION, MARKETING), condition = PERMISSION
        )
        declares(PURCHASE_HISTORY, "a historii vašich nákupů a objednávek")
    },
    policy(
        "com.linkedin.android", "LinkedIn",
        "https://www.linkedin.com/legal/privacy-policy",
        "2025-11-03"
    ) {
        reports(AD_TARGETING, "We serve you tailored ads both on and off our Services.")
        reports(AD_SHARING, "Advertising partners can associate personal data collected by the advertiser directly from you")
        reports(ACTIVITY, "We log usage data when you visit or otherwise use our Services")
        declares(DEVICE_ID, "with hashed IDs or device identifiers received from us", recipients = setOf(AD_PARTNERS))
        declares(
            PRECISE_LOCATION, "opt-in before we use GPS or other tools to identify your precise location",
            condition = CONSENT
        )
    },
    policy(
        "eu.livesport.FlashScore_com", "Livesport / Flashscore",
        "https://www.flashscore.com/privacy-policy/",
        "2025-05-15"
    ) {
        reports(ACTIVITY, "settings of favorite competitions and tournaments, teams and athletes")
        declares(DEVICE_ID, "Pseudonymized device identifiers and related data: automatically generated pseudonymized identifiers of your device")
    },
    policy(
        "com.google.android.apps.maps", "Mapy Google",
        "https://policies.google.com/privacy?hl=en-US",
        "2026-12-10"
    ) {
        declares(DEVICE_ID, "The information we collect includes unique identifiers, browser type and settings")
        declares(
            LOCATION, "Location information, such as may be determined by GPS, IP address, and other data",
            condition = PERMISSION
        )
    },
    policy(
        "com.microsoft.office.outlook", "Microsoft Outlook",
        "https://www.microsoft.com/en-us/privacy/privacystatement"
    ) {
        reports(AD_TARGETING, "We use other data for advertising on Microsoft and third-party properties.")
    },
    policy(
        "com.microsoft.teams", "Microsoft Teams",
        "https://www.microsoft.com/en-us/privacy/privacystatement"
    ) {
        reports(AD_TARGETING, "We use other data for advertising on Microsoft and third-party properties.")
        reports(ACTIVITY, "information about your communications when you use Microsoft Teams")
        declares(IN_APP_ACTIVITY, "the time and date and users that are part of the communication")
    },
    policy(
        "com.opera.browser", "Opera",
        "https://www.opera.com/legal/privacy",
        "2026-11-16"
    ) {
        reports(AD_TARGETING, "some of our Applications serve targeted ads. These ads are provided by our monetization partners", CONSENT)
        reports(BROWSING, "make a simple record of whether you have visited certain categories of websites", CONSENT)
        reports(ACTIVITY, "some information about the articles you read in the application’s native News Feed", CONSENT)
        declares(
            APPROXIMATE_LOCATION, "your general location (country or city) in order to enable our advertising partners to target",
            setOf(ADVERTISING), condition = CONSENT
        )
        declares(INSTALLATION_ID, "a random install ID is generated", setOf(ANALYTICS))
        declares(
            ADVERTISING_ID, "a randomly generated ID, advertising ID, and URLs of your requests",
            setOf(SERVICE, ANALYTICS), condition = OPTIONAL
        )
    },
    policy(
        "ai.perplexity.app.android", "Perplexity",
        "https://www.perplexity.ai/hub/legal/privacy-notice",
        "2026-10-23"
    ) {
        reports(AD_TARGETING, "third parties may use this data to serve ads tailored to your interests", CONSENT)
        reports(AD_SHARING, "We may share data with third parties to measure the performance of our advertising", CONSENT)
        reports(ACTIVITY, "other data related to your engagement with our services when you use our app")
        declares(
            APPROXIMATE_LOCATION, "collect your general location from the IP address from which you connect",
            setOf(SERVICE, PERSONALIZATION), setOf(GROUP_COMPANIES, SERVICE_PROVIDERS, AD_PARTNERS)
        )
        declares(DEVICE_ID, "in some instances, device and network identifiers", condition = OPTIONAL)
        declares(
            SEARCH_HISTORY, "this may include browsing history, search history, and information regarding an individual’s interaction",
            setOf(ADVERTISING), setOf(GROUP_COMPANIES, SERVICE_PROVIDERS, BUSINESS_PARTNERS, AD_PARTNERS)
        )
    },
    policy(
        "com.pinterest", "Pinterest",
        "https://policy.pinterest.com/en/privacy-policy",
        "2026-11-12"
    ) {
        reports(AD_TARGETING, "we show you personalized content and ads we think you’ll be interested in")
        reports(AD_SHARING, "We disclose information about the ads you see or interact with to our advertisers")
        reports(ACTIVITY, "which Pins you click on, terms you search for, boards you create")
        declares(DEVICE_ID, "operating system, network service provider, settings, and unique device identifiers")
        declares(
            PRECISE_LOCATION, "you can choose to share your precise location using your device settings",
            condition = PERMISSION
        )
        declares(APPROXIMATE_LOCATION, "We use your IP address to infer your approximate location")
    },
    policy(
        "com.nianticlabs.pokemongo", "Pokémon GO",
        "https://explore.scopely.com/privacy",
        "2026-11-25"
    ) {
        reports(AD_TARGETING, "including targeted ads only outside the United States")
        reports(ACTIVITY, "We also collect and use your in-game or in-app actions and achievements")
        declares(PRECISE_LOCATION, "We identify your location using a variety of technologies, including GPS", setOf(SERVICE))
        declares(
            LOCATION, "if you elect to turn on background location tracking for participating Services",
            setOf(SERVICE), condition = OPTIONAL
        )
        declares(DEVICE_ID, "including device identifiers, device OS, model, configuration, settings", setOf(SERVICE, SECURITY))
        declares(
            INSTALLED_APPS, "information about third-party applications or software installed on your device",
            setOf(SERVICE, SECURITY)
        )
        declares(
            ADDRESS_BOOK, "import your device’s address book contacts to find out which of your contacts",
            setOf(SERVICE), condition = OPTIONAL
        )
        declares(
            HEALTH_FITNESS, "your fitness activity data (such as Step Count, Calories Burned, and Distance Walked)",
            condition = OPTIONAL
        )
    },
    policy(
        "ch.protonmail.android", "Proton Mail",
        "https://proton.me/mail/privacy-policy",
        "2026-09-14"
    ) {
        excludes(AD_TARGETING, "User data is never used for advertising purposes.", R.string.policy_no_ad_use)
        reports(ACTIVITY, "We also have access to the following records of Account activity")
        declares(IN_APP_ACTIVITY, "number of messages sent, amount of storage space used, total number of messages")
        declares(
            MESSAGES, "from Proton Mail to external unencrypted email services, are scanned for spam and viruses",
            setOf(SECURITY)
        )
    },
    policy(
        "com.quora.android", "Quora",
        "https://www.quora.com/about/privacy",
        "2023-08-25"
    ) {
        reports(AD_TARGETING, "display interest-based, retargeted, contextual, and behavioral advertising to you in the Quora Platform", CONSENT)
        reports(BROWSING, "We also collect this information from third-party sites and services that have embedded our")
        reports(ACTIVITY, "your searches, page views, date and time of your visit")
        declares(ADVERTISING_ID, "unique advertising identifiers (including mobile device advertising identifiers)")
        declares(APPROXIMATE_LOCATION, "can infer general location from your IP address")
        declares(SEARCH_HISTORY, "your searches, page views, date and time of your visit")
        declares(
            ADDRESS_BOOK, "import your contacts to your Quora account to connect with your friends",
            setOf(SERVICE), condition = OPTIONAL
        )
    },
    policy(
        "com.roblox.client", "Roblox",
        "https://en.help.roblox.com/hc/en-us/articles/115004630823-Roblox-Privacy-and-Cookie-Policy",
        "2026-12-16"
    ) {
        reports(AD_TARGETING, "Users 18 years old and older will see personalized ads on Roblox (with consent", CONSENT)
        reports(AD_SHARING, "disclose information collected from or about you with third-party advertising companies")
        reports(ACTIVITY, "We keep user account history to solve any customer service issues")
        declares(
            LOCATION, "we may collect and track geolocation information so that we can offer",
            setOf(SERVICE, PERSONALIZATION, ADVERTISING), condition = CONSENT
        )
        declares(
            ADDRESS_BOOK, "automatically access and collect information in your address book from time to time",
            setOf(SERVICE), condition = OPTIONAL
        )
        declares(
            DEVICE_ID, "may give these third-party advertising companies identifiers from your device, such as an IP",
            setOf(MARKETING), setOf(AD_PARTNERS)
        )
        declares(
            ACCOUNT_ID, "may have access to your username, display name, user ID, game metrics",
            recipients = setOf(BUSINESS_PARTNERS)
        )
        declares(
            APPROXIMATE_LOCATION, "We provide creators with the regional location of players to determine their player base",
            setOf(ANALYTICS), setOf(BUSINESS_PARTNERS)
        )
    },
    policy(
        "org.thoughtcrime.securesms", "Signal",
        "https://signal.org/legal/",
        "2018-05-25"
    ) {
        declares(CONTACT_DETAILS, "You register a phone number when you create a Signal account.", setOf(SERVICE))
        declares(
            ADDRESS_BOOK, "Information from the contacts on your device may be cryptographically hashed and transmitted",
            setOf(SERVICE), condition = OPTIONAL
        )
        declares(
            CONTACT_DETAILS, "send a verification code to your phone number when you register for our Services",
            setOf(SERVICE), setOf(SERVICE_PROVIDERS)
        )
    },
    policy(
        "com.snapchat.android", "Snapchat",
        "https://values.snap.com/privacy/privacy-policy",
        "2026-09-21"
    ) {
        reports(AD_TARGETING, "využíváme vaše zájmy a preference, abychom personalizovali, cílili a měřili reklamy")
        reports(ACTIVITY, "časy přístupu, zobrazené stránky, IP adresy a jedinečné identifikátory")
        declares(ADVERTISING_ID, "reklamní identifikátory, nainstalované aplikace, typ prohlížeče")
        declares(INSTALLED_APPS, "reklamní identifikátory, nainstalované aplikace, typ prohlížeče")
        declares(
            PRECISE_LOCATION, "přesné informace o poloze (přesná poloha prostřednictvím metod, jako je signál GPS)",
            condition = PERMISSION
        )
        declares(
            ADDRESS_BOOK, "informace o telefonním seznamu v zařízení (kontakty a související informace)",
            condition = PERMISSION
        )
        declares(
            DEVICE_ID, "jako jsou informace o zařízení a používání, sdílíme s partnery z oboru",
            setOf(SECURITY), setOf(BUSINESS_PARTNERS)
        )
    },
    policy(
        "com.soundcloud.android", "SoundCloud",
        "https://soundcloud.com/pages/privacy",
        "2026-08-17"
    ) {
        reports(AD_TARGETING, "provide personalized content and advertising, consistently across all of your devices", CONSENT)
        reports(AD_SHARING, "We may also share cookie data and device identifiers with our partners for data", CONSENT)
        reports(ACTIVITY, "Materials you have recently viewed, searched, or listened to")
        declares(
            ADVERTISING_ID, "We collect your Google Android’s Advertising ID",
            setOf(ADVERTISING, ANALYTICS), condition = CONSENT
        )
        declares(
            DEVICE_ID, "We may also share cookie data and device identifiers with our partners for data",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(
            APPROXIMATE_LOCATION, "we may collect personal data about your general location",
            setOf(SERVICE, PERSONALIZATION, ADVERTISING), condition = CONSENT
        )
        declares(
            INSTALLED_APPS, "mobile device and advertising identifiers, apps installed, browser type",
            setOf(PERSONALIZATION, ADVERTISING), condition = CONSENT
        )
        declares(CONTACT_DETAILS, "we may share your email address (in hashed form", setOf(ADVERTISING), setOf(AD_PARTNERS))
        declares(IN_APP_ACTIVITY, "by listening, liking or creating playlists", setOf(ADVERTISING))
    },
    policy(
        "com.strava", "Strava",
        "https://www.strava.com/legal/privacy",
        "2026-01-01"
    ) {
        reports(AD_SHARING, "Informace můžeme také sdělovat marketingovým partnerům nebo reklamním sítím třetích stran")
        reports(ACTIVITY, "informace o aktivitách, které zaznamenáváte nebo nahráváte na platformě Strava")
        declares(
            PRECISE_LOCATION, "udělit oprávnění ke sledování přesné polohy tohoto zařízení",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(
            HEALTH_FITNESS, "údaje o zdravotním stavu, jako je tepová frekvence, pokud se je rozhodnete poskytnout",
            condition = OPTIONAL
        )
    },
    policy(
        "com.einnovation.temu", "Temu",
        "https://www.temu.com/privacy-and-cookie-policy.html",
        "2026-05-21"
    ) {
        reports(AD_TARGETING, "zpracováváme vaše Osobní údaje za účelem zájmově orientované reklamy mimo naši platformu", CONSENT)
        reports(AD_SHARING, "naši poskytovatelé služeb a naši reklamní partneři třetích stran zpracováváme vaše Osobní údaje", CONSENT)
        reports(ACTIVITY, "dalších interakcí se Službou (např. historie prohlížení, vyhledávání a nákupů)")
        declares(ADVERTISING_ID, "jedinečné identifikátory (včetně identifikátorů používaných pro reklamní účely")
        declares(
            PURCHASE_HISTORY, "obecné informace o poloze, informace o nákupech a informace o využívání služeb",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(
            APPROXIMATE_LOCATION, "obecné informace o poloze, informace o nákupech a informace o využívání služeb",
            setOf(ADVERTISING), setOf(AD_PARTNERS), condition = CONSENT
        )
    },
    policy(
        "ch.threema.app", "Threema",
        "https://threema.com/en/privacy_policy/private/extended"
    ) {
        declares(
            ADDRESS_BOOK, "hash values of telephone numbers and/or email addresses in the contact list of their",
            setOf(SERVICE), condition = OPTIONAL
        )
        declares(
            CONTACT_DETAILS, "a User may voluntarily enter their telephone number and/or email address",
            setOf(SERVICE), setOf(SERVICE_PROVIDERS), condition = OPTIONAL
        )
        declares(INSTALLATION_ID, "Google push token (Android)", setOf(SERVICE))
        declares(PURCHASE_HISTORY, "a pseudonymized digital purchase receipt from the app store", setOf(SERVICE))
    },
    policy(
        "com.tumblr", "Tumblr",
        "https://www.tumblr.com/privacy/en",
        "2026-10-20"
    ) {
        reports(AD_TARGETING, "providing users with targeted advertising")
        reports(AD_SHARING, "we may share some of your information with advertising partners")
        reports(ACTIVITY, "We collect information about how people use the Services")
        declares(DEVICE_ID, "assign your mobile device a unique identifier", setOf(PERSONALIZATION, ADVERTISING, SECURITY))
        declares(APPROXIMATE_LOCATION, "converting your IP Address into a rough geolocation", setOf(SERVICE, PERSONALIZATION))
        declares(
            LOCATION, "use your geolocation information from your mobile device to geotag a post",
            setOf(SERVICE), condition = OPTIONAL
        )
        declares(
            ADDRESS_BOOK, "send us your mobile phone contact information through our mobile applications",
            setOf(SERVICE), condition = OPTIONAL
        )
        declares(
            IN_APP_ACTIVITY, "We use information about native actions to improve the Services",
            setOf(SERVICE, PERSONALIZATION, ADVERTISING)
        )
    },
    policy(
        "tv.twitch.android.app", "Twitch",
        "https://legal.twitch.com/en/legal/privacy-notice/"
    ) {
        reports(AD_TARGETING, "provide customized advertisements, content, and information")
        reports(AD_SHARING, "data such as cookie and mobile ad identifiers in order to engage in advertising")
        reports(ACTIVITY, "information about your interaction with Twitch Services")
        declares(
            ADVERTISING_ID, "data such as cookie and mobile ad identifiers in order to engage in advertising",
            setOf(ADVERTISING), setOf(AD_PARTNERS)
        )
        declares(ACCOUNT_ID, "a unique user ID, device and browser types and identifiers", setOf(SERVICE, ADVERTISING, ANALYTICS))
        declares(
            CONTACT_DETAILS, "we may share information such as your email address or resettable device identifier",
            setOf(ADVERTISING), setOf(AD_PARTNERS)
        )
        declares(
            IN_APP_ACTIVITY, "We may also send information about the content you watch or your activities",
            recipients = setOf(BUSINESS_PARTNERS), condition = OPTIONAL
        )
    },
    policy(
        "com.ubercab", "Uber",
        "https://www.uber.com/global/en/privacy-notice-riders-order-recipients/",
        "2026-12-04"
    ) {
        reports(AD_TARGETING, "Displaying ads that are targeted based on data about your current trip")
        reports(AD_SHARING, "This may involve sharing data with ad partners")
        reports(ACTIVITY, "In-app/Uber website navigation and browsing history, including search history")
        declares(
            PRECISE_LOCATION, "we will collect your precise location from the time you request a ride",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(
            ADVERTISING_ID, "(e.g., mobile advertising ID, hashed email, name) and grouped based on inferred interests",
            setOf(ADVERTISING, MARKETING), setOf(AD_PARTNERS)
        )
        declares(
            CONTACT_DETAILS, "we share audience lists with ad and marketing publishers",
            setOf(ADVERTISING, MARKETING), setOf(AD_PARTNERS)
        )
        declares(SEARCH_HISTORY, "In-app/Uber website navigation and browsing history, including search history")
    },
    policy(
        "com.viber.voip", "Viber",
        "https://www.viber.com/en/terms/viber-privacy-policy/",
        "2026-09-23"
    ) {
        reports(AD_TARGETING, "including personalized advertisements provided by third party advertisers, in our App and Services")
        reports(AD_SHARING, "other third parties such as our advertising partners")
        reports(ACTIVITY, "relating to your usage of Services, such as connection status")
        declares(ADVERTISING_ID, "advertising related identifiers, MAC identifiers")
        declares(
            CONTACT_DETAILS, "we might share your email address or device identifiers with our trusted marketing vendors",
            setOf(MARKETING), setOf(SERVICE_PROVIDERS)
        )
        declares(
            PRECISE_LOCATION, "use your GPS location data for the purpose of providing you with location-based marketing offers",
            setOf(MARKETING), condition = PERMISSION
        )
        declares(
            ADDRESS_BOOK, "Your phone address book, meaning, the names, the phone numbers and the favorites list",
            setOf(SERVICE), condition = PERMISSION
        )
    },
    policy(
        "fr.vinted", "Vinted",
        "https://www.vinted.cz/privacy-policy",
        "2026-02-25"
    ) {
        reports(AD_TARGETING, "použijeme tvé údaje k tomu, abychom ti zobrazovali personalizované reklamy", CONSENT)
        reports(AD_SHARING, "Našim reklamním partnerům také umožňujeme shromažďovat", CONSENT)
        reports(ACTIVITY, "navštívené stránky, historie vyhledávání, cesta uživatele a použité funkce")
        declares(APPROXIMATE_LOCATION, "tvá přibližná poloha na základě tvé IP adresy")
        declares(DEVICE_ID, "jakékoli jedinečné identifikátory zařízení")
        declares(SEARCH_HISTORY, "navštívené stránky, historie vyhledávání, cesta uživatele a použité funkce")
        declares(PURCHASE_HISTORY, "historie nákupů a plateb, dary, záznamy o objednávkách")
    },
    policy(
        "com.waze", "Waze",
        "https://support.google.com/waze/answer/12075406"
    ) {
        reports(AD_TARGETING, "Poskytování personalizovaných služeb včetně obsahu a reklam")
        reports(ACTIVITY, "Výrazy a místa, která jste vyhledávali.")
        declares(
            PRECISE_LOCATION, "Informace o poloze a trase shromažďujeme například ve formě dat ze systému GPS",
            setOf(SERVICE)
        )
        declares(
            APPROXIMATE_LOCATION, "viditelné ostatním uživatelům, přičemž k nim bude přiřazeno obecné uživatelské jméno",
            setOf(SERVICE), setOf(OTHER_USERS)
        )
        declares(DEVICE_ID, "typ zařízení, jedinečné identifikátory, typ a verzi operačního systému")
        declares(SEARCH_HISTORY, "historii vyhledávacích dotazů používáme k poskytování navigačních služeb", setOf(SERVICE))
    },
    policy(
        "com.windyty.android", "Windy.com",
        "https://account.windy.com/agreements/windy-privacy-policy"
    ) {
        reports(ACTIVITY, "Your activities on the Services")
        declares(
            PRECISE_LOCATION, "we need to collect and use information on your current location (through the GPS module",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(APPROXIMATE_LOCATION, "geographically approximated according to your current IP address", setOf(SERVICE))
        declares(
            SEARCH_HISTORY, "Your Favorites, Search History and Settings on our servers.",
            setOf(SERVICE, ANALYTICS), condition = OPTIONAL
        )
        declares(
            IN_APP_ACTIVITY, "We also collect statistical and measurement data through automated means from Google Analytics",
            setOf(ANALYTICS), setOf(ANALYTICS_PROVIDERS), namedRecipients = "Google Analytics"
        )
    },
    policy(
        "com.wolt.android", "Wolt",
        "https://explore.wolt.com/en/cze/privacy"
    ) {
        reports(ACTIVITY, "usage patterns, which features you use, advertisement")
        reports(AD_SHARING, "Facebook Pixel Meta Advertising/ conversion tracking", namedRecipients = "Meta (Facebook Pixel)")
        declares(ADVERTISING_ID, "Identifiers provided by your device or third parties for application vendors or advertisers")
        declares(LOCATION, "location data (if you consent to the processing of your location data)", condition = CONSENT)
        declares(PURCHASE_HISTORY, "items purchased, special instructions, date and time of order")
        declares(
            IN_APP_ACTIVITY, "use pseudonymized identifiers to track and predict your app and service usage and preferences",
            setOf(ANALYTICS)
        )
    },
    policy(
        "com.twitter.android", "X",
        "https://x.com/en/privacy",
        "2026-01-15"
    ) {
        reports(AD_TARGETING, "which helps make ads on X more relevant to you")
        reports(ACTIVITY, "We collect information about your activity on X")
        declares(ADVERTISING_ID, "device and advertising ID, operating system, carrier, language, memory, apps installed")
        declares(INSTALLED_APPS, "device and advertising ID, operating system, carrier, language, memory, apps installed")
        declares(APPROXIMATE_LOCATION, "including showing you relevant ads", setOf(SERVICE, ADVERTISING))
        declares(
            PRECISE_LOCATION, "share your current precise location or places where you’ve previously used X",
            condition = OPTIONAL
        )
        declares(
            ADDRESS_BOOK, "upload your address book to X to help find people you may know",
            setOf(SERVICE), condition = OPTIONAL
        )
    },
    policy(
        "com.google.android.youtube", "YouTube",
        "https://policies.google.com/privacy?hl=en-US",
        "2026-12-10"
    ) {
        declares(DEVICE_ID, "The information we collect includes unique identifiers, browser type and settings")
        declares(
            LOCATION, "Location information, such as may be determined by GPS, IP address, and other data",
            condition = PERMISSION
        )
    },
    policy(
        "de.zalando.mobile", "Zalando",
        "https://en.zalando.de/zalando-privacy-policy/"
    ) {
        reports(AD_TARGETING, "We and our advertising partners use your data for personalised advertising presented to you")
        reports(AD_SHARING, "enables our advertising partners to collect your device and access data in order to", CONSENT)
        reports(ACTIVITY, "shopping data, search histories, interests data and demographic profile data")
        declares(
            ADVERTISING_ID, "unambiguous device ID numbers (e.g. Google advertising ID, Apple Ad ID)",
            setOf(ADVERTISING, PERSONALIZATION), setOf(AD_PARTNERS), condition = CONSENT
        )
        declares(
            LOCATION, "If you allow a Zalando app to access your device’s location services, your location",
            setOf(SERVICE), condition = PERMISSION
        )
        declares(
            SEARCH_HISTORY, "shopping data, search histories, interests data and demographic profile data",
            setOf(ADVERTISING)
        )
        declares(
            PURCHASE_HISTORY, "we also use profile data, interest data and shopping data to personalise your shopping",
            setOf(PERSONALIZATION)
        )
        declares(
            PHOTOS_VIDEOS, "The relevant app will only access the camera if you use the relevant function",
            setOf(SERVICE), condition = PERMISSION
        )
    },
    policy(
        "us.zoom.videomeetings", "Zoom",
        "https://www.zoom.com/en/trust/privacy/privacy-statement/",
        "2026-12-07"
    ) {
        reports(ACTIVITY, "Information about how people and their devices interact with Zoom products and services")
        declares(DEVICE_ID, "OS version, hard disk ID, PC name, MAC address, IP address")
    }
)
