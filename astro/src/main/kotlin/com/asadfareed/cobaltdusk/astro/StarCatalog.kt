package com.asadfareed.cobaltdusk.astro

/** A catalogue star. RA in hours, Dec in degrees (J2000), apparent visual magnitude. */
data class Star(
    val id: String,
    val name: String,
    val raHours: Double,
    val dec: Double,
    val magnitude: Double,
    val constellation: String,
) {
    val equatorial: Equatorial get() = Equatorial(raHours * 15.0, dec)
}

data class Constellation(val name: String, val lines: List<Pair<String, String>>)

/**
 * Bright-star subset (≈ 100 stars) with J2000 positions from the public-domain
 * Yale Bright Star / Hipparcos catalogues, plus classic constellation stick figures.
 */
object StarCatalog {

    private fun s(id: String, name: String, ra: Double, dec: Double, mag: Double, con: String) =
        Star(id, name, ra, dec, mag, con)

    val stars: List<Star> = listOf(
        // Brightest stars
        s("sirius", "Sirius", 6.7525, -16.7161, -1.46, "Canis Major"),
        s("canopus", "Canopus", 6.3992, -52.6957, -0.74, "Carina"),
        s("rigilk", "Rigil Kentaurus", 14.6600, -60.8340, -0.27, "Centaurus"),
        s("arcturus", "Arcturus", 14.2610, 19.1825, -0.05, "Boötes"),
        s("vega", "Vega", 18.6156, 38.7837, 0.03, "Lyra"),
        s("capella", "Capella", 5.2782, 45.9980, 0.08, "Auriga"),
        s("rigel", "Rigel", 5.2423, -8.2017, 0.13, "Orion"),
        s("procyon", "Procyon", 7.6550, 5.2250, 0.34, "Canis Minor"),
        s("achernar", "Achernar", 1.6286, -57.2367, 0.46, "Eridanus"),
        s("betelgeuse", "Betelgeuse", 5.9195, 7.4071, 0.50, "Orion"),
        s("hadar", "Hadar", 14.0637, -60.3730, 0.61, "Centaurus"),
        s("altair", "Altair", 19.8464, 8.8683, 0.76, "Aquila"),
        s("acrux", "Acrux", 12.4433, -63.0991, 0.76, "Crux"),
        s("aldebaran", "Aldebaran", 4.5987, 16.5092, 0.86, "Taurus"),
        s("antares", "Antares", 16.4901, -26.4320, 0.96, "Scorpius"),
        s("spica", "Spica", 13.4199, -11.1614, 0.97, "Virgo"),
        s("pollux", "Pollux", 7.7553, 28.0262, 1.14, "Gemini"),
        s("fomalhaut", "Fomalhaut", 22.9608, -29.6222, 1.16, "Piscis Austrinus"),
        s("deneb", "Deneb", 20.6905, 45.2803, 1.25, "Cygnus"),
        s("mimosa", "Mimosa", 12.7954, -59.6886, 1.25, "Crux"),
        s("regulus", "Regulus", 10.1395, 11.9672, 1.40, "Leo"),
        s("adhara", "Adhara", 6.9771, -28.9722, 1.50, "Canis Major"),
        s("castor", "Castor", 7.5767, 31.8883, 1.58, "Gemini"),
        s("shaula", "Shaula", 17.5601, -37.1038, 1.62, "Scorpius"),
        s("gacrux", "Gacrux", 12.5194, -57.1132, 1.63, "Crux"),
        s("bellatrix", "Bellatrix", 5.4189, 6.3497, 1.64, "Orion"),
        s("elnath", "Elnath", 5.4382, 28.6075, 1.65, "Taurus"),
        s("alnilam", "Alnilam", 5.6036, -1.2019, 1.69, "Orion"),
        s("alnitak", "Alnitak", 5.6793, -1.9428, 1.77, "Orion"),
        s("alioth", "Alioth", 12.9005, 55.9597, 1.77, "Ursa Major"),
        s("dubhe", "Dubhe", 11.0621, 61.7508, 1.79, "Ursa Major"),
        s("mirfak", "Mirfak", 3.4054, 49.8612, 1.79, "Perseus"),
        s("wezen", "Wezen", 7.1399, -26.3932, 1.84, "Canis Major"),
        s("kausaus", "Kaus Australis", 18.4029, -34.3847, 1.85, "Sagittarius"),
        s("alkaid", "Alkaid", 13.7923, 49.3133, 1.86, "Ursa Major"),
        s("sargas", "Sargas", 17.6220, -42.9978, 1.86, "Scorpius"),
        s("menkalinan", "Menkalinan", 5.9921, 44.9474, 1.90, "Auriga"),
        s("alhena", "Alhena", 6.6285, 16.3993, 1.93, "Gemini"),
        s("peacock", "Peacock", 20.4275, -56.7350, 1.94, "Pavo"),
        s("polaris", "Polaris", 2.5303, 89.2641, 1.98, "Ursa Minor"),
        s("mirzam", "Mirzam", 6.3783, -17.9559, 1.98, "Canis Major"),
        s("hamal", "Hamal", 2.1196, 23.4624, 2.00, "Aries"),
        s("diphda", "Diphda", 0.7265, -17.9866, 2.04, "Cetus"),
        s("nunki", "Nunki", 18.9211, -26.2967, 2.05, "Sagittarius"),
        s("mirach", "Mirach", 1.1622, 35.6206, 2.05, "Andromeda"),
        s("alpheratz", "Alpheratz", 0.1398, 29.0906, 2.06, "Andromeda"),
        s("saiph", "Saiph", 5.7959, -9.6697, 2.06, "Orion"),
        s("kochab", "Kochab", 14.8451, 74.1555, 2.08, "Ursa Minor"),
        s("rasalhague", "Rasalhague", 17.5822, 12.5600, 2.08, "Ophiuchus"),
        s("algieba", "Algieba", 10.3329, 19.8415, 2.08, "Leo"),
        s("almach", "Almach", 2.0650, 42.3297, 2.10, "Andromeda"),
        s("algol", "Algol", 3.1361, 40.9556, 2.12, "Perseus"),
        s("denebola", "Denebola", 11.8177, 14.5720, 2.14, "Leo"),
        s("mintaka", "Mintaka", 5.5334, -0.2991, 2.23, "Orion"),
        s("sadr", "Sadr", 20.3705, 40.2567, 2.23, "Cygnus"),
        s("mizar", "Mizar", 13.3988, 54.9254, 2.23, "Ursa Major"),
        s("schedar", "Schedar", 0.6751, 56.5373, 2.24, "Cassiopeia"),
        s("caph", "Caph", 0.1530, 59.1498, 2.28, "Cassiopeia"),
        s("dschubba", "Dschubba", 16.0056, -22.6217, 2.29, "Scorpius"),
        s("larawag", "Larawag", 16.8361, -34.2933, 2.29, "Scorpius"),
        s("merak", "Merak", 11.0307, 56.3824, 2.37, "Ursa Major"),
        s("kappasco", "Kappa Scorpii", 17.7081, -39.0300, 2.39, "Scorpius"),
        s("enif", "Enif", 21.7364, 9.8750, 2.39, "Pegasus"),
        s("scheat", "Scheat", 23.0629, 28.0828, 2.42, "Pegasus"),
        s("phecda", "Phecda", 11.8972, 53.6948, 2.44, "Ursa Major"),
        s("aludra", "Aludra", 7.4016, -29.3031, 2.45, "Canis Major"),
        s("navi", "Navi", 0.9451, 60.7167, 2.47, "Cassiopeia"),
        s("markab", "Markab", 23.0794, 15.2053, 2.48, "Pegasus"),
        s("gienah", "Gienah", 20.7702, 33.9703, 2.48, "Cygnus"),
        s("zosma", "Zosma", 11.2351, 20.5237, 2.56, "Leo"),
        s("acrab", "Acrab", 16.0906, -19.8053, 2.62, "Scorpius"),
        s("ruchbah", "Ruchbah", 1.4303, 60.2353, 2.68, "Cassiopeia"),
        s("lesath", "Lesath", 17.5127, -37.2958, 2.70, "Scorpius"),
        s("tarazed", "Tarazed", 19.7710, 10.6133, 2.72, "Aquila"),
        s("deltacru", "Delta Crucis", 12.2524, -58.7489, 2.79, "Crux"),
        s("tausco", "Tau Scorpii", 16.5981, -28.2161, 2.82, "Scorpius"),
        s("algenib", "Algenib", 0.2206, 15.1836, 2.83, "Pegasus"),
        s("alcyone", "Alcyone", 3.7914, 24.1050, 2.87, "Taurus"),
        s("tejat", "Tejat", 6.3827, 22.5136, 2.87, "Gemini"),
        s("sigmasco", "Al Niyat", 16.3531, -25.5928, 2.88, "Scorpius"),
        s("pisco", "Fang", 15.9809, -26.1142, 2.89, "Scorpius"),
        s("rasaust", "Ras Elased Australis", 9.7642, 23.7742, 2.98, "Leo"),
        s("iotasco", "Iota Scorpii", 17.7931, -40.1270, 2.99, "Scorpius"),
        s("zetatau", "Tianguan", 5.6274, 21.1425, 3.00, "Taurus"),
        s("mu1sco", "Xamidimura", 16.8645, -38.0475, 3.00, "Scorpius"),
        s("pherkad", "Pherkad", 15.3455, 71.8340, 3.00, "Ursa Minor"),
        s("mebsuta", "Mebsuta", 6.7322, 25.1311, 3.06, "Gemini"),
        s("albireo", "Albireo", 19.5120, 27.9597, 3.08, "Cygnus"),
        s("sulafat", "Sulafat", 18.9824, 32.6895, 3.25, "Lyra"),
        s("megrez", "Megrez", 12.2571, 57.0326, 3.31, "Ursa Major"),
        s("chertan", "Chertan", 11.2373, 15.4296, 3.33, "Leo"),
        s("etasco", "Eta Scorpii", 17.2026, -43.2392, 3.33, "Scorpius"),
        s("segin", "Segin", 1.9066, 63.6700, 3.37, "Cassiopeia"),
        s("theta2tau", "Theta² Tauri", 4.4777, 15.8709, 3.40, "Taurus"),
        s("adhafera", "Adhafera", 10.2782, 23.4173, 3.43, "Leo"),
        s("etaleo", "Eta Leonis", 10.1222, 16.7627, 3.48, "Leo"),
        s("sheliak", "Sheliak", 18.8347, 33.3627, 3.52, "Lyra"),
        s("ain", "Ain", 4.4769, 19.1804, 3.53, "Taurus"),
        s("wasat", "Wasat", 7.3354, 21.9823, 3.53, "Gemini"),
        s("zeta2sco", "Zeta² Scorpii", 16.9097, -42.3613, 3.62, "Scorpius"),
        s("gammatau", "Hyadum I", 4.3299, 15.6275, 3.65, "Taurus"),
        s("alshain", "Alshain", 19.9219, 6.4068, 3.71, "Aquila"),
        s("deltacyg", "Fawaris", 19.7496, 45.1308, 2.87, "Cygnus"),
        s("epsumi", "Epsilon Ursae Minoris", 16.7662, 82.0372, 4.20, "Ursa Minor"),
        s("delta2lyr", "Delta² Lyrae", 18.9084, 36.8986, 4.30, "Lyra"),
        s("zetaumi", "Zeta Ursae Minoris", 15.7343, 77.7945, 4.30, "Ursa Minor"),
        s("zeta1lyr", "Zeta¹ Lyrae", 18.7462, 37.6050, 4.36, "Lyra"),
        s("yildun", "Yildun", 17.5369, 86.5864, 4.36, "Ursa Minor"),
        s("etaumi", "Eta Ursae Minoris", 16.2918, 75.7553, 4.95, "Ursa Minor"),
    )

    private val byId = stars.associateBy { it.id }

    fun star(id: String): Star = byId.getValue(id)

    val constellations: List<Constellation> = listOf(
        Constellation("Orion", listOf(
            "betelgeuse" to "bellatrix", "betelgeuse" to "alnitak", "bellatrix" to "mintaka",
            "mintaka" to "alnilam", "alnilam" to "alnitak", "alnitak" to "saiph", "mintaka" to "rigel",
        )),
        Constellation("Ursa Major", listOf(
            "dubhe" to "merak", "merak" to "phecda", "phecda" to "megrez", "megrez" to "dubhe",
            "megrez" to "alioth", "alioth" to "mizar", "mizar" to "alkaid",
        )),
        Constellation("Ursa Minor", listOf(
            "polaris" to "yildun", "yildun" to "epsumi", "epsumi" to "zetaumi", "zetaumi" to "kochab",
            "kochab" to "pherkad", "pherkad" to "etaumi", "etaumi" to "zetaumi",
        )),
        Constellation("Cassiopeia", listOf(
            "caph" to "schedar", "schedar" to "navi", "navi" to "ruchbah", "ruchbah" to "segin",
        )),
        Constellation("Cygnus", listOf(
            "deneb" to "sadr", "sadr" to "albireo", "deltacyg" to "sadr", "sadr" to "gienah",
        )),
        Constellation("Lyra", listOf(
            "vega" to "zeta1lyr", "zeta1lyr" to "sheliak", "sheliak" to "sulafat",
            "sulafat" to "delta2lyr", "delta2lyr" to "zeta1lyr",
        )),
        Constellation("Aquila", listOf("tarazed" to "altair", "altair" to "alshain")),
        Constellation("Scorpius", listOf(
            "acrab" to "dschubba", "dschubba" to "pisco", "dschubba" to "sigmasco", "sigmasco" to "antares",
            "antares" to "tausco", "tausco" to "larawag", "larawag" to "mu1sco", "mu1sco" to "zeta2sco",
            "zeta2sco" to "etasco", "etasco" to "sargas", "sargas" to "iotasco", "iotasco" to "kappasco",
            "kappasco" to "shaula", "shaula" to "lesath",
        )),
        Constellation("Leo", listOf(
            "regulus" to "etaleo", "etaleo" to "algieba", "algieba" to "adhafera", "adhafera" to "rasaust",
            "algieba" to "zosma", "zosma" to "denebola", "denebola" to "chertan", "chertan" to "regulus",
            "zosma" to "chertan",
        )),
        Constellation("Crux", listOf("acrux" to "gacrux", "mimosa" to "deltacru")),
        Constellation("Gemini", listOf(
            "castor" to "mebsuta", "mebsuta" to "tejat", "pollux" to "wasat", "wasat" to "alhena",
            "castor" to "pollux",
        )),
        Constellation("Taurus", listOf(
            "aldebaran" to "zetatau", "aldebaran" to "theta2tau", "theta2tau" to "gammatau",
            "gammatau" to "ain", "ain" to "elnath",
        )),
        Constellation("Canis Major", listOf(
            "mirzam" to "sirius", "sirius" to "adhara", "adhara" to "wezen", "wezen" to "aludra", "sirius" to "wezen",
        )),
        Constellation("Pegasus", listOf(
            "markab" to "scheat", "scheat" to "alpheratz", "alpheratz" to "algenib", "algenib" to "markab",
            "markab" to "enif",
        )),
        Constellation("Andromeda", listOf("alpheratz" to "mirach", "mirach" to "almach")),
    )
}
