package com.shahin.music;

import java.util.HashMap;
import java.util.Map;

/** UI language table. English is the primary/default language; the key of
 *  every entry is the English string itself, so untranslated strings fall
 *  back to English. Song titles and artist names are never translated. */
public class I18n {
    public static final String[] CODES = {"en", "bn", "hi", "es", "fr", "de", "ar"};
    public static final String[] NATIVE_NAMES = {
            "English", "বাংলা", "हिन्दी", "Español", "Français", "Deutsch", "العربية"};
    private static String current = "en";
    private static final Map<String, String[]> TABLE = new HashMap<>();

    public static void set(String code) {
        current = "en";
        for (String c : CODES) if (c.equals(code)) current = code;
    }
    public static String code() { return current; }
    public static String nativeName() {
        for (int i = 0; i < CODES.length; i++)
            if (CODES[i].equals(current)) return NATIVE_NAMES[i];
        return NATIVE_NAMES[0];
    }
    public static String t(String english) {
        if (english == null || current.equals("en")) return english;
        String[] row = TABLE.get(english);
        if (row == null) return english;
        int idx = 0;
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(current)) idx = i - 1;
        if (idx < 0 || idx >= row.length || row[idx] == null) return english;
        return row[idx];
    }
    private static void put(String en, String bn, String hi, String es,
                            String fr, String de, String ar) {
        TABLE.put(en, new String[]{bn, hi, es, fr, de, ar});
    }
    static {
        // navigation / home
        put("Home", "হোম", "होम", "Inicio", "Accueil", "Start", "الرئيسية");
        put("Library", "লাইব্রেরি", "लाइब्रेरी", "Biblioteca", "Bibliothèque", "Bibliothek", "المكتبة");
        put("Explore", "এক্সপ্লোর", "एक्सप्लोर", "Explorar", "Explorer", "Entdecken", "استكشاف");
        put("Albums", "অ্যালবাম", "एल्बम", "Álbumes", "Albums", "Alben", "الألبومات");
        put("Settings", "সেটিংস", "सेटिंग्स", "Ajustes", "Réglages", "Einstellungen", "الإعدادات");
        put("Enjoy your music", "তোমার গান উপভোগ করো", "अपने संगीत का आनंद लें", "Disfruta tu música", "Profite de ta musique", "Genieße deine Musik", "استمتع بموسيقاك");
        put("All", "সব", "सभी", "Todo", "Tout", "Alle", "الكل");
        put("New Release", "নতুন", "नया", "Novedades", "Nouveautés", "Neu", "جديد");
        put("Trending", "ট্রেন্ডিং", "ट्रेंडिंग", "Tendencias", "Tendances", "Trends", "الرائج");
        put("Top", "টপ", "टॉप", "Top", "Top", "Top", "الأفضل");
        put("Curated & trending", "বাছাই করা ও ট্রেন্ডিং", "चुना हुआ और ट्रेंडिंग", "Selección y tendencias", "Sélection et tendances", "Ausgewählt & im Trend", "مختارات ورائج");
        put("Discover weekly", "সাপ্তাহিক আবিষ্কার", "साप्ताहिक खोज", "Descubrimiento semanal", "Découverte hebdo", "Wöchentlich entdecken", "اكتشاف الأسبوع");
        put("The original slow instrumental\nbest playlists.",
                "আসল ধীর ইন্সট্রুমেন্টাল\nসেরা প্লেলিস্ট।", "असली धीमा इंस्ट्रुमेंटल\nबेहतरीन प्लेलिस्ट।",
                "Las mejores listas\ninstrumentales lentas.", "Les meilleures playlists\ninstrumentales lentes.",
                "Die besten langsamen\nInstrumental-Playlists.", "أفضل قوائم الموسيقى\nالهادئة الأصلية.");
        put("Top daily playlists", "প্রতিদিনের সেরা প্লেলিস্ট", "रोज़ की टॉप प्लेलिस्ट", "Listas diarias top", "Playlists du jour", "Top-Playlists des Tages", "أفضل قوائم اليوم");
        put("See all", "সব দেখো", "सभी देखें", "Ver todo", "Tout voir", "Alle anzeigen", "عرض الكل");
        put("See All", "সব দেখো", "सभी देखें", "Ver todo", "Tout voir", "Alle anzeigen", "عرض الكل");
        put("All songs", "সব গান", "सभी गाने", "Todas las canciones", "Toutes les chansons", "Alle Songs", "كل الأغاني");
        put("Top tracks", "সেরা গান", "टॉप ट्रैक", "Temas top", "Titres top", "Top-Titel", "أفضل الأغاني");
        put("Top Tracks", "সেরা গান", "टॉप ट्रैक", "Temas top", "Titres top", "Top-Titel", "أفضل الأغاني");
        put("Chill Vibes", "শান্ত আবহ", "शांत माहौल", "Ambiente chill", "Ambiance chill", "Chill Vibes", "أجواء هادئة");
        put("Slow down, breathe", "ধীরে, নিঃশ্বাস নাও", "धीरे, साँस लो", "Relájate y respira", "Ralentis, respire", "Entspann dich", "اهدأ وتنفس");
        put("Most loved right now", "এখন সবচেয়ে প্রিয়", "अभी सबसे पसंदीदा", "Lo más querido ahora", "Les plus aimés", "Gerade am beliebtesten", "الأكثر حباً الآن");
        put("For this hour", "এই সময়ের জন্য", "इस घंटे के लिए", "Para esta hora", "Pour cette heure", "Für diese Stunde", "لهذه الساعة");
        put("Search songs, artists...", "গান, শিল্পী খোঁজো...", "गाने, कलाकार खोजें...", "Buscar canciones, artistas...", "Rechercher chansons, artistes...", "Songs, Künstler suchen...", "ابحث عن الأغاني والفنانين...");
        put("Search your music", "তোমার গান খোঁজো", "अपना संगीत खोजें", "Busca tu música", "Rechercher ta musique", "Deine Musik suchen", "ابحث في موسيقاك");
        put("Good Morning", "সুপ্রভাত", "सुप्रभात", "Buenos días", "Bonjour", "Guten Morgen", "صباح الخير");
        put("Good Afternoon", "শুভ অপরাহ্ণ", "शुभ दोपहर", "Buenas tardes", "Bon après-midi", "Guten Tag", "طاب يومك");
        put("Good Evening", "শুভ সন্ধ্যা", "शुभ संध्या", "Buenas tardes", "Bonsoir", "Guten Abend", "مساء الخير");
        put("Good Night", "শুভ রাত্রি", "शुभ रात्रि", "Buenas noches", "Bonne nuit", "Gute Nacht", "تصبح على خير");
        put("Your music, your way", "তোমার গান, তোমার মতো করে", "आपका संगीत, आपके तरीके से", "Tu música, a tu manera", "Ta musique, à ta façon", "Deine Musik, dein Stil", "موسيقاك على طريقتك");
        // library
        put("My Library", "আমার লাইব্রেরি", "मेरी लाइब्रेरी", "Mi biblioteca", "Ma bibliothèque", "Meine Bibliothek", "مكتبتي");
        put("Playlists", "প্লেলিস্ট", "प्लेलिस्ट", "Listas", "Playlists", "Playlists", "قوائم التشغيل");
        put("Songs", "গান", "गाने", "Canciones", "Chansons", "Songs", "الأغاني");
        put("Artists", "শিল্পী", "कलाकार", "Artistas", "Artistes", "Künstler", "الفنانون");
        put("Create New Playlist", "নতুন প্লেলিস্ট বানাও", "नई प्लेलिस्ट बनाएं", "Crear lista nueva", "Créer une playlist", "Neue Playlist erstellen", "إنشاء قائمة جديدة");
        put("Build your own collection", "নিজের কালেকশন বানাও", "अपना संग्रह बनाएं", "Crea tu colección", "Crée ta collection", "Eigene Sammlung erstellen", "ابنِ مجموعتك الخاصة");
        put("Favorites", "পছন্দের", "पसंदीदा", "Favoritos", "Favoris", "Favoriten", "المفضلة");
        put("Favourite", "পছন্দের", "पसंदीदा", "Favoritos", "Favoris", "Favoriten", "المفضلة");
        put("History", "ইতিহাস", "इतिहास", "Historial", "Historique", "Verlauf", "السجل");
        put("Recent history", "সাম্প্রতিক ইতিহাস", "हाल का इतिहास", "Historial reciente", "Historique récent", "Letzter Verlauf", "السجل الأخير");
        put("Downloads", "ডাউনলোড", "डाउनलोड", "Descargas", "Téléchargements", "Downloads", "التنزيلات");
        put("Folders", "ফোল্ডার", "फ़ोल्डर", "Carpetas", "Dossiers", "Ordner", "المجلدات");
        put("Song", "গান", "गाना", "Canción", "Chanson", "Song", "أغنية");
        put("songs", "গান", "गाने", "canciones", "chansons", "Songs", "أغاني");
        put("albums", "অ্যালবাম", "एल्बम", "álbumes", "albums", "Alben", "ألبومات");
        put("artists", "শিল্পী", "कलाकार", "artistas", "artistes", "Künstler", "فنانين");
        put("playlists", "প্লেলিস্ট", "प्लेलिस्ट", "listas", "playlists", "Playlists", "قوائم");
        put("folders", "ফোল্ডার", "फ़ोल्डर", "carpetas", "dossiers", "Ordner", "مجلدات");
        put("By Duo Music", "Duo Music-এর", "Duo Music द्वारा", "Por Duo Music", "Par Duo Music", "Von Duo Music", "بواسطة Duo Music");
        put("Play all", "সব চালাও", "सभी चलाएं", "Reproducir todo", "Tout lire", "Alle abspielen", "تشغيل الكل");
        put("Shuffle", "শাফল", "शफ़ल", "Aleatorio", "Aléatoire", "Zufällig", "خلط");
        put("Shuffle play", "শাফল চালাও", "शफ़ल चलाएं", "Reproducir aleatorio", "Lecture aléatoire", "Zufällig abspielen", "تشغيل مخلوط");
        put("Add songs", "গান যোগ করো", "गाने जोड़ें", "Añadir canciones", "Ajouter des chansons", "Songs hinzufügen", "إضافة أغاني");
        put("No songs here yet.", "এখানে এখনো কোনো গান নাই।", "यहाँ अभी कोई गाना नहीं है।", "Aún no hay canciones aquí.", "Aucune chanson ici pour le moment.", "Hier sind noch keine Songs.", "لا توجد أغاني هنا بعد.");
        put("No songs found on this phone.\nAdd music and tap Scan media.",
                "ফোনে কোনো গান পাওয়া যায়নি।\nগান যোগ করে Scan media চাপ দাও।",
                "इस फ़ोन पर कोई गाना नहीं मिला।\nसंगीत जोड़कर Scan media दबाएं।",
                "No se encontraron canciones.\nAñade música y toca Escanear.",
                "Aucune chanson sur ce téléphone.\nAjoute de la musique et touche Scanner.",
                "Keine Songs auf diesem Handy.\nMusik hinzufügen und Scannen tippen.",
                "لم يتم العثور على أغاني.\nأضف موسيقى واضغط فحص.");
        put("Scan media", "মিডিয়া স্ক্যান", "मीडिया स्कैन", "Escanear medios", "Scanner les médias", "Medien scannen", "فحص الوسائط");
        put("No songs found.", "কোনো গান পাওয়া যায়নি।", "कोई गाना नहीं मिला।", "No se encontraron canciones.", "Aucune chanson trouvée.", "Keine Songs gefunden.", "لم يتم العثور على أغاني.");
        put("No albums found.", "কোনো অ্যালবাম পাওয়া যায়নি।", "कोई एल्बम नहीं मिला।", "No se encontraron álbumes.", "Aucun album trouvé.", "Keine Alben gefunden.", "لم يتم العثور على ألبومات.");
        put("No artists found.", "কোনো শিল্পী পাওয়া যায়নি।", "कोई कलाकार नहीं मिला।", "No se encontraron artistas.", "Aucun artiste trouvé.", "Keine Künstler gefunden.", "لم يتم العثور على فنانين.");
        put("No folders found.", "কোনো ফোল্ডার পাওয়া যায়নি।", "कोई फ़ोल्डर नहीं मिला।", "No se encontraron carpetas.", "Aucun dossier trouvé.", "Keine Ordner gefunden.", "لم يتم العثور على مجلدات.");
        // explore / mixes
        put("Most played", "সবচেয়ে বেশি বাজানো", "सबसे ज़्यादा बजाया", "Más reproducidos", "Les plus écoutés", "Am meisten gespielt", "الأكثر تشغيلاً");
        put("Daily mixes", "প্রতিদিনের মিক্স", "रोज़ के मिक्स", "Mezclas diarias", "Mix quotidiens", "Tägliche Mixe", "خلطات يومية");
        put("From your routines", "তোমার রুটিন থেকে", "आपकी दिनचर्या से", "De tus rutinas", "De tes routines", "Aus deinen Routinen", "من روتينك");
        put("On repeat", "বারবার বাজছে", "रिपीट पर", "En repetición", "En boucle", "Auf Wiederholung", "قيد التكرار");
        put("Recently added songs", "সদ্য যোগ করা গান", "हाल में जोड़े गाने", "Añadidas recientemente", "Ajoutées récemment", "Kürzlich hinzugefügt", "أضيفت مؤخراً");
        put("Recently played albums", "সদ্য বাজানো অ্যালবাম", "हाल में बजाए एल्बम", "Álbumes recientes", "Albums récents", "Kürzlich gespielte Alben", "ألبومات حديثة");
        put("Recent Artists", "সাম্প্রতিক শিল্পী", "हाल के कलाकार", "Artistas recientes", "Artistes récents", "Letzte Künstler", "فنانون حديثون");
        put("Listening stats", "শোনার পরিসংখ্যান", "सुनने के आँकड़े", "Estadísticas", "Statistiques d'écoute", "Hörstatistik", "إحصائيات الاستماع");
        put("YOUR LIBRARY", "তোমার লাইব্রেরি", "आपकी लाइब्रेरी", "TU BIBLIOTECA", "TA BIBLIOTHÈQUE", "DEINE BIBLIOTHEK", "مكتبتك");
        put("PLAYS", "বাজানো", "प्ले", "REPRODUCCIONES", "ÉCOUTES", "WIEDERGABEN", "تشغيل");
        put("LISTENED", "শোনা হয়েছে", "सुना गया", "ESCUCHADO", "ÉCOUTÉ", "GEHÖRT", "تم الاستماع");
        put("EXPLORED", "খুঁজে দেখা", "खोजा गया", "EXPLORADO", "EXPLORÉ", "ENTDECKT", "تم الاستكشاف");
        put("TOP TRACK", "সেরা গান", "टॉप ट्रैक", "TEMA TOP", "TITRE TOP", "TOP-TITEL", "أفضل أغنية");
        put("FOR THIS HOUR", "এই সময়ের জন্য", "इस घंटे के लिए", "PARA ESTA HORA", "POUR CETTE HEURE", "FÜR DIESE STUNDE", "لهذه الساعة");
        put("TUNED TO RIGHT NOW", "এখনকার মুডে", "अभी के मूड में", "PARA ESTE MOMENTO", "POUR MAINTENANT", "FÜR JETZT", "لهذه اللحظة");
        put("FROM YOUR PAST", "তোমার অতীত থেকে", "आपके अतीत से", "DE TU PASADO", "DE TON PASSÉ", "AUS DEINER VERGANGENHEIT", "من ماضيك");
        put("Rediscover", "আবার খুঁজে পাও", "फिर खोजें", "Redescubrir", "Redécouvrir", "Wiederentdecken", "إعادة اكتشاف");
        put("Morning\nMix", "সকালের\nমিক্স", "सुबह\nमिक्स", "Mix de\nmañana", "Mix du\nmatin", "Morgen-\nMix", "خلطة\nالصباح");
        put("Afternoon\nMix", "বিকেলের\nমিক্স", "दोपहर\nमिक्स", "Mix de\ntarde", "Mix d'après-\nmidi", "Nachmittags-\nMix", "خلطة\nالعصر");
        put("Evening\nMix", "সন্ধ্যার\nমিক্স", "शाम\nमिक्स", "Mix de\nnoche", "Mix du\nsoir", "Abend-\nMix", "خلطة\nالمساء");
        put("Late Night\nMix", "গভীর রাতের\nমিক্স", "देर रात\nमिक्स", "Mix de\nmadrugada", "Mix de\nnuit", "Nacht-\nMix", "خلطة\nالليل");
        put("For You\nNow", "তোমার জন্য\nএখন", "आपके लिए\nअभी", "Para ti\nahora", "Pour toi\nmaintenant", "Für dich\njetzt", "لك\nالآن");
        put("Sunday", "রবিবার", "रविवार", "Domingo", "Dimanche", "Sonntag", "الأحد");
        put("Monday", "সোমবার", "सोमवार", "Lunes", "Lundi", "Montag", "الاثنين");
        put("Tuesday", "মঙ্গলবার", "मंगलवार", "Martes", "Mardi", "Dienstag", "الثلاثاء");
        put("Wednesday", "বুধবার", "बुधवार", "Miércoles", "Mercredi", "Mittwoch", "الأربعاء");
        put("Thursday", "বৃহস্পতিবার", "गुरुवार", "Jueves", "Jeudi", "Donnerstag", "الخميس");
        put("Friday", "শুক্রবার", "शुक्रवार", "Viernes", "Vendredi", "Freitag", "الجمعة");
        put("Saturday", "শনিবার", "शनिवार", "Sábado", "Samedi", "Samstag", "السبت");
        put("Morning", "সকাল", "सुबह", "Mañana", "Matin", "Morgen", "الصباح");
        put("Afternoon", "বিকেল", "दोपहर", "Tarde", "Après-midi", "Nachmittag", "العصر");
        put("Evening", "সন্ধ্যা", "शाम", "Noche", "Soir", "Abend", "المساء");
        put("Night", "রাত", "रात", "Noche", "Nuit", "Nacht", "الليل");
        put("Pop", "পপ", "पॉप", "Pop", "Pop", "Pop", "بوب");
        put("Chill", "শান্ত", "शांत", "Chill", "Chill", "Chill", "هادئ");
        put("Workout", "ওয়ার্কআউট", "वर्कआउट", "Entrenamiento", "Sport", "Workout", "تمرين");
        put("Party", "পার্টি", "पार्टी", "Fiesta", "Fête", "Party", "حفلة");
        put("Focus", "মনোযোগ", "फ़ोकस", "Concentración", "Concentration", "Fokus", "تركيز");
        // premium
        put("Premium", "প্রিমিয়াম", "प्रीमियम", "Premium", "Premium", "Premium", "بريميوم");
        put("Duo Music Premium", "Duo Music প্রিমিয়াম", "Duo Music प्रीमियम", "Duo Music Premium", "Duo Music Premium", "Duo Music Premium", "Duo Music بريميوم");
        put("Everything unlocked, free forever.\nNo paywall, no ads, open source.",
                "সব আনলক, চিরদিন ফ্রি।\nকোনো পেওয়াল নেই, বিজ্ঞাপন নেই, ওপেন সোর্স।",
                "सब अनलॉक, हमेशा मुफ़्त।\nकोई पेवॉल नहीं, विज्ञापन नहीं, ओपन सोर्स।",
                "Todo desbloqueado, gratis para siempre.\nSin paywall, sin anuncios, código abierto.",
                "Tout débloqué, gratuit pour toujours.\nSans paywall, sans pub, open source.",
                "Alles freigeschaltet, für immer gratis.\nKeine Paywall, keine Werbung, Open Source.",
                "كل شيء مفتوح، مجاناً للأبد.\nبدون دفع، بدون إعلانات، مفتوح المصدر.");
        put("Equalizer", "ইকুয়ালাইজার", "इक्वलाइज़र", "Ecualizador", "Égaliseur", "Equalizer", "المعادل");
        put("5-band EQ, presets, bass & virtualizer", "৫-ব্যান্ড EQ, প্রিসেট, বেস ও ভার্চুয়ালাইজার", "5-बैंड EQ, प्रीसेट, बेस और वर्चुअलाइज़र", "EQ de 5 bandas, presets, graves", "EQ 5 bandes, presets, basses", "5-Band-EQ, Presets, Bass", "معادل 5 نطاقات وإعدادات");
        put("Speed & pitch", "স্পিড ও পিচ", "स्पीड और पिच", "Velocidad y tono", "Vitesse et hauteur", "Tempo & Tonhöhe", "السرعة وطبقة الصوت");
        put("Voice change for every song", "প্রতিটি গানে ভয়েস বদল", "हर गाने में आवाज़ बदलें", "Cambio de voz en cada canción", "Changement de voix", "Stimmänderung für jeden Song", "تغيير الصوت لكل أغنية");
        put("Themes & Colors", "থিম ও রঙ", "थीम और रंग", "Temas y colores", "Thèmes et couleurs", "Themes & Farben", "السمات والألوان");
        put("Liquid Glass, dark, mint, white + presets", "লিকুইড গ্লাস, ডার্ক, মিন্ট, হোয়াইট + প্রিসেট", "लिक्विड ग्लास, डार्क, मिंट, व्हाइट + प्रीसेट", "Liquid Glass, oscuro, menta, blanco", "Liquid Glass, sombre, menthe, blanc", "Liquid Glass, dunkel, Mint, Weiß", "زجاج سائل، داكن، نعناعي، أبيض");
        put("plays so far", "বার বাজানো হয়েছে", "बार बजाया गया", "reproducciones", "écoutes", "Wiedergaben", "مرة تشغيل");
        put("Backup & restore", "ব্যাকআপ ও রিস্টোর", "बैकअप और रिस्टोर", "Copia y restauración", "Sauvegarde et restauration", "Backup & Wiederherstellung", "النسخ والاستعادة");
        put("Playlists, favourites and history", "প্লেলিস্ট, পছন্দের ও ইতিহাস", "प्लेलिस्ट, पसंदीदा और इतिहास", "Listas, favoritos e historial", "Playlists, favoris et historique", "Playlists, Favoriten und Verlauf", "القوائم والمفضلة والسجل");
        put("About developer", "ডেভেলপার সম্পর্কে", "डेवलपर के बारे में", "Sobre el desarrollador", "À propos du développeur", "Über den Entwickler", "عن المطور");
        // now playing / playback
        put("Now Playing", "এখন বাজছে", "अभी बज रहा है", "Reproduciendo", "Lecture en cours", "Wiedergabe", "قيد التشغيل");
        put("All Tracks", "সব ট্র্যাক", "सभी ट्रैक", "Todas las pistas", "Toutes les pistes", "Alle Titel", "كل المسارات");
        put("Queue", "কিউ", "क्यू", "Cola", "File d'attente", "Warteschlange", "قائمة الانتظار");
        put("Playing queue", "বাজানোর কিউ", "प्लेइंग क्यू", "Cola de reproducción", "File de lecture", "Wiedergabeliste", "قائمة التشغيل");
        put("Lyrics", "লিরিক্স", "गीत", "Letra", "Paroles", "Songtext", "كلمات الأغنية");
        put("Tap for full lyrics", "পুরো লিরিক্সের জন্য চাপ দাও", "पूरे गीत के लिए टैप करें", "Toca para ver la letra", "Touche pour les paroles", "Tippen für Songtext", "اضغط لعرض الكلمات");
        put("Lyrics not available offline for this song.",
                "এই গানের লিরিক্স অফলাইনে পাওয়া যায়নি।", "इस गाने के बोल ऑफ़लाइन उपलब्ध नहीं हैं।",
                "Letra no disponible sin conexión.", "Paroles non disponibles hors ligne.",
                "Songtext offline nicht verfügbar.", "كلمات الأغنية غير متاحة دون اتصال.");
        put("Song details are shown below.", "গানের বিবরণ নিচে দেওয়া আছে।", "गाने का विवरण नीचे है।", "Detalles de la canción abajo.", "Détails ci-dessous.", "Songdetails unten.", "تفاصيل الأغنية بالأسفل.");
        put("Repeat", "রিপিট", "रिपीट", "Repetir", "Répéter", "Wiederholen", "تكرار");
        put("Off", "বন্ধ", "बंद", "Desactivado", "Désactivé", "Aus", "إيقاف");
        put("On", "চালু", "चालू", "Activado", "Activé", "Ein", "تشغيل");
        put("One", "একটি", "एक", "Una", "Un", "Eins", "واحدة");
        put("Shuffle on", "শাফল চালু", "शफ़ल चालू", "Aleatorio activado", "Aléatoire activé", "Zufällig ein", "تم تفعيل الخلط");
        put("Shuffle off", "শাফল বন্ধ", "शफ़ल बंद", "Aleatorio desactivado", "Aléatoire désactivé", "Zufällig aus", "تم إيقاف الخلط");
        put("Volume", "ভলিউম", "वॉल्यूम", "Volumen", "Volume", "Lautstärke", "مستوى الصوت");
        put("Sleep timer", "স্লিপ টাইমার", "स्लीप टाइमर", "Temporizador", "Minuterie", "Sleep-Timer", "مؤقت النوم");
        put("Share", "শেয়ার", "साझा करें", "Compartir", "Partager", "Teilen", "مشاركة");
        put("Details", "বিবরণ", "विवरण", "Detalles", "Détails", "Details", "التفاصيل");
        put("Play a song first", "আগে একটা গান চালাও", "पहले एक गाना चलाएं", "Reproduce una canción primero", "Lance d'abord une chanson", "Zuerst einen Song abspielen", "شغّل أغنية أولاً");
        put("Queue is empty, play a song first", "কিউ খালি, আগে একটা গান চালাও", "क्यू खाली है, पहले गाना चलाएं", "La cola está vacía", "La file est vide", "Warteschlange leer", "القائمة فارغة، شغّل أغنية أولاً");
        put("No songs", "গান নাই", "कोई गाना नहीं", "Sin canciones", "Aucune chanson", "Keine Songs", "لا أغاني");
        put("Added to Favorites", "পছন্দেরে যোগ হলো", "पसंदीदा में जोड़ा गया", "Añadido a favoritos", "Ajouté aux favoris", "Zu Favoriten hinzugefügt", "أضيف إلى المفضلة");
        put("Removed from Favorites", "পছন্দের থেকে বাদ গেল", "पसंदीदा से हटाया गया", "Eliminado de favoritos", "Retiré des favoris", "Aus Favoriten entfernt", "أزيل من المفضلة");
        put("Add to Favorites", "পছন্দেরে যোগ করো", "पसंदीदा में जोड़ें", "Añadir a favoritos", "Ajouter aux favoris", "Zu Favoriten hinzufügen", "إضافة إلى المفضلة");
        put("Remove from Favorites", "পছন্দের থেকে বাদ দাও", "पसंदीदा से हटाएं", "Quitar de favoritos", "Retirer des favoris", "Aus Favoriten entfernen", "إزالة من المفضلة");
        put("Add to playlist", "প্লেলিস্টে যোগ করো", "प्लेलिस्ट में जोड़ें", "Añadir a lista", "Ajouter à la playlist", "Zur Playlist hinzufügen", "إضافة إلى القائمة");
        put("Added to playlist", "প্লেলিস্টে যোগ হলো", "प्लेलिस्ट में जोड़ा गया", "Añadido a la lista", "Ajouté à la playlist", "Zur Playlist hinzugefügt", "أضيف إلى القائمة");
        put("Remove from this playlist", "এই প্লেলিস্ট থেকে বাদ দাও", "इस प्लेलिस्ट से हटाएं", "Quitar de esta lista", "Retirer de cette playlist", "Aus dieser Playlist entfernen", "إزالة من هذه القائمة");
        put("Play", "চালাও", "चलाएं", "Reproducir", "Lire", "Abspielen", "تشغيل");
        put("Open", "খোলো", "खोलें", "Abrir", "Ouvrir", "Öffnen", "فتح");
        put("Artist", "শিল্পী", "कलाकार", "Artista", "Artiste", "Künstler", "الفنان");
        put("Album", "অ্যালবাম", "एल्बम", "Álbum", "Album", "Album", "الألبوم");
        put("Duration", "সময়কাল", "अवधि", "Duración", "Durée", "Dauer", "المدة");
        put("Folder", "ফোল্ডার", "फ़ोल्डर", "Carpeta", "Dossier", "Ordner", "المجلد");
        put("Plays", "বাজানো", "प्ले", "Reproducciones", "Écoutes", "Wiedergaben", "مرات التشغيل");
        put("Path", "পথ", "पथ", "Ruta", "Chemin", "Pfad", "المسار");
        put("Offline", "অফলাইন", "ऑफ़लाइन", "Sin conexión", "Hors ligne", "Offline", "غير متصل");
        put("Previous", "আগের গান", "पिछला", "Anterior", "Précédent", "Zurück", "السابق");
        put("Next", "পরের গান", "अगला", "Siguiente", "Suivant", "Weiter", "التالي");
        put("Unknown", "অজানা", "अज्ञात", "Desconocido", "Inconnu", "Unbekannt", "غير معروف");
        put("Unknown Artist", "অজানা শিল্পী", "अज्ञात कलाकार", "Artista desconocido", "Artiste inconnu", "Unbekannter Künstler", "فنان غير معروف");
        // settings
        put("Language", "ভাষা", "भाषा", "Idioma", "Langue", "Sprache", "اللغة");
        put("LOOK & FEEL", "লুক ও ফিল", "लुक और फ़ील", "APARIENCIA", "APPARENCE", "AUSSEHEN", "المظهر");
        put("CONTENT", "কনটেন্ট", "सामग्री", "CONTENIDO", "CONTENU", "INHALT", "المحتوى");
        put("PLAYBACK", "প্লেব্যাক", "प्लेबैक", "REPRODUCCIÓN", "LECTURE", "WIEDERGABE", "التشغيل");
        put("APP", "অ্যাপ", "ऐप", "APP", "APP", "APP", "التطبيق");
        put("Find a setting", "সেটিং খোঁজো", "सेटिंग खोजें", "Buscar ajuste", "Rechercher un réglage", "Einstellung suchen", "ابحث عن إعداد");
        put("No setting with that name.", "এই নামে কোনো সেটিং নাই।", "इस नाम की कोई सेटिंग नहीं।", "Ningún ajuste con ese nombre.", "Aucun réglage de ce nom.", "Keine Einstellung mit diesem Namen.", "لا يوجد إعداد بهذا الاسم.");
        put("Tap to change mode", "মোড বদলাতে চাপ দাও", "मोड बदलने के लिए टैप करें", "Toca para cambiar el modo", "Touche pour changer de mode", "Tippen zum Moduswechsel", "اضغط لتغيير الوضع");
        put("Listening stats on Home", "হোমে শোনার পরিসংখ্যান", "होम पर सुनने के आँकड़े", "Estadísticas en Inicio", "Statistiques sur l'accueil", "Hörstatistik auf Start", "إحصائيات الاستماع في الرئيسية");
        put("Find songs on this phone again", "ফোনের গান আবার খোঁজো", "फ़ोन के गाने फिर खोजें", "Buscar canciones de nuevo", "Rechercher les chansons", "Songs erneut suchen", "ابحث عن الأغاني مجدداً");
        put("songs found", "টা গান পাওয়া গেছে", "गाने मिले", "canciones encontradas", "chansons trouvées", "Songs gefunden", "أغنية تم العثور عليها");
        put("Save playlists, favourites and history to a file", "প্লেলিস্ট, পছন্দের ও ইতিহাস ফাইলে রাখো", "प्लेलिस्ट, पसंदीदा और इतिहास फ़ाइल में रखें", "Guardar listas, favoritos e historial", "Enregistrer playlists, favoris et historique", "Playlists, Favoriten und Verlauf speichern", "حفظ القوائم والمفضلة والسجل في ملف");
        put("Reset settings", "সেটিংস রিসেট", "सेटिंग्स रीसेट", "Restablecer ajustes", "Réinitialiser les réglages", "Einstellungen zurücksetzen", "إعادة تعيين الإعدادات");
        put("Reset theme, equalizer and playback to defaults", "থিম, ইকুয়ালাইজার ও প্লেব্যাক ডিফল্ট করো", "थीम, इक्वलाइज़र और प्लेबैक डिफ़ॉल्ट करें", "Restablecer tema, ecualizador y reproducción", "Réinitialiser thème, égaliseur et lecture", "Theme, Equalizer und Wiedergabe zurücksetzen", "إعادة السمة والمعادل والتشغيل للافتراضي");
        put("Reset settings?", "সেটিংস রিসেট করবে?", "सेटिंग्स रीसेट करें?", "¿Restablecer ajustes?", "Réinitialiser les réglages ?", "Einstellungen zurücksetzen?", "إعادة تعيين الإعدادات؟");
        put("Theme, mode, language, equalizer, speed, pitch, shuffle and repeat will return to defaults. Playlists, favourites and history will stay.",
                "থিম, মোড, ভাষা, ইকুয়ালাইজার, স্পিড, পিচ, শাফল ও রিপিট ডিফল্ট হয়ে যাবে। প্লেলিস্ট, পছন্দের ও ইতিহাস থাকবে।",
                "थीम, मोड, भाषा, इक्वलाइज़र, स्पीड, पिच, शफ़ल और रिपीट डिफ़ॉल्ट हो जाएंगे। प्लेलिस्ट, पसंदीदा और इतिहास रहेगा।",
                "Tema, modo, idioma, ecualizador, velocidad, tono, aleatorio y repetición volverán a los valores predeterminados. Tus listas, favoritos e historial se quedan.",
                "Thème, mode, langue, égaliseur, vitesse, hauteur, aléatoire et répétition reviendront par défaut. Playlists, favoris et historique resteront.",
                "Theme, Modus, Sprache, Equalizer, Tempo, Tonhöhe, Zufällig und Wiederholen werden zurückgesetzt. Playlists, Favoriten und Verlauf bleiben.",
                "ستعود السمة والوضع واللغة والمعادل والسرعة والخلط والتكرار إلى الافتراضي. ستبقى القوائم والمفضلة والسجل.");
        put("Cancel", "বাতিল", "रद्द करें", "Cancelar", "Annuler", "Abbrechen", "إلغاء");
        put("Reset", "রিসেট", "रीसेट", "Restablecer", "Réinitialiser", "Zurücksetzen", "إعادة تعيين");
        put("Settings reset", "সেটিংস রিসেট হয়ে গেছে", "सेटिंग्स रीसेट हो गईं", "Ajustes restablecidos", "Réglages réinitialisés", "Einstellungen zurückgesetzt", "تمت إعادة التعيين");
        put("About", "সম্পর্কে", "के बारे में", "Acerca de", "À propos", "Über", "حول");
        put("Liquid Glass", "লিকুইড গ্লাস", "लिक्विड ग्लास", "Liquid Glass", "Liquid Glass", "Liquid Glass", "زجاج سائل");
        put("Liquid Glass Dark", "লিকুইড গ্লাস ডার্ক", "लिक्विड ग्लास डार्क", "Liquid Glass oscuro", "Liquid Glass sombre", "Liquid Glass Dunkel", "زجاج سائل داكن");
        put("Dark + Lime", "ডার্ক + লাইম", "डार्क + लाइम", "Oscuro + lima", "Sombre + citron", "Dunkel + Limette", "داكن + ليموني");
        put("Mint glass", "মিন্ট গ্লাস", "मिंट ग्लास", "Cristal menta", "Verre menthe", "Mint-Glas", "زجاج نعناعي");
        put("White", "সাদা", "सफ़ेद", "Blanco", "Blanc", "Weiß", "أبيض");
        put("Dark", "ডার্ক", "डार्क", "Oscuro", "Sombre", "Dunkel", "داكن");
        put("White mode", "সাদা মোড", "सफ़ेद मोड", "Modo blanco", "Mode blanc", "Weißer Modus", "الوضع الأبيض");
        put("Dark mode", "ডার্ক মোড", "डार्क मोड", "Modo oscuro", "Mode sombre", "Dunkler Modus", "الوضع الداكن");
        put("Mint", "মিন্ট", "मिंट", "Menta", "Menthe", "Mint", "نعناعي");
        put("Lime", "লাইম", "लाइम", "Lima", "Citron", "Limette", "ليموني");
        put("Glass", "গ্লাস", "ग्लास", "Cristal", "Verre", "Glas", "زجاج");
        put("Choose a mode, then tap a theme you like.",
                "একটা মোড বেছে নাও, তারপর পছন্দের থিম চাপ দাও।",
                "एक मोड चुनें, फिर पसंद की थीम दबाएं।",
                "Elige un modo y toca un tema.",
                "Choisis un mode, puis un thème.",
                "Modus wählen, dann ein Theme tippen.",
                "اختر وضعاً ثم اضغط سمة تعجبك.");
        put("SPECIAL THEMES", "বিশেষ থিম", "विशेष थीम", "TEMAS ESPECIALES", "THÈMES SPÉCIAUX", "SPEZIAL-THEMES", "سمات خاصة");
        put("Midnight Violet", "মিডনাইট ভায়োলেট", "मिडनाइट वायलेट", "Violeta medianoche", "Violet minuit", "Mitternachtsviolett", "بنفسجي منتصف الليل");
        put("Ocean", "মহাসাগর", "महासागर", "Océano", "Océan", "Ozean", "المحيط");
        put("Sunset", "সূর্যাস্ত", "सूर्यास्त", "Atardecer", "Coucher de soleil", "Sonnenuntergang", "الغروب");
        put("Forest", "বন", "जंगल", "Bosque", "Forêt", "Wald", "الغابة");
        put("Rose", "গোলাপ", "गुलाब", "Rosa", "Rose", "Rose", "وردي");
        put("Gold", "সোনালি", "सोना", "Dorado", "Or", "Gold", "ذهبي");
        // search
        put("Type a song, album or artist name.", "গান, অ্যালবাম বা শিল্পীর নাম লেখো।", "गाने, एल्बम या कलाकार का नाम लिखें।", "Escribe una canción, álbum o artista.", "Écris un titre, album ou artiste.", "Song, Album oder Künstler eingeben.", "اكتب اسم أغنية أو ألبوم أو فنان.");
        put("Nothing found.", "কিছু পাওয়া যায়নি।", "कुछ नहीं मिला।", "Nada encontrado.", "Rien trouvé.", "Nichts gefunden.", "لم يتم العثور على شيء.");
        // dialogs / playlists
        put("New playlist", "নতুন প্লেলিস্ট", "नई प्लेलिस्ट", "Nueva lista", "Nouvelle playlist", "Neue Playlist", "قائمة جديدة");
        put("Playlist name", "প্লেলিস্টের নাম", "प्लेलिस्ट का नाम", "Nombre de la lista", "Nom de la playlist", "Playlist-Name", "اسم القائمة");
        put("Create", "তৈরি করো", "बनाएं", "Crear", "Créer", "Erstellen", "إنشاء");
        put("Add", "যোগ করো", "जोड़ें", "Añadir", "Ajouter", "Hinzufügen", "إضافة");
        put("Enter a name", "নাম দাও", "नाम दें", "Escribe un nombre", "Entre un nom", "Name eingeben", "أدخل اسماً");
        put("A playlist with this name already exists", "এই নামে প্লেলিস্ট আগেই আছে", "इस नाम की प्लेलिस्ट पहले से है", "Ya existe una lista con este nombre", "Une playlist de ce nom existe déjà", "Playlist mit diesem Namen existiert bereits", "توجد قائمة بهذا الاسم");
        put("Playlist created: ", "প্লেলিস্ট তৈরি: ", "प्लेलिस्ट बनी: ", "Lista creada: ", "Playlist créée : ", "Playlist erstellt: ", "تم إنشاء القائمة: ");
        put("Delete playlist", "প্লেলিস্ট বাদ দাও", "प्लेलिस्ट हटाएं", "Eliminar lista", "Supprimer la playlist", "Playlist löschen", "حذف القائمة");
        put("Playlist deleted", "প্লেলিস্ট বাদ গেল", "प्लेलिस्ट हट गई", "Lista eliminada", "Playlist supprimée", "Playlist gelöscht", "حُذفت القائمة");
        put("No playlists yet. Create one first.", "এখনো কোনো প্লেলিস্ট নাই। আগে একটা বানাও।", "अभी कोई प्लेलिस्ट नहीं। पहले एक बनाएं।", "Aún no hay listas. Crea una primero.", "Aucune playlist. Crée-en une d'abord.", "Noch keine Playlists. Zuerst eine erstellen.", "لا قوائم بعد. أنشئ واحدة أولاً.");
        put("+  New playlist", "+  নতুন প্লেলিস্ট", "+  नई प्लेलिस्ट", "+  Nueva lista", "+  Nouvelle playlist", "+  Neue Playlist", "+  قائمة جديدة");
        put("songs added", "টা গান যোগ হলো", "गाने जोड़े गए", "canciones añadidas", "chansons ajoutées", "Songs hinzugefügt", "أغنية أضيفت");
        put("saved as playlist", "প্লেলিস্ট হিসেবে সেভ হলো", "प्लेलिस्ट के रूप में सहेजा गया", "guardado como lista", "enregistré comme playlist", "als Playlist gespeichert", "حُفظ كقائمة");
        put("songs added to Favorites", "টা গান পছন্দেরে যোগ হলো", "गाने पसंदीदा में जोड़े गए", "canciones añadidas a favoritos", "chansons ajoutées aux favoris", "Songs zu Favoriten hinzugefügt", "أغنية أضيفت إلى المفضلة");
        // about
        put("ABOUT", "সম্পর্কে", "के बारे में", "ACERCA DE", "À PROPOS", "ÜBER", "حول");
        put("Version 7.0", "ভার্সন ৭.০", "संस्करण 7.0", "Versión 7.0", "Version 7.0", "Version 7.0", "الإصدار 7.0");
        put("Free and open-source offline music player.",
                "ফ্রি ও ওপেন-সোর্স অফলাইন মিউজিক প্লেয়ার।",
                "मुफ़्त और ओपन-सोर्स ऑफ़लाइन म्यूज़िक प्लेयर।",
                "Reproductor de música sin conexión, gratis y de código abierto.",
                "Lecteur de musique hors ligne, gratuit et open source.",
                "Kostenloser Open-Source-Musikplayer für offline.",
                "مشغل موسيقى مجاني ومفتوح المصدر دون اتصال.");
        put("DEVELOPER", "ডেভেলপার", "डेवलपर", "DESARROLLADOR", "DÉVELOPPEUR", "ENTWICKLER", "المطور");
        put("Digital Marketing & Technology Expert",
                "ডিজিটাল মার্কেটিং ও টেকনোলজি এক্সপার্ট",
                "डिजिटल मार्केटिंग और टेक्नोलॉजी विशेषज्ञ",
                "Experto en marketing digital y tecnología",
                "Expert en marketing digital et technologie",
                "Experte für Digitalmarketing & Technologie",
                "خبير التسويق الرقمي والتقنية");
        put("CONNECT", "যোগাযোগ", "जुड़ें", "CONECTAR", "CONTACT", "VERBINDEN", "تواصل");
        put("Website", "ওয়েবসাইট", "वेबसाइट", "Sitio web", "Site web", "Webseite", "الموقع");
        put("Could not open link", "লিংক খোলা গেল না", "लिंक नहीं खुल सका", "No se pudo abrir el enlace", "Impossible d'ouvrir le lien", "Link konnte nicht geöffnet werden", "تعذر فتح الرابط");
        put("Duo Music is free and open source.\nMade with care.",
                "Duo Music ফ্রি ও ওপেন সোর্স।\nযত্নে বানানো।",
                "Duo Music मुफ़्त और ओपन सोर्स है।\nदेखभाल के साथ बनाया गया।",
                "Duo Music es gratis y de código abierto.\nHecho con cariño.",
                "Duo Music est gratuit et open source.\nFait avec soin.",
                "Duo Music ist kostenlos und Open Source.\nMit Sorgfalt gemacht.",
                "Duo Music مجاني ومفتوح المصدر.\nصُنع بعناية.");
        // equalizer
        put("EQUALIZER", "ইকুয়ালাইজার", "इक्वलाइज़र", "ECUALIZADOR", "ÉGALISEUR", "EQUALIZER", "المعادل");
        put("Now playing: ", "এখন বাজছে: ", "अभी बज रहा है: ", "Reproduciendo: ", "Lecture : ", "Wiedergabe: ", "قيد التشغيل: ");
        put("Play a song to hear the effect, or set it up now.",
                "গান চালালেই ইফেক্ট শুনতে পাবে, এখনই সেট করে রাখো।",
                "गाना चलाकर प्रभाव सुनें, या अभी सेट करें।",
                "Reproduce una canción para oír el efecto, o ajústalo ahora.",
                "Lance une chanson pour entendre l'effet, ou règle-le maintenant.",
                "Song abspielen, um den Effekt zu hören, oder jetzt einstellen.",
                "شغّل أغنية لسماع التأثير، أو اضبطه الآن.");
        put("PRESETS", "প্রিসেট", "प्रीसेट", "PREAJUSTES", "PRÉRÉGLAGES", "PRESETS", "الإعدادات المسبقة");
        put("Flat", "ফ্ল্যাট", "फ़्लैट", "Plano", "Plat", "Flach", "مسطح");
        put("Bass", "বেস", "बेस", "Graves", "Basses", "Bass", "الجهير");
        put("Treble", "ট্রেবল", "ट्रेबल", "Agudos", "Aigus", "Höhen", "الحدة");
        put("Vocal", "ভোকাল", "वोकल", "Voz", "Voix", "Gesang", "صوتي");
        put("Rock", "রক", "रॉक", "Rock", "Rock", "Rock", "روك");
        put("Classical", "ক্লাসিক্যাল", "शास्त्रीय", "Clásica", "Classique", "Klassik", "كلاسيكي");
        put("Dance", "ড্যান্স", "डांस", "Dance", "Dance", "Dance", "رقص");
        put("Custom", "কাস্টম", "कस्टम", "Personalizado", "Personnalisé", "Benutzerdefiniert", "مخصص");
        put("EFFECTS", "ইফেক্ট", "प्रभाव", "EFECTOS", "EFFETS", "EFFEKTE", "التأثيرات");
        put("Bass boost", "বেস বুস্ট", "बेस बूस्ट", "Refuerzo de graves", "Renfort des basses", "Bass-Boost", "تعزيز الجهير");
        put("Virtualizer (surround)", "ভার্চুয়ালাইজার (সারাউন্ড)", "वर्चुअलाइज़र (सराउंड)", "Virtualizador (envolvente)", "Virtualiseur (surround)", "Virtualizer (Surround)", "المحيطي الافتراضي");
        put("SPEED & PITCH", "স্পিড ও পিচ", "स्पीड और पिच", "VELOCIDAD Y TONO", "VITESSE ET HAUTEUR", "TEMPO & TONHÖHE", "السرعة وطبقة الصوت");
        put("Playback speed", "প্লেব্যাক স্পিড", "प्लेबैक स्पीड", "Velocidad de reproducción", "Vitesse de lecture", "Wiedergabetempo", "سرعة التشغيل");
        put("Pitch (voice change)", "পিচ (ভয়েস বদল)", "पिच (आवाज़ बदलें)", "Tono (cambio de voz)", "Hauteur (voix)", "Tonhöhe (Stimme)", "طبقة الصوت (تغيير الصوت)");
        put("Reset equalizer", "ইকুয়ালাইজার রিসেট", "इक्वलाइज़र रीसेट", "Restablecer ecualizador", "Réinitialiser l'égaliseur", "Equalizer zurücksetzen", "إعادة تعيين المعادل");
        put("Equalizer reset", "ইকুয়ালাইজার রিসেট হয়ে গেছে", "इक्वलाइज़र रीसेट हो गया", "Ecualizador restablecido", "Égaliseur réinitialisé", "Equalizer zurückgesetzt", "تمت إعادة تعيين المعادل");
        // backup
        put("Backup to file", "ফাইলে ব্যাকআপ", "फ़ाइल में बैकअप", "Copia a archivo", "Sauvegarder dans un fichier", "Backup in Datei", "نسخ إلى ملف");
        put("Restore from file", "ফাইল থেকে রিস্টোর", "फ़ाइल से रिस्टोर", "Restaurar desde archivo", "Restaurer depuis un fichier", "Aus Datei wiederherstellen", "استعادة من ملف");
        put("Backup saved", "ব্যাকআপ হয়ে গেছে", "बैकअप सहेजा गया", "Copia guardada", "Sauvegarde enregistrée", "Backup gespeichert", "حُفظ النسخ الاحتياطي");
        put("Backup failed", "ব্যাকআপ হয়নি", "बैकअप विफल", "Copia fallida", "Échec de la sauvegarde", "Backup fehlgeschlagen", "فشل النسخ الاحتياطي");
        put("Restore complete", "রিস্টোর হয়ে গেছে", "रिस्टोर पूरा हुआ", "Restauración completa", "Restauration terminée", "Wiederherstellung fertig", "اكتملت الاستعادة");
        put("This file is not a Duo Music backup", "এই ফাইলটা Duo Music ব্যাকআপ না", "यह फ़ाइल Duo Music बैकअप नहीं है", "Este archivo no es una copia de Duo Music", "Ce fichier n'est pas une sauvegarde Duo Music", "Diese Datei ist kein Duo-Music-Backup", "هذا الملف ليس نسخة Duo Music");
        put("Restore failed", "রিস্টোর হয়নি", "रिस्टोर विफल", "Restauración fallida", "Échec de la restauration", "Wiederherstellung fehlgeschlagen", "فشلت الاستعادة");
        // permission
        put("Duo Music needs permission to show the songs on your phone.\nAllow it and your music will list itself automatically.",
                "তোমার ফোনের গানগুলো দেখাতে permission লাগবে।\nPermission দিলে সব গান নিজে নিজে list হয়ে যাবে।",
                "आपके फ़ोन के गाने दिखाने के लिए अनुमति चाहिए।\nअनुमति दें और संगीत अपने आप सूचीबद्ध हो जाएगा।",
                "Duo Music necesita permiso para mostrar tus canciones.\nPermítelo y tu música se listará automáticamente.",
                "Duo Music a besoin d'une autorisation pour afficher tes chansons.\nAutorise-la et ta musique s'affichera automatiquement.",
                "Duo Music braucht Erlaubnis, um deine Songs zu zeigen.\nErlauben, und deine Musik listet sich automatisch.",
                "يحتاج Duo Music إلى إذن لعرض أغاني هاتفك.\nاسمح بذلك وستظهر موسيقاك تلقائياً.");
        put("Allow permission", "Permission দাও", "अनुमति दें", "Permitir", "Autoriser", "Erlauben", "السماح");
        put("minutes", "মিনিট", "मिनट", "minutos", "minutes", "Minuten", "دقيقة");
        put("Sleep timer off", "স্লিপ টাইমার বন্ধ", "स्लीप टाइमर बंद", "Temporizador desactivado", "Minuterie désactivée", "Sleep-Timer aus", "تم إيقاف مؤقت النوم");
        put("Music will pause in", "গান থামবে", "संगीत रुकेगा", "La música se pausará en", "La musique s'arrêtera dans", "Musik pausiert in", "ستتوقف الموسيقى بعد");
        put("Liquid Glass Light", "লিকুইড গ্লাস লাইট", "लिक्विड ग्लास लाइट", "Liquid Glass claro", "Liquid Glass clair", "Liquid Glass hell", "زجاج سائل فاتح");
        put("Liquid Glass Dark", "লিকুইড গ্লাস ডার্ক", "लिक्विड ग्लास डार्क", "Liquid Glass oscuro", "Liquid Glass sombre", "Liquid Glass dunkel", "زجاج سائل داكن");
        put("Midnight Violet", "মিডনাইট ভায়োলেট", "मिडनाइट वायलेट", "Violeta medianoche", "Violet de minuit", "Mitternachtsviolett", "بنفسجي منتصف الليل");
        put("Ocean Blue", "ওশান ব্লু", "ओशन ब्लू", "Azul océano", "Bleu océan", "Ozeanblau", "أزرق المحيط");
        put("Choose a colour variant you like.", "পছন্দের রঙের ধরন বেছে নাও।", "अपना पसंदीदा रंग चुनें।", "Elige un color que te guste.", "Choisis une couleur qui te plaît.", "Wähle eine Farbe, die dir gefällt.", "اختر لوناً يعجبك.");

    }
}
