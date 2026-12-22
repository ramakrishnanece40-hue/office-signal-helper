package com.officesignal.helper.util

object LocalizationHelper {
    var isTamil: Boolean = false

    fun appTitle(): String = if (isTamil) "ஆபீஸ் சிக்னல் உதவியாளர்" else "Office Signal Helper"
    fun appSubtitle(): String =
        if (isTamil) "நெட்வொர்க் கண்காணிப்பு & டெட்-ஸோன் மேப்" else "Network Monitor & Dead-Zone Mapper"

    fun toggleLabel(): String = if (isTamil) "English" else "தமிழ்"

    fun navSignal(): String = if (isTamil) "சிக்னல்" else "Live Signal"
    fun navSpeed(): String = if (isTamil) "வேகம்" else "Speed & Ping"
    fun navMapper(): String = if (isTamil) "ஆபீஸ் மேப்" else "Office Map"
    fun navFix(): String = if (isTamil) "தீர்வுகள்" else "Fix Guide"

    fun permInfo(): String = if (isTamil) {
        "துல்லியமான Cell Tower dBm மற்றும் Wi-Fi பெயர் (SSID) காண Location & Phone அனுமதி தேவை."
    } else {
        "Grant Location & Phone permission to read exact Cell Tower dBm, Cell ID, and Wi-Fi SSID."
    }

    fun grantPermBtn(): String = if (isTamil) "அனுமதி கொடு" else "Grant Permissions"
    fun cellHeader(): String = if (isTamil) "மொபைல் நெட்வொர்க் (CELLULAR)" else "MOBILE CELLULAR SIGNAL"
    fun chartLabel(): String =
        if (isTamil) "நேரடி சிக்னல் வரைபடம் (-50 நல்லது  |  -115 மிக பலவீனம்)"
        else "Live dBm History (-50 Strong  |  -115 Dead Zone)"

    fun wifiHeader(): String = if (isTamil) "ஆபீஸ் WI-FI & அழைப்பு நிலை" else "OFFICE WI-FI & CALLING STATUS"
    fun logHeader(): String = if (isTamil) "நெட்வொர்க் மாற்றப் பதிவு" else "CONNECTION EVENT LOG"
    fun refreshBtn(): String = if (isTamil) "புதுப்பி" else "Refresh"

    fun honestNote(): String = if (isTamil) {
        "உண்மைத் தகவல்: எந்த Software App-ஆலும் நேரடியாக Mobile Tower Radio Signal-ஐ boost செய்ய முடியாது. இந்த App உங்கள் Office-இல் எங்கே Signal நன்றாக உள்ளது என்பதைக் கண்டறியவும், Wi-Fi Calling / 4G-க்கு மாறவும், IT Team-க்கு Dead Zone Report அனுப்பவும் உதவும்."
    } else {
        "Honest Note: No software app can physically amplify mobile tower RF waves. Use this tool to find the strongest signal spot in your office, enable Wi-Fi Calling, test real speed/jitter, and send an exact dead-zone report to IT."
    }

    fun qualityLabel(dbm: Int?): String {
        if (dbm == null) return if (isTamil) "தகவல் இல்லை" else "Unavailable"
        return when {
            dbm >= -80 -> if (isTamil) "மிக நன்று" else "Excellent"
            dbm >= -95 -> if (isTamil) "நன்று" else "Good"
            dbm >= -105 -> if (isTamil) "சராசரி" else "Fair"
            dbm >= -115 -> if (isTamil) "பலவீனம்" else "Weak"
            else -> if (isTamil) "டெட் ஸோன்" else "Dead Zone"
        }
    }

    fun speedTitle(): String = if (isTamil) "நெட்வொர்க் வேகம் & பிங் சோதனை" else "Real Speed, Ping & Jitter Test"
    fun speedSubtitle(): String = if (isTamil) {
        "கால் டிராப் மற்றும் வீடியோ மீட்டிங் தரம் அறிய Ping, Jitter மற்றும் Download வேகத்தைச் சோதிக்கவும்."
    } else {
        "Measures real DNS latency, TCP ping/jitter, and HTTPS download speed on your active connection."
    }

    fun runSpeedBtn(running: Boolean): String = when {
        running && isTamil -> "சோதனை நடக்கிறது..."
        running -> "Testing..."
        isTamil -> "வேக சோதனையைத் தொடங்கு"
        else -> "Run Diagnostics Test"
    }

    fun resultHeader(): String = if (isTamil) "சோதனை முடிவுகள்" else "DIAGNOSTIC RESULTS"

    fun mapperTitle(): String = if (isTamil) "ஆபீஸ் சிக்னல் மேப்பர்" else "Office Dead-Zone Mapper"
    fun mapperSubtitle(): String = if (isTamil) {
        "ஆபீஸின் ஒவ்வொரு இடத்திலும் சிக்னலைப் பதிவு செய்து IT Team-க்கு Report அனுப்புங்கள்."
    } else {
        "Walk around your office, log signal & ping at each spot, and share the ranked report with IT."
    }

    fun spotHint(): String = if (isTamil) "இடத்தின் பெயர் (எ.கா. என் இருக்கை)" else "Spot name (e.g. Window Desk)"
    fun captureSpotBtn(): String = if (isTamil) "அளவீடு சேமி" else "Measure & Save"
    fun shareReportBtn(): String = if (isTamil) "IT Report பகிர்" else "Share IT Report"
    fun spotsHeader(): String = if (isTamil) "பதிவு செய்த இடங்கள் (சிறந்தது முதல்)" else "MAPPED SPOTS (BEST TO WORST)"
    fun clearSpotsBtn(): String = if (isTamil) "அழி" else "Clear All"
    fun emptySpots(): String = if (isTamil) {
        "இன்னும் எந்த இடமும் சேமிக்கப்படவில்லை. மேலே ஒரு இடத்தைத் தேர்ந்தெடுத்து 'அளவீடு சேமி' அழுத்தவும்."
    } else {
        "No office spots saved yet. Pick a zone above and tap 'Measure & Save' while standing there."
    }

    fun presetSpots(): List<String> = if (isTamil) {
        listOf("என் இருக்கை", "ஜன்னல் ஓரம்", "மீட்டிங் ரூம்", "வரவேற்பறை", "கேன்டீன்", "பேஸ்மென்ட்")
    } else {
        listOf("My Desk", "Window Side", "Meeting Room", "Reception", "Cafeteria", "Basement")
    }

    fun shortcutsHeader(): String = if (isTamil) "விரைவு நெட்வொர்க் Settings" else "Quick Android Network Shortcuts"
    fun shortcutsSub(): String = if (isTamil) {
        "போலி Boost பட்டன்களுக்குப் பதிலாக உண்மையான Phone Network Settings-ஐ நேரடியாகத் திறக்கும்."
    } else {
        "Opens real Android system settings directly — no fake boost animations."
    }

    fun btnWifiCalling(): String = if (isTamil) "1. Wi-Fi Calling (VoWiFi) ON செய்" else "1. Open Wi-Fi Calling Settings"
    fun btnNetworkMode(): String = if (isTamil) "2. 5G → 4G (LTE) நெட்வொர்க் மாற்று" else "2. Preferred Network (Switch 5G ↔ 4G)"
    fun btnAirplaneMode(): String = if (isTamil) "3. Airplane Mode (5 நொடி Refresh)" else "3. Airplane Mode (5s Tower Reset)"
    fun btnWifiSettings(): String = if (isTamil) "4. Office Wi-Fi Settings திற" else "4. Open Office Wi-Fi Settings"

    fun guideHeader(): String = if (isTamil) "ஆபீஸ் சிக்னல் சிக்கலுக்கான உண்மையான தீர்வுகள்" else "Step-by-Step Office Signal Fixes"
    fun guideBody(): String = if (isTamil) {
        """
        1. Wi-Fi Calling (VoWiFi) - மிகச் சிறந்த தீர்வு:
        • ஆபீஸ் Wi-Fi இணைத்த பிறகு, மேலே உள்ள 'Wi-Fi Calling' பட்டனை அழுத்தி ON செய்யுங்கள்.
        • Jio, Airtel, Vi ஆகியவற்றில் Mobile Signal 0-ஆக இருந்தாலும் Wi-Fi வழியாக Call & SMS தெளிவாக வேலை செய்யும்.

        2. 5G-க்கு பதில் 4G (LTE) பயன்படுத்தவும்:
        • Office உள்ளே 5G பலவீனமாக இருந்தால் Phone அடிக்கடி 5G/4G மாறி Call Cut ஆகும்.
        • Preferred Network Type-இல் '4G / LTE' தேர்வு செய்தால் சிக்னல் நிலையாக இருக்கும்.

        3. Tower Re-Registration (Airplane Mode):
        • Airplane Mode-ஐ 5 வினாடிகள் ON செய்து OFF செய்தால் அருகிலுள்ள சிறந்த Tower-உடன் Phone இணையும்.

        4. IT Team மூலம் நிரந்தரத் தீர்வு:
        • 'ஆபீஸ் மேப்' டேப்பில் 4-5 இடங்களைச் சேமித்து 'IT Report பகிர்' மூலம் IT Team-க்கு அனுப்புங்கள்.
        • அவர்கள் Outdoor Antenna + Indoor Signal Repeater அல்லது Airtel/Jio Small Cell பொருத்த முடியும்.
        """.trimIndent()
    } else {
        """
        1. Enable Wi-Fi Calling (VoWiFi) — Best Fix:
        • Connect to Office Wi-Fi, tap 'Open Wi-Fi Calling Settings' above, and turn it ON.
        • Works on Jio, Airtel, and Vi so calls & SMS route clearly over Wi-Fi even with 0 cellular bars.

        2. Switch from 5G to 4G (LTE) Indoors:
        • Weak indoor 5G causes constant 5G ↔ 4G handoffs and dropped calls.
        • Set Preferred Network Type to 4G/LTE for much steadier voice and data.

        3. Force Tower Re-Registration:
        • Toggle Airplane Mode ON for 5 seconds, then OFF to make your modem scan and attach to the strongest nearby cell tower.

        4. Request Permanent Hardware Coverage from IT:
        • Log 4–5 office spots in the 'Office Map' tab and tap 'Share IT Report'.
        • IT can use your dead-zone evidence to install a carrier-approved Indoor Small Cell or RF Repeater.
        """.trimIndent()
    }
}
