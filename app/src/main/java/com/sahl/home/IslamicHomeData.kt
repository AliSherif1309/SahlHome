package com.sahl.home

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar

/**
 * Islamic Essentials & Sahl Home State:
 *  - 60+ categorized Quranic Ayahs & 18+ categorized Adhkar with favorite/pin support
 *  - Customizable Desktop Pinned Apps, Dock Apps, Custom Folders (with Emblems), Hidden Apps
 *  - Full Theme, Widget & Folders JSON Backup & Restore (v3, compatible with Sahl Sync)
 */
object IslamicHomeData {
    const val CAT_ALL = "all"
    const val CAT_PEACE = "peace"
    const val CAT_GRATITUDE = "gratitude"
    const val CAT_PATIENCE = "patience"
    const val CAT_MORNING_EVENING = "morning_evening"
    const val CAT_FRIDAY = "friday"
    const val CAT_RAMADAN = "ramadan"

    data class Ayah(
        val id: String,
        val category: String,
        val ar: String,
        val en: String,
        val refAr: String,
        val refEn: String
    )

    data class Dhikr(
        val id: String,
        val category: String,
        val titleAr: String,
        val titleEn: String,
        val ar: String,
        val en: String
    )

    data class Folder(
        val id: String,
        var nameAr: String,
        var nameEn: String,
        val packages: MutableList<String>,
        var emblem: String = "۞"
    )

    val categories = listOf(
        CAT_ALL to ("الكل" to "All"),
        CAT_PEACE to ("السكينة" to "Peace"),
        CAT_GRATITUDE to ("الشكر" to "Gratitude"),
        CAT_PATIENCE to ("الصبر" to "Patience"),
        CAT_MORNING_EVENING to ("الصباح والمساء" to "Morning/Evening"),
        CAT_FRIDAY to ("الجمعة والكهف" to "Friday/Al-Kahf"),
        CAT_RAMADAN to ("رمضان" to "Ramadan")
    )

    fun categoryLabel(cat: String, ar: Boolean): String {
        val hit = categories.firstOrNull { it.first == cat }?.second ?: return cat
        return if (ar) hit.first else hit.second
    }

    val ayahs = listOf(
        // ── PEACE (10) ──
        Ayah("p1", CAT_PEACE, "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ", "Verily, in the remembrance of Allah do hearts find rest.", "سورة الرعد · ٢٨", "Surah Ar-Ra'd · 13:28"),
        Ayah("p2", CAT_PEACE, "وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ", "And He is with you wherever you are.", "سورة الحديد · ٤", "Surah Al-Hadid · 57:4"),
        Ayah("p3", CAT_PEACE, "هُوَ الَّذِي أَنزَلَ السَّكِينَةَ فِي قُلُوبِ الْمُؤْمِنِينَ", "It is He who sent down tranquility into the hearts of the believers.", "سورة الفتح · ٤", "Surah Al-Fath · 48:4"),
        Ayah("p4", CAT_PEACE, "لَا تَحْزَنْ إِنَّ اللَّهَ مَعَنَا", "Do not grieve; indeed Allah is with us.", "سورة التوبة · ٤٠", "Surah At-Tawbah · 9:40"),
        Ayah("p5", CAT_PEACE, "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ", "So remember Me; I will remember you. And be grateful to Me.", "سورة البقرة · ١٥٢", "Surah Al-Baqarah · 2:152"),
        Ayah("p6", CAT_PEACE, "وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ", "And when My servants ask you concerning Me, indeed I am near.", "سورة البقرة · ١٨٦", "Surah Al-Baqarah · 2:186"),
        Ayah("p7", CAT_PEACE, "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ", "And whoever relies upon Allah — then He is sufficient for him.", "سورة الطلاق · ٣", "Surah At-Talaq · 65:3"),
        Ayah("p8", CAT_PEACE, "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا", "Allah does not charge a soul except within its capacity.", "سورة البقرة · ٢٨٦", "Surah Al-Baqarah · 2:286"),
        Ayah("p9", CAT_PEACE, "سَلَامٌ قَوْلًا مِّن رَّبٍّ رَّحِيمٍ", "Peace — a word from a Merciful Lord.", "سورة يس · ٥٨", "Surah Ya-Sin · 36:58"),
        Ayah("p10", CAT_PEACE, "وَرَحْمَتِي وَسِعَتْ كُلَّ شَيْءٍ", "And My mercy encompasses all things.", "سورة الأعراف · ١٥٦", "Surah Al-A'raf · 7:156"),

        // ── GRATITUDE (10) ──
        Ayah("g1", CAT_GRATITUDE, "لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ", "If you are grateful, I will surely increase you.", "سورة إبراهيم · ٧", "Surah Ibrahim · 14:7"),
        Ayah("g2", CAT_GRATITUDE, "فَبِأَيِّ آلَاءِ رَبِّكُمَا تُكَذِّبَانِ", "So which of the favors of your Lord would you deny?", "سورة الرحمن · ١٣", "Surah Ar-Rahman · 55:13"),
        Ayah("g3", CAT_GRATITUDE, "وَإِن تَعُدُّوا نِعْمَةَ اللَّهِ لَا تُحْصُوهَا", "And if you should count the favors of Allah, you could not enumerate them.", "سورة النحل · ١٨", "Surah An-Nahl · 16:18"),
        Ayah("g4", CAT_GRATITUDE, "رَبِّ أَوْزِعْنِي أَنْ أَشْكُرَ نِعْمَتَكَ الَّتِي أَنْعَمْتَ عَلَيَّ", "My Lord, enable me to be grateful for Your favor which You have bestowed upon me.", "سورة النمل · ١٩", "Surah An-Naml · 27:19"),
        Ayah("g5", CAT_GRATITUDE, "وَمَا بِكُم مِّن نِّعْمَةٍ فَمِنَ اللَّهِ", "And whatever you have of favor — it is from Allah.", "سورة النحل · ٥٣", "Surah An-Nahl · 16:53"),
        Ayah("g6", CAT_GRATITUDE, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "All praise is due to Allah, Lord of the worlds.", "سورة الفاتحة · ٢", "Surah Al-Fatihah · 1:2"),
        Ayah("g7", CAT_GRATITUDE, "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً", "Our Lord, grant us good in this world and good in the Hereafter.", "سورة البقرة · ٢٠١", "Surah Al-Baqarah · 2:201"),
        Ayah("g8", CAT_GRATITUDE, "وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰ", "And your Lord is going to give you, and you will be satisfied.", "سورة الضحى · ٥", "Surah Ad-Duha · 93:5"),
        Ayah("g9", CAT_GRATITUDE, "وَوَجَدَكَ عَائِلًا فَأَغْنَىٰ", "And He found you poor and made you self-sufficient.", "سورة الضحى · ٨", "Surah Ad-Duha · 93:8"),
        Ayah("g10", CAT_GRATITUDE, "وَمَن شَكَرَ فَإِنَّمَا يَشْكُرُ لِنَفْسِهِ", "And whoever is grateful is grateful only for the benefit of himself.", "سورة النمل · ٤٠", "Surah An-Naml · 27:40"),

        // ── PATIENCE (10) ──
        Ayah("s1", CAT_PATIENCE, "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا", "For indeed, with hardship comes ease. Indeed, with hardship comes ease.", "سورة الشرح · ٥-٦", "Surah Ash-Sharh · 94:5-6"),
        Ayah("s2", CAT_PATIENCE, "إِنَّ اللَّهَ مَعَ الصَّابِرِينَ", "Indeed, Allah is with the patient.", "سورة البقرة · ١٥٣", "Surah Al-Baqarah · 2:153"),
        Ayah("s3", CAT_PATIENCE, "وَاصْبِرْ فَإِنَّ اللَّهَ لَا يُضِيعُ أَجْرَ الْمُحْسِنِينَ", "And be patient, for indeed Allah does not allow to be lost the reward of those who do good.", "سورة هود · ١١٥", "Surah Hud · 11:115"),
        Ayah("s4", CAT_PATIENCE, "إِنَّمَا يُوَفَّى الصَّابِرُونَ أَجْرَهُم بِغَيْرِ حِسَابٍ", "Indeed, the patient will be given their reward without account.", "سورة الزمر · ١٠", "Surah Az-Zumar · 39:10"),
        Ayah("s5", CAT_PATIENCE, "فَاصْبِرْ صَبْرًا جَمِيلًا", "So be patient with gracious patience.", "سورة المعارج · ٥", "Surah Al-Ma'arij · 70:5"),
        Ayah("s6", CAT_PATIENCE, "وَبَشِّرِ الصَّابِرِينَ", "And give good tidings to the patient.", "سورة البقرة · ١٥٥", "Surah Al-Baqarah · 2:155"),
        Ayah("s7", CAT_PATIENCE, "وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا ۝ وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ", "Whoever is mindful of Allah, He will make a way out for them and provide from where they do not expect.", "سورة الطلاق · ٢-٣", "Surah At-Talaq · 65:2-3"),
        Ayah("s8", CAT_PATIENCE, "وَاسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ", "And seek help through patience and prayer.", "سورة البقرة · ٤٥", "Surah Al-Baqarah · 2:45"),
        Ayah("s9", CAT_PATIENCE, "لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ", "Do not despair of the mercy of Allah.", "سورة الزمر · ٥٣", "Surah Az-Zumar · 39:53"),
        Ayah("s10", CAT_PATIENCE, "رَبَّنَا أَفْرِغْ عَلَيْنَا صَبْرًا وَتَوَفَّنَا مُسْلِمِينَ", "Our Lord, pour upon us patience and let us die as Muslims.", "سورة الأعراف · ١٢٦", "Surah Al-A'raf · 7:126"),

        // ── MORNING & EVENING (10) ──
        Ayah("m1", CAT_MORNING_EVENING, "فَسُبْحَانَ اللَّهِ حِينَ تُمْسُونَ وَحِينَ تُصْبِحُونَ", "So exalted is Allah when you reach the evening and when you reach the morning.", "سورة الروم · ١٧", "Surah Ar-Rum · 30:17"),
        Ayah("m2", CAT_MORNING_EVENING, "وَسَبِّحْ بِحَمْدِ رَبِّكَ قَبْلَ طُلُوعِ الشَّمْسِ وَقَبْلَ غُرُوبِهَا", "And exalt Allah with praise of your Lord before the rising of the sun and before its setting.", "سورة طه · ١٣٠", "Surah Ta-Ha · 20:130"),
        Ayah("m3", CAT_MORNING_EVENING, "وَاذْكُر رَّبَّكَ فِي نَفْسِكَ تَضَرُّعًا وَخِيفَةً بِالْغُدُوِّ وَالْآصَالِ", "And remember your Lord within yourself in humility and in fear in the morning and the evening.", "سورة الأعراف · ٢٠٥", "Surah Al-A'raf · 7:205"),
        Ayah("m4", CAT_MORNING_EVENING, "وَالصُّبْحِ إِذَا تَنَفَّسَ", "And by the dawn when it breathes.", "سورة التكوير · ١٨", "Surah At-Takwir · 81:18"),
        Ayah("m5", CAT_MORNING_EVENING, "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ", "Allah — there is no deity except Him, the Ever-Living, the Sustainer of existence.", "سورة البقرة · ٢٥٥", "Surah Al-Baqarah · 2:255"),
        Ayah("m6", CAT_MORNING_EVENING, "حَسْبِيَ اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ", "Sufficient for me is Allah; there is no deity except Him. On Him I have relied.", "سورة التوبة · ١٢٩", "Surah At-Tawbah · 9:129"),
        Ayah("m7", CAT_MORNING_EVENING, "وَقُل رَّبِّ زِدْنِي عِلْمًا", "And say: My Lord, increase me in knowledge.", "سورة طه · ١١٤", "Surah Ta-Ha · 20:114"),
        Ayah("m8", CAT_MORNING_EVENING, "إِنَّ قُرْآنَ الْفَجْرِ كَانَ مَشْهُودًا", "Indeed, the recitation of dawn is ever witnessed.", "سورة الإسراء · ٧٨", "Surah Al-Isra · 17:78"),
        Ayah("m9", CAT_MORNING_EVENING, "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ", "Say, He is Allah, the One; Allah, the Eternal Refuge.", "سورة الإخلاص · ١-٢", "Surah Al-Ikhlas · 112:1-2"),
        Ayah("m10", CAT_MORNING_EVENING, "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ", "Say, I seek refuge in the Lord of daybreak, from the evil of that which He created.", "سورة الفلق · ١-٢", "Surah Al-Falaq · 113:1-2"),

        // ── FRIDAY & AL-KAHF (10) ──
        Ayah("f1", CAT_FRIDAY, "إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ يَا أَيُّهَا الَّذِينَ آمَنُوا صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا", "Indeed, Allah confers blessing upon the Prophet, and His angels. O you who believe, ask Allah to bless him.", "سورة الأحزاب · ٥٦", "Surah Al-Ahzab · 33:56"),
        Ayah("f2", CAT_FRIDAY, "يَا أَيُّهَا الَّذِينَ آمَنُوا إِذَا نُودِيَ لِلصَّلَاةِ مِن يَوْمِ الْجُمُعَةِ فَاسْعَوْا إِلَىٰ ذِكْرِ اللَّهِ", "O you who believe, when the call is proclaimed for prayer on Friday, hasten to the remembrance of Allah.", "سورة الجمعة · ٩", "Surah Al-Jumu'ah · 62:9"),
        Ayah("f3", CAT_FRIDAY, "رَبَّنَا آتِنَا مِن لَّدُنكَ رَحْمَةً وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدًا", "Our Lord, grant us from Yourself mercy and prepare for us from our affair right guidance.", "سورة الكهف · ١٠", "Surah Al-Kahf · 18:10"),
        Ayah("f4", CAT_FRIDAY, "وَلَا تَقُولَنَّ لِشَيْءٍ إِنِّي فَاعِلٌ ذَٰلِكَ غَدًا إِلَّا أَن يَشَاءَ اللَّهُ", "And never say of anything, 'Indeed, I will do that tomorrow,' except [when adding], 'If Allah wills.'", "سورة الكهف · ٢٣-٢٤", "Surah Al-Kahf · 18:23-24"),
        Ayah("f5", CAT_FRIDAY, "وَاصْبِرْ نَفْسَكَ مَعَ الَّذِينَ يَدْعُونَ رَبَّهُم بِالْغَدَاةِ وَالْعَشِيِّ", "And keep yourself patient with those who call upon their Lord in the morning and the evening.", "سورة الكهف · ٢٨", "Surah Al-Kahf · 18:28"),
        Ayah("f6", CAT_FRIDAY, "الْمَالُ وَالْبَنُونَ زِينَةُ الْحَيَاةِ الدُّنْيَا وَالْبَاقِيَاتُ الصَّالِحَاتُ خَيْرٌ عِندَ رَبِّكَ ثَوَابًا", "Wealth and children are adornment of worldly life, but enduring good deeds are better with your Lord.", "سورة الكهف · ٤٦", "Surah Al-Kahf · 18:46"),
        Ayah("f7", CAT_FRIDAY, "قُل لَّوْ كَانَ الْبَحْرُ مِدَادًا لِّكَلِمَاتِ رَبِّي لَنَفِدَ الْبَحْرُ قَبْلَ أَن تَنفَدَ كَلِمَاتُ رَبِّي", "Say, 'If the sea were ink for the words of my Lord, the sea would be exhausted before the words of my Lord.'", "سورة الكهف · ١٠٩", "Surah Al-Kahf · 18:109"),
        Ayah("f8", CAT_FRIDAY, "فَمَن كَانَ يَرْجُو لِقَاءَ رَبِّهِ فَلْيَعْمَلْ عَمَلًا صَالِحًا", "So whoever hopes for the meeting with his Lord — let him do righteous work.", "سورة الكهف · ١١٠", "Surah Al-Kahf · 18:110"),
        Ayah("f9", CAT_FRIDAY, "اللَّهُ نُورُ السَّمَاوَاتِ وَالْأَرْضِ", "Allah is the Light of the heavens and the earth.", "سورة النور · ٣٥", "Surah An-Nur · 24:35"),
        Ayah("f10", CAT_FRIDAY, "فَإِذَا قُضِيَتِ الصَّلَاةُ فَانتَشِرُوا فِي الْأَرْضِ وَابْتَغُوا مِن فَضْلِ اللَّهِ", "And when the prayer has been concluded, disperse within the land and seek from the bounty of Allah.", "سورة الجمعة · ١٠", "Surah Al-Jumu'ah · 62:10"),

        // ── RAMADAN (10) ──
        Ayah("r1", CAT_RAMADAN, "شَهْرُ رَمَضَانَ الَّذِي أُنزِلَ فِيهِ الْقُرْآنُ هُدًى لِّلنَّاسِ", "The month of Ramadan in which was revealed the Quran, a guidance for the people.", "سورة البقرة · ١٨٥", "Surah Al-Baqarah · 2:185"),
        Ayah("r2", CAT_RAMADAN, "يَا أَيُّهَا الَّذِينَ آمَنُوا كُتِبَ عَلَيْكُمُ الصِّيَامُ كَمَا كُتِبَ عَلَى الَّذِينَ مِن قَبْلِكُمْ لَعَلَّكُمْ تَتَّقُونَ", "O you who believe, fasting has been prescribed for you as it was for those before you, that you may attain Taqwa.", "سورة البقرة · ١٨٣", "Surah Al-Baqarah · 2:183"),
        Ayah("r3", CAT_RAMADAN, "يُرِيدُ اللَّهُ بِكُمُ الْيُسْرَ وَلَا يُرِيدُ بِكُمُ الْعُسْرَ", "Allah intends for you ease and does not intend for you hardship.", "سورة البقرة · ١٨٥", "Surah Al-Baqarah · 2:185"),
        Ayah("r4", CAT_RAMADAN, "إِنَّا أَنزَلْنَاهُ فِي لَيْلَةِ الْقَدْرِ", "Indeed, We sent it down during the Night of Decree.", "سورة القدر · ١", "Surah Al-Qadr · 97:1"),
        Ayah("r5", CAT_RAMADAN, "لَيْلَةُ الْقَدْرِ خَيْرٌ مِّنْ أَلْفِ شَهْرٍ", "The Night of Decree is better than a thousand months.", "سورة القدر · ٣", "Surah Al-Qadr · 97:3"),
        Ayah("r6", CAT_RAMADAN, "سَلَامٌ هِيَ حَتَّىٰ مَطْلَعِ الْفَجْرِ", "Peace it is until the emergence of dawn.", "سورة القدر · ٥", "Surah Al-Qadr · 97:5"),
        Ayah("r7", CAT_RAMADAN, "أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ", "I respond to the invocation of the supplicant when he calls upon Me.", "سورة البقرة · ١٨٦", "Surah Al-Baqarah · 2:186"),
        Ayah("r8", CAT_RAMADAN, "إِنَّ رَبِّي قَرِيبٌ مُّجِيبٌ", "Indeed, my Lord is near and responsive.", "سورة هود · ٦١", "Surah Hud · 11:61"),
        Ayah("r9", CAT_RAMADAN, "وَتَزَوَّدُوا فَإِنَّ خَيْرَ الزَّادِ التَّقْوَىٰ", "And take provisions, but indeed, the best provision is Taqwa.", "سورة البقرة · ١٩٧", "Surah Al-Baqarah · 2:197"),
        Ayah("r10", CAT_RAMADAN, "وَقُل رَّبِّ اغْفِرْ وَارْحَمْ وَأَنتَ خَيْرُ الرَّاحِمِينَ", "And say, 'My Lord, forgive and have mercy, and You are the best of the merciful.'", "سورة المؤمنون · ١١٨", "Surah Al-Mu'minun · 23:118"),

        // ── EXTRA (2) for 62 total ──
        Ayah("e1", CAT_PEACE, "رَبِّ اشْرَحْ لِي صَدْرِي ۝ وَيَسِّرْ لِي أَمْرِي", "My Lord, expand for me my breast and ease for me my task.", "سورة طه · ٢٥-٢٦", "Surah Ta-Ha · 20:25-26"),
        Ayah("e2", CAT_GRATITUDE, "رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنتَ السَّمِيعُ الْعَلِيمُ", "Our Lord, accept from us. Indeed You are the Hearing, the Knowing.", "سورة البقرة · ١٢٧", "Surah Al-Baqarah · 2:127")
    )

    val adhkar = listOf(
        Dhikr("d1", CAT_MORNING_EVENING, "أذكار الصباح", "Morning Remembrance", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ", "We have entered the morning and the whole kingdom belongs to Allah."),
        Dhikr("d2", CAT_MORNING_EVENING, "أذكار الصباح", "Morning Remembrance", "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا", "O Allah, by You we enter the morning, by You we enter the evening, and by You we live."),
        Dhikr("d3", CAT_MORNING_EVENING, "أذكار الصباح", "Morning Remembrance", "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا", "I am pleased with Allah as Lord, Islam as religion, and Muhammad ﷺ as Prophet."),
        Dhikr("d4", CAT_MORNING_EVENING, "أذكار المساء", "Evening Remembrance", "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ", "We have entered the evening and the whole kingdom belongs to Allah."),
        Dhikr("d5", CAT_MORNING_EVENING, "أذكار المساء", "Evening Remembrance", "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ", "In the name of Allah, with whose name nothing on earth or in heaven can harm."),
        Dhikr("d6", CAT_MORNING_EVENING, "أذكار المساء", "Evening Remembrance", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ", "I seek refuge in the perfect words of Allah from the evil of what He created."),
        Dhikr("d7", CAT_PEACE, "السكينة والطمأنينة", "Tranquility", "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ", "Sufficient for us is Allah, and He is the best Disposer of affairs."),
        Dhikr("d8", CAT_PEACE, "السكينة والطمأنينة", "Tranquility", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "There is no might nor power except through Allah."),
        Dhikr("d9", CAT_PEACE, "السكينة والطمأنينة", "Tranquility", "لَا إِلَٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ", "There is no deity except You; exalted are You. Indeed, I have been of the wrongdoers."),
        Dhikr("d10", CAT_GRATITUDE, "الشكر والحمد", "Gratitude", "اللَّهُمَّ أَعِنِّي عَلَىٰ ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ", "O Allah, help me to remember You, thank You, and worship You in the best manner."),
        Dhikr("d11", CAT_GRATITUDE, "الشكر والحمد", "Gratitude", "الْحَمْدُ لِلَّهِ حَمْدًا كَثِيرًا طَيِّبًا مُبَارَكًا فِيهِ", "Praise be to Allah, abundant, pure, and blessed praise."),
        Dhikr("d12", CAT_PATIENCE, "الصبر والفرج", "Patience & Relief", "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ", "O Ever-Living, O Sustainer, in Your mercy I seek relief."),
        Dhikr("d13", CAT_PATIENCE, "الصبر والفرج", "Patience & Relief", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ", "I seek forgiveness from Allah the Almighty and repent to Him."),
        Dhikr("d14", CAT_FRIDAY, "الجمعة", "Friday", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَىٰ نَبِيِّنَا مُحَمَّدٍ ﷺ", "O Allah, send peace and blessings upon our Prophet Muhammad ﷺ."),
        Dhikr("d15", CAT_FRIDAY, "الجمعة", "Friday", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ", "Glory and praise be to Allah; Glory be to Allah, the Supreme."),
        Dhikr("d16", CAT_RAMADAN, "رمضان", "Ramadan", "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي", "O Allah, You are Pardoning and love to pardon, so pardon me."),
        Dhikr("d17", CAT_RAMADAN, "رمضان", "Ramadan", "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ", "The thirst is gone, the veins are moistened, and the reward is confirmed, if Allah wills."),
        Dhikr("d18", CAT_PEACE, "تسبيح", "Tasbih", "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَٰهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ", "Glory be to Allah, praise be to Allah, there is no god but Allah, and Allah is Greatest.")
    )

    fun sanctuaryCategory(c: Context): String = Sahl.prefs(c).getString("sanctuary_cat", CAT_ALL) ?: CAT_ALL
    fun setSanctuaryCategory(c: Context, cat: String) = Sahl.prefs(c).edit().putString("sanctuary_cat", cat).apply()

    fun pinnedAyahId(c: Context): String? = Sahl.prefs(c).getString("pinned_ayah_id", null)
    fun setPinnedAyahId(c: Context, id: String?) {
        val ed = Sahl.prefs(c).edit()
        if (id == null) ed.remove("pinned_ayah_id") else ed.putString("pinned_ayah_id", id)
        ed.apply()
    }

    fun favoriteAyahIds(c: Context): MutableSet<String> {
        val raw = Sahl.prefs(c).getString("fav_ayah_ids", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val out = LinkedHashSet<String>()
        for (i in 0 until arr.length()) out.add(arr.getString(i))
        return out
    }

    fun toggleFavoriteAyah(c: Context, id: String): Boolean {
        val set = favoriteAyahIds(c)
        val added = if (set.contains(id)) {
            set.remove(id); false
        } else {
            set.add(id); true
        }
        val arr = JSONArray()
        set.forEach { arr.put(it) }
        Sahl.prefs(c).edit().putString("fav_ayah_ids", arr.toString()).apply()
        return added
    }

    fun ayahsForCategory(cat: String): List<Ayah> =
        if (cat == CAT_ALL) ayahs else ayahs.filter { it.category == cat }

    fun activeSanctuaryAyah(c: Context, offset: Int): Ayah {
        val pinned = pinnedAyahId(c)
        if (pinned != null) {
            ayahs.firstOrNull { it.id == pinned }?.let { return it }
        }
        val cat = sanctuaryCategory(c)
        val pool = if (cat == CAT_ALL) {
            // On Ramadan or Friday, gently prioritize occasion ayahs at offset 0
            val isRamadan = try {
                HijrahDate.now().get(ChronoField.MONTH_OF_YEAR) == 9
            } catch (_: Exception) { false }
            val isFriday = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
            when {
                isRamadan && offset == 0 -> ayahs.filter { it.category == CAT_RAMADAN }
                isFriday && offset == 0 -> ayahs.filter { it.category == CAT_FRIDAY }
                else -> ayahs
            }
        } else {
            ayahsForCategory(cat).ifEmpty { ayahs }
        }
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val idx = ((day + offset) % pool.size + pool.size) % pool.size
        return pool[idx]
    }

    fun todayAyah(): Ayah {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return ayahs[day % ayahs.size]
    }

    fun currentDhikr(): Dhikr {
        val hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val target = when {
            hr in 4..11 -> adhkar.filter { it.id.startsWith("d1") || it.id == "d2" || it.id == "d3" }
            hr in 15..20 -> adhkar.filter { it.id == "d4" || it.id == "d5" || it.id == "d6" }
            else -> adhkar.filter { it.category == CAT_PEACE || it.category == CAT_GRATITUDE }
        }
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return target[day % target.size]
    }

    /** Translates any prayer name (Arabic or English) to match Sahl Home's active language. */
    fun localizedPrayerName(rawName: String, isArabic: Boolean): String {
        val n = rawName.trim()
        val pairs = listOf(
            "Fajr" to "الفجر",
            "Sunrise" to "الشروق",
            "Dhuhr" to "الظهر",
            "Asr" to "العصر",
            "Maghrib" to "المغرب",
            "Isha" to "العشاء",
            "Jumuah" to "الجمعة"
        )
        for ((en, ar) in pairs) {
            if (n.equals(en, true) || n == ar || n.contains(ar)) {
                return if (isArabic) ar else en
            }
        }
        return n
    }

    val defaultDesktopApps = listOf(
        "com.sahl.phone", "com.sahl.contacts", "com.sahl.messages", "com.sahl.adhan",
        "com.sahl.qibla", "com.aly.trueqibla", "com.sahl.files", "com.sahl.gallery",
        "com.sahl.camera", "com.sahl.tools", "com.aly.sahlsync", "com.aly.sahlpdf", "com.sahl.pdf", "com.sahl.timer"
    )

    val defaultDockApps = listOf(
        "com.sahl.phone", "com.sahl.messages", "com.sahl.adhan", "com.sahl.camera"
    )

    fun gridColumns(c: Context): Int = Sahl.prefs(c).getInt("grid_cols", 4).coerceIn(4, 5)
    fun setGridColumns(c: Context, cols: Int) = Sahl.prefs(c).edit().putInt("grid_cols", cols.coerceIn(4, 5)).apply()

    fun showLabels(c: Context): Boolean = Sahl.prefs(c).getBoolean("show_labels", true)
    fun setShowLabels(c: Context, show: Boolean) = Sahl.prefs(c).edit().putBoolean("show_labels", show).apply()

    fun frameThirdParty(c: Context): Boolean = Sahl.prefs(c).getBoolean("frame_3p", true)
    fun setFrameThirdParty(c: Context, frame: Boolean) = Sahl.prefs(c).edit().putBoolean("frame_3p", frame).apply()

    fun doubleTapAction(c: Context): String = Sahl.prefs(c).getString("dt_action", "search") ?: "search"
    fun setDoubleTapAction(c: Context, act: String) = Sahl.prefs(c).edit().putString("dt_action", act).apply()

    fun pinnedDesktopPackages(c: Context): MutableList<String> {
        val raw = Sahl.prefs(c).getString("pinned_desktop", null)
            ?: return defaultDesktopApps.toMutableList()
        val arr = try { JSONArray(raw) } catch (_: Exception) { return defaultDesktopApps.toMutableList() }
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) out.add(arr.getString(i))
        return out
    }

    fun savePinnedDesktopPackages(c: Context, pkgs: List<String>) {
        val arr = JSONArray()
        pkgs.distinct().forEach { arr.put(it) }
        Sahl.prefs(c).edit().putString("pinned_desktop", arr.toString()).apply()
    }

    fun dockPackages(c: Context): MutableList<String> {
        val raw = Sahl.prefs(c).getString("dock_pkgs", null)
            ?: return defaultDockApps.toMutableList()
        val arr = try { JSONArray(raw) } catch (_: Exception) { return defaultDockApps.toMutableList() }
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) out.add(arr.getString(i))
        return out
    }

    fun saveDockPackages(c: Context, pkgs: List<String>) {
        val arr = JSONArray()
        pkgs.distinct().take(5).forEach { arr.put(it) }
        Sahl.prefs(c).edit().putString("dock_pkgs", arr.toString()).apply()
    }

    fun hiddenPackages(c: Context): MutableSet<String> {
        val raw = Sahl.prefs(c).getString("hidden_pkgs", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val out = LinkedHashSet<String>()
        for (i in 0 until arr.length()) out.add(arr.getString(i))
        return out
    }

    fun saveHiddenPackages(c: Context, pkgs: Set<String>) {
        val arr = JSONArray()
        pkgs.forEach { arr.put(it) }
        Sahl.prefs(c).edit().putString("hidden_pkgs", arr.toString()).apply()
    }

    fun defaultFolders(): MutableList<Folder> = mutableListOf(
        Folder(
            "islamic", "إسلاميات وصلاة", "Islamic & Prayer",
            mutableListOf("com.sahl.adhan", "com.sahl.qibla", "com.aly.trueqibla", "com.aly.sahlpdf", "com.sahl.pdf"),
            "🕌"
        ),
        Folder(
            "sahl_comm", "تواصل سهل", "Sahl Communication",
            mutableListOf("com.sahl.phone", "com.sahl.contacts", "com.sahl.messages"),
            "📞"
        ),
        Folder(
            "sahl_media", "ملفات ومعرض", "Files & Media",
            mutableListOf("com.sahl.files", "com.aly.sahlpdf", "com.sahl.gallery", "com.sahl.camera", "com.aly.sahlsync"),
            "📷"
        ),
        Folder(
            "sahl_utils", "أدوات ومؤقت", "Tools & Timer",
            mutableListOf("com.sahl.tools", "com.sahl.timer"),
            "۞"
        )
    )

    fun folders(c: Context): MutableList<Folder> {
        val raw = Sahl.prefs(c).getString("folders_json", null)
            ?: return defaultFolders()
        val arr = try { JSONArray(raw) } catch (_: Exception) { return defaultFolders() }
        val list = ArrayList<Folder>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val pArr = o.optJSONArray("pkgs") ?: JSONArray()
            val pkgs = ArrayList<String>()
            for (j in 0 until pArr.length()) pkgs.add(pArr.getString(j))
            list.add(
                Folder(
                    id = o.optString("id", "f$i"),
                    nameAr = o.optString("ar", "مجلد"),
                    nameEn = o.optString("en", "Folder"),
                    packages = pkgs,
                    emblem = o.optString("emblem", "۞").ifBlank { "۞" }
                )
            )
        }
        return list
    }

    fun saveFolders(c: Context, list: List<Folder>) {
        val arr = JSONArray()
        for (f in list) {
            val o = JSONObject()
            o.put("id", f.id)
            o.put("ar", f.nameAr)
            o.put("en", f.nameEn)
            o.put("emblem", f.emblem)
            val pArr = JSONArray()
            f.packages.distinct().forEach { pArr.put(it) }
            o.put("pkgs", pArr)
            arr.put(o)
        }
        Sahl.prefs(c).edit().putString("folders_json", arr.toString()).apply()
    }

    fun widgetIds(c: Context): MutableList<Int> {
        val raw = Sahl.prefs(c).getString("appwidget_ids", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val out = ArrayList<Int>()
        for (i in 0 until arr.length()) out.add(arr.getInt(i))
        return out
    }

    fun saveWidgetIds(c: Context, ids: List<Int>) {
        val arr = JSONArray()
        ids.distinct().forEach { arr.put(it) }
        Sahl.prefs(c).edit().putString("appwidget_ids", arr.toString()).apply()
    }

    fun exportBackupJson(c: Context): String {
        val p = Sahl.prefs(c)
        val root = JSONObject()
        root.put("app", "com.sahl.home")
        root.put("version", 3)
        root.put("wp_style", WallpaperEngine.currentStyle(c))
        val wpOpts = WallpaperEngine.options(c)
        root.put("wp_options", JSONObject().apply {
            put("palette", wpOpts.palette)
            put("subtlety", wpOpts.patternSubtlety.toDouble())
            put("lock_safe", wpOpts.lockSafeZone)
            put("calligraphy", wpOpts.calligraphy)
            put("parallax", wpOpts.parallax)
        })

        val wOpts = JSONObject()
        for ((k, v) in p.all) {
            if (k.startsWith("w_") && v is Boolean) wOpts.put(k, v)
        }
        wOpts.put("w_style_theme", p.getString("w_style_theme", "dark"))
        wOpts.put("w_style_alpha", p.getInt("w_style_alpha", 92))
        root.put("widget_options", wOpts)

        root.put("icon_styler", JSONObject().apply {
            put("show_label", SahlThemeShortcuts.defaultShowLabel(c))
            put("style_mode", SahlThemeShortcuts.defaultIconStyle(c))
            put("shape", SahlThemeShortcuts.defaultIconShape(c))
            put("dockable", SahlThemeShortcuts.defaultDockableMode(c))
        })

        root.put("sanctuary", JSONObject().apply {
            put("cat", sanctuaryCategory(c))
            put("pinned_id", pinnedAyahId(c) ?: "")
            put("favs", JSONArray(favoriteAyahIds(c)))
        })

        root.put("grid_cols", gridColumns(c))
        root.put("show_labels", showLabels(c))
        root.put("frame_3p", frameThirdParty(c))
        root.put("dt_action", doubleTapAction(c))
        root.put("pinned_desktop", JSONArray(pinnedDesktopPackages(c)))
        root.put("dock_pkgs", JSONArray(dockPackages(c)))
        root.put("hidden_pkgs", JSONArray(hiddenPackages(c)))
        val fArr = try {
            JSONArray(p.getString("folders_json", null) ?: run {
                saveFolders(c, folders(c))
                p.getString("folders_json", "[]")
            })
        } catch (_: Exception) {
            JSONArray()
        }
        root.put("folders", fArr)
        return root.toString(2)
    }

    fun importBackupJson(c: Context, jsonStr: String): Boolean = try {
        val root = JSONObject(jsonStr)
        WallpaperEngine.setCurrentStyle(c, root.optString("wp_style", WallpaperEngine.STYLE_GIRIH))
        root.optJSONObject("wp_options")?.let { o ->
            WallpaperEngine.saveOptions(
                c,
                WallpaperEngine.WallpaperOptions(
                    palette = o.optString("palette", WallpaperEngine.PALETTE_EMERALD),
                    patternSubtlety = o.optDouble("subtlety", 1.0).toFloat().coerceIn(0f, 1f),
                    lockSafeZone = o.optBoolean("lock_safe", false),
                    calligraphy = o.optString("calligraphy", WallpaperEngine.CALLIGRAPHY_NONE),
                    parallax = o.optBoolean("parallax", true)
                )
            )
        }
        root.optJSONObject("widget_options")?.let { wo ->
            val ed = Sahl.prefs(c).edit()
            val keys = wo.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                when (k) {
                    "w_style_theme" -> ed.putString(k, wo.optString(k, "dark"))
                    "w_style_alpha" -> ed.putInt(k, wo.optInt(k, 92).coerceIn(0, 100))
                    else -> if (k.startsWith("w_")) ed.putBoolean(k, wo.optBoolean(k, true))
                }
            }
            ed.apply()
        }
        root.optJSONObject("icon_styler")?.let { ic ->
            SahlThemeShortcuts.setDefaultShowLabel(c, ic.optBoolean("show_label", true))
            SahlThemeShortcuts.setDefaultIconStyle(c, ic.optInt("style_mode", SahlThemeShortcuts.ICON_STYLE_FILL))
            SahlThemeShortcuts.setDefaultIconShape(c, ic.optInt("shape", SahlThemeShortcuts.ICON_SHAPE_SQUIRCLE))
            SahlThemeShortcuts.setDefaultDockableMode(c, ic.optBoolean("dockable", false))
        }
        root.optJSONObject("sanctuary")?.let { sc ->
            setSanctuaryCategory(c, sc.optString("cat", CAT_ALL))
            val pId = sc.optString("pinned_id", "")
            setPinnedAyahId(c, pId.ifBlank { null })
            sc.optJSONArray("favs")?.let { arr ->
                Sahl.prefs(c).edit().putString("fav_ayah_ids", arr.toString()).apply()
            }
        }
        setGridColumns(c, root.optInt("grid_cols", 4))
        setShowLabels(c, root.optBoolean("show_labels", true))
        setFrameThirdParty(c, root.optBoolean("frame_3p", true))
        setDoubleTapAction(c, root.optString("dt_action", "search"))
        root.optJSONArray("pinned_desktop")?.let {
            val l = ArrayList<String>()
            for (i in 0 until it.length()) l.add(it.getString(i))
            savePinnedDesktopPackages(c, l)
        }
        root.optJSONArray("dock_pkgs")?.let {
            val l = ArrayList<String>()
            for (i in 0 until it.length()) l.add(it.getString(i))
            saveDockPackages(c, l)
        }
        root.optJSONArray("hidden_pkgs")?.let {
            val s = LinkedHashSet<String>()
            for (i in 0 until it.length()) s.add(it.getString(i))
            saveHiddenPackages(c, s)
        }
        root.optJSONArray("folders")?.let {
            if (it.length() > 0) Sahl.prefs(c).edit().putString("folders_json", it.toString()).apply()
        }
        true
    } catch (_: Exception) {
        false
    }
}
