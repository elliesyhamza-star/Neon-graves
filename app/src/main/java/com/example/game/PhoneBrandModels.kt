package com.example.game

enum class PhoneEcosystem(
    val osName: String,
    val ecosystemTag: String
) {
    PEAR_OS("PearOS 18", "FruitTech / PearMobile"),
    ROBO_OS("RoboOS 15", "Phandroid / Droidify / RoboCell")
}

data class ParodyPhoneBrand(
    val id: String,
    val modelName: String,
    val companyName: String,
    val ecosystem: PhoneEcosystem,
    val tagline: String,
    val isFavorite: Boolean = false,
    val accentHex: Long,
    val secondaryHex: Long,
    val frameHex: Long
)

data class PhoneMessageThread(
    val id: String,
    val sender: String,
    val handle: String,
    val timeLabel: String,
    val preview: String,
    val unread: Boolean = false
)

data class PhoneFeedArticle(
    val id: String,
    val source: String,
    val headline: String,
    val summary: String,
    val accentHex: Long
)

object PhoneBrandCatalog {
    val allDevices: List<ParodyPhoneBrand> = listOf(
        // Featured Favorite Pair
        ParodyPhoneBrand(
            id = "PEAR_PHONE_16",
            modelName = "PearPhone 16 Pro",
            companyName = "PearMobile / FruitTech",
            ecosystem = PhoneEcosystem.PEAR_OS,
            tagline = "Same glass, new camera bump. Titanium grit.",
            isFavorite = true,
            accentHex = 0xFF4CA8FF,
            secondaryHex = 0xFF2B6CB0,
            frameHex = 0xFF232730
        ),
        ParodyPhoneBrand(
            id = "ROBO_DROID_ULTRA",
            modelName = "RoboDroid Ultra",
            companyName = "RoboCell / Phandroid / Droidify",
            ecosystem = PhoneEcosystem.ROBO_OS,
            tagline = "Open-boot kernel. Zero walled gardens.",
            isFavorite = true,
            accentHex = 0xFF53C972,
            secondaryHex = 0xFF2E7D4A,
            frameHex = 0xFF171E19
        ),
        // Apple / iPhone Parody Lineup
        ParodyPhoneBrand(
            id = "IFONE_AIR",
            modelName = "iFone Air",
            companyName = "FruitTech Corp",
            ecosystem = PhoneEcosystem.PEAR_OS,
            tagline = "Charger & ear-dongle sold separately.",
            accentHex = 0xFF7BB8FF,
            secondaryHex = 0xFF3E72B8,
            frameHex = 0xFF262A34
        ),
        ParodyPhoneBrand(
            id = "IPONE_MINI",
            modelName = "iPone Classic",
            companyName = "PearMobile",
            ecosystem = PhoneEcosystem.PEAR_OS,
            tagline = "Guaranteed to slow down right before launch day.",
            accentHex = 0xFF9AC5F4,
            secondaryHex = 0xFF4E6F9E,
            frameHex = 0xFF20252E
        ),
        ParodyPhoneBrand(
            id = "FRUIT_X",
            modelName = "FruitX",
            companyName = "FruitTech Corp",
            ecosystem = PhoneEcosystem.PEAR_OS,
            tagline = "Organic orchard-grade silicon.",
            accentHex = 0xFFE5A93B,
            secondaryHex = 0xFF9E6F1E,
            frameHex = 0xFF28241E
        ),
        ParodyPhoneBrand(
            id = "ILUXURY_GOLD",
            modelName = "iLuxury 24K",
            companyName = "FruitTech Prestige",
            ecosystem = PhoneEcosystem.PEAR_OS,
            tagline = "For executives in Vinewood & Aethelgard Spire.",
            accentHex = 0xFFF4C55E,
            secondaryHex = 0xFFB8882A,
            frameHex = 0xFF2C261B
        ),
        ParodyPhoneBrand(
            id = "IBITE_PRO",
            modelName = "iBite Studio",
            companyName = "PearMobile",
            ecosystem = PhoneEcosystem.PEAR_OS,
            tagline = "One missing corner, triple the street price.",
            accentHex = 0xFF5DC9FF,
            secondaryHex = 0xFF2E86B5,
            frameHex = 0xFF1F2730
        ),
        // Android Parody Lineup
        ParodyPhoneBrand(
            id = "ROBOID_Z",
            modelName = "Roboid Z-Fold",
            companyName = "RoboCell Telecom",
            ecosystem = PhoneEcosystem.ROBO_OS,
            tagline = "Creases only twice a week.",
            accentHex = 0xFF4CD97B,
            secondaryHex = 0xFF228C47,
            frameHex = 0xFF161D19
        ),
        ParodyPhoneBrand(
            id = "ANDROYD_ONE",
            modelName = "Androyd One",
            companyName = "Phandroid Labs",
            ecosystem = PhoneEcosystem.ROBO_OS,
            tagline = "112 toggles, 40 background daemons.",
            accentHex = 0xFF66E085,
            secondaryHex = 0xFF2F8A49,
            frameHex = 0xFF18201B
        ),
        ParodyPhoneBrand(
            id = "BUGDROID_DEV",
            modelName = "Bugdroid Dev",
            companyName = "Droidify Systems",
            ecosystem = PhoneEcosystem.ROBO_OS,
            tagline = "Unlocked bootloader straight from Chrome Docks.",
            accentHex = 0xFFA6E22E,
            secondaryHex = 0xFF608C14,
            frameHex = 0xFF1B1F15
        ),
        ParodyPhoneBrand(
            id = "ROBOPHONE_5G",
            modelName = "RoboPhone 5G",
            companyName = "RoboCell Telecom",
            ecosystem = PhoneEcosystem.ROBO_OS,
            tagline = "6,500mAh brick for long skyway pursuits.",
            accentHex = 0xFF38D399,
            secondaryHex = 0xFF1A7A56,
            frameHex = 0xFF141D1B
        ),
        ParodyPhoneBrand(
            id = "DROIDX_EDGE",
            modelName = "DroidX Edge",
            companyName = "Droidify Systems",
            ecosystem = PhoneEcosystem.ROBO_OS,
            tagline = "Curved glass, razor chassis, tactical telemetry.",
            accentHex = 0xFF2ED573,
            secondaryHex = 0xFF1B8246,
            frameHex = 0xFF171E1B
        ),
        ParodyPhoneBrand(
            id = "BOTBERRY_KEY",
            modelName = "BotBerry Slider",
            companyName = "Phandroid Labs",
            ecosystem = PhoneEcosystem.ROBO_OS,
            tagline = "Physical clicky keyboard for cartel couriers.",
            accentHex = 0xFF7BED9F,
            secondaryHex = 0xFF2C9C57,
            frameHex = 0xFF1B2023
        ),
        ParodyPhoneBrand(
            id = "ANDROMAX_GT",
            modelName = "AndroMax GT",
            companyName = "RoboCell Telecom",
            ecosystem = PhoneEcosystem.ROBO_OS,
            tagline = "Vapor-cooled overclocked mobile rig.",
            accentHex = 0xFF55E6C1,
            secondaryHex = 0xFF238A72,
            frameHex = 0xFF141E1D
        ),
        ParodyPhoneBrand(
            id = "ROBOTECH_CORE",
            modelName = "RoboTech Core",
            companyName = "Phandroid Labs",
            ecosystem = PhoneEcosystem.ROBO_OS,
            tagline = "Industrial titanium slate with EMP shielding.",
            accentHex = 0xFF70A1FF,
            secondaryHex = 0xFF3762B8,
            frameHex = 0xFF171B24
        ),
        ParodyPhoneBrand(
            id = "GREENDROID_LITE",
            modelName = "GreenDroid Neo",
            companyName = "Droidify Systems",
            ecosystem = PhoneEcosystem.ROBO_OS,
            tagline = "Zero bloatware. Pure street utility.",
            accentHex = 0xFF26DE81,
            secondaryHex = 0xFF15874D,
            frameHex = 0xFF151E18
        ),
        ParodyPhoneBrand(
            id = "DRIOD_RETRO",
            modelName = "Driod X2",
            companyName = "RoboCell Telecom",
            ecosystem = PhoneEcosystem.ROBO_OS,
            tagline = "Burner-grade encryption for the Undercity.",
            accentHex = 0xFFFF9F43,
            secondaryHex = 0xFFA6601A,
            frameHex = 0xFF211C16
        )
    )

    fun byId(id: String): ParodyPhoneBrand =
        allDevices.firstOrNull { it.id == id } ?: allDevices.first()

    val sampleMessages: List<PhoneMessageThread> = listOf(
        PhoneMessageThread(
            id = "msg_kaelen",
            sender = "Kaelen 'Viper' Vance",
            handle = "Chrome Vipers",
            timeLabel = "19:38",
            preview = "PearMobile billboards went dark over Neon Plaza. Keep your head on a swivel, Vex.",
            unread = true
        ),
        PhoneMessageThread(
            id = "msg_nyx",
            sender = "0xNYX",
            handle = "Ghost Protocol",
            timeLabel = "18:54",
            preview = "Uploaded NCPD heat scrubber keys to your Contacts tab. Call me if drones swarm you.",
            unread = true
        ),
        PhoneMessageThread(
            id = "msg_fruittech",
            sender = "PearMobile Care",
            handle = "FruitTech Alert",
            timeLabel = "17:12",
            preview = "Your PearPhone 16 Pro warranty expired 4 minutes after leaving the store. Upgrade to iLuxury?",
            unread = false
        ),
        PhoneMessageThread(
            id = "msg_robocell",
            sender = "RoboCell Network",
            handle = "Droidify 5G",
            timeLabel = "15:40",
            preview = "RoboDroid Ultra system patch v15.4 ready: +12% battery while evading interceptors.",
            unread = false
        )
    )

    val eyefindArticles: List<PhoneFeedArticle> = listOf(
        PhoneFeedArticle(
            id = "art_1",
            source = "EYEFIND TECH",
            headline = "FruitTech vs Phandroid: Billion-Dollar Glass Rectangle War",
            summary = "PearMobile claims PearPhone 16 Pro's brushed titanium bezel is 'courageous'; RoboCell counters with the 8-screen Roboid Z.",
            accentHex = 0xFF4CA8FF
        ),
        PhoneFeedArticle(
            id = "art_2",
            source = "BLEETER WIRE",
            headline = "@iLuxuryUser420: Just bought iBite Studio & a $900 MagClip!",
            summary = "Replies flooded by @BugdroidDev users mocking FruitX dongles while flexing custom GreenDroid ROMs.",
            accentHex = 0xFF53C972
        ),
        PhoneFeedArticle(
            id = "art_3",
            source = "BAWSAQ TICKER",
            headline = "FRUT +2.4%  |  ROBO +3.1%  |  AETH -1.8%",
            summary = "Motorhead Hovercar exports surge across Chrome Docks; Ironclad Cyber-Rig dominates corporate fleet orders.",
            accentHex = 0xFFE5A93B
        )
    )
}
