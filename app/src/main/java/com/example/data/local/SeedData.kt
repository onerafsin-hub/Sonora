package com.example.data.local

import com.example.data.model.LyricLine

object SeedData {

    fun encodeLyrics(lines: List<LyricLine>): String =
        lines.joinToString("\n") { "${it.timeMs}|${it.text}" }

    fun decodeLyrics(encoded: String): List<LyricLine> {
        if (encoded.isBlank()) return emptyList()
        return encoded.lineSequence()
            .mapNotNull { line ->
                val idx = line.indexOf('|')
                if (idx <= 0) return@mapNotNull null
                val ms = line.substring(0, idx).toLongOrNull() ?: return@mapNotNull null
                val text = line.substring(idx + 1).trim()
                if (text.isEmpty()) null else LyricLine(ms, text)
            }
            .sortedBy { it.timeMs }
            .toList()
    }

    val tracks: List<TrackEntity> = listOf(
        TrackEntity(
            id = "tr_gece_yankisi",
            title = "Gece Yankısı",
            artist = "Kuzey Veral",
            album = "Camların Ardında",
            genre = "Lo-Fi",
            mood = "Chill",
            durationMs = 194_000L,
            coverKey = "lofi",
            accentStart = 0xFF1B3A4B,
            accentEnd = 0xFF0A141C,
            synthPreset = 0,
            bpm = 78,
            isLiked = true,
            isDownloaded = true,
            playCount = 14,
            lastPlayedAt = System.currentTimeMillis() - 1800_000L,
            lyricsEncoded = encodeLyrics(
                listOf(
                    LyricLine(0L, "Şehir uyurken balkonun serinliğinde"),
                    LyricLine(14_000L, "Yağmur izleri düşer camlara sessizce"),
                    LyricLine(29_000L, "Bir fincan kahve, kulaklıkta eski bir ritim"),
                    LyricLine(46_000L, "Her nota biraz daha yaklaştırır beni kendime"),
                    LyricLine(64_000L, "Zaman yavaşlar sarı sokak lambalarında"),
                    LyricLine(84_000L, "Günün tüm gürültüsü erir gecenin tonunda"),
                    LyricLine(104_000L, "Kayıp değiliz, sadece biraz nefes alıyoruz"),
                    LyricLine(126_000L, "Dalgalar gibi yükselip alçalır düşünceler"),
                    LyricLine(148_000L, "Gece yankısı taşır bizi yarına"),
                    LyricLine(170_000L, "Sessizlik bile şimdi en güzel melodi"),
                )
            ),
            addedAt = 1700000012L
        ),
        TrackEntity(
            id = "tr_aurora_hatti",
            title = "Aurora Hattı",
            artist = "Derya Kaya",
            album = "Kuzey Frekansı",
            genre = "Synthwave",
            mood = "Gece",
            durationMs = 212_000L,
            coverKey = "synth",
            accentStart = 0xFF0D4F4A,
            accentEnd = 0xFF09131F,
            synthPreset = 1,
            bpm = 112,
            isLiked = true,
            isDownloaded = true,
            playCount = 21,
            lastPlayedAt = System.currentTimeMillis() - 3600_000L,
            lyricsEncoded = encodeLyrics(
                listOf(
                    LyricLine(0L, "Neon çizgiler uzanır asfaltın üstünde"),
                    LyricLine(16_000L, "Gökyüzünde zümrüt bir ışık uyanıyor"),
                    LyricLine(34_000L, "Radyoda analog bir rüya dönüyor"),
                    LyricLine(52_000L, "Hızlandıkça dünya geride siliniyor"),
                    LyricLine(72_000L, "Aynada kalan sadece yıldızların izi"),
                    LyricLine(92_000L, "Bu yolun sonu hep yeni bir ufka açılır"),
                    LyricLine(116_000L, "Frekanslar yükselir, kalp atışı senkron"),
                    LyricLine(140_000L, "Maviyle yeşil arasında sonsuz bir geçit"),
                    LyricLine(164_000L, "Aurora hattında kimse yalnız değil"),
                    LyricLine(188_000L, "Sabaha kadar sürer bu ışık konvoyu"),
                )
            ),
            addedAt = 1700000011L
        ),
        TrackEntity(
            id = "tr_ceviz_agaci",
            title = "Ceviz Ağacı Akşamı",
            artist = "Emirhan Solak",
            album = "Ahşap & Tel",
            genre = "Akustik",
            mood = "Chill",
            durationMs = 186_000L,
            coverKey = "acoustic",
            accentStart = 0xFF4F341D,
            accentEnd = 0xFF14100D,
            synthPreset = 2,
            bpm = 84,
            isLiked = true,
            isDownloaded = false,
            playCount = 9,
            lastPlayedAt = System.currentTimeMillis() - 7200_000L,
            lyricsEncoded = encodeLyrics(
                listOf(
                    LyricLine(0L, "Altı telin ucunda sıcak bir rüzgar"),
                    LyricLine(18_000L, "Odaya doluyor akşamüstü sarısı"),
                    LyricLine(36_000L, "Sözlere gerek yok bazen bir akor yeter"),
                    LyricLine(56_000L, "Unutulan anılar ahşapta yankılanır"),
                    LyricLine(76_000L, "Kırık bir gülümseme, eski bir fotoğraf"),
                    LyricLine(98_000L, "Her şey olduğu gibi kalsın bu akşam"),
                    LyricLine(120_000L, "Sakinleşir kalabalık sokakların sesi"),
                    LyricLine(144_000L, "Sadece gitar ve rüzgarın düeti"),
                    LyricLine(166_000L, "Yarın yeni bir gün, bugün huzurlu"),
                )
            ),
            addedAt = 1700000010L
        ),
        TrackEntity(
            id = "tr_kristal_odak",
            title = "Kristal Odak",
            artist = "Nehir Atlas",
            album = "Derin Çalışma",
            genre = "Odak",
            mood = "Odak",
            durationMs = 240_000L,
            coverKey = "hero",
            accentStart = 0xFF113F39,
            accentEnd = 0xFF0A0D0F,
            synthPreset = 4,
            bpm = 96,
            isLiked = false,
            isDownloaded = true,
            playCount = 17,
            lastPlayedAt = System.currentTimeMillis() - 10800_000L,
            lyricsEncoded = encodeLyrics(
                listOf(
                    LyricLine(0L, "Enstrümantal — Derin odak seansı"),
                    LyricLine(30_000L, "Düşünceleri berraklaştıran ritmik nabız"),
                    LyricLine(75_000L, "Nefes al, odağını koru, akışta kal"),
                    LyricLine(125_000L, "Zihnin en sakin, en verimli anı"),
                    LyricLine(180_000L, "Yavaşça açılan harmonik katmanlar"),
                    LyricLine(215_000L, "Seans tamamlanırken yumuşak kapanış"),
                )
            ),
            addedAt = 1700000009L
        ),
        TrackEntity(
            id = "tr_deniz_kabugu",
            title = "Derin Mavi",
            artist = "Sena Arslan",
            album = "Okyanus Nefesi",
            genre = "Ambient",
            mood = "Gece",
            durationMs = 228_000L,
            coverKey = "grad_ocean",
            accentStart = 0xFF0B3B5C,
            accentEnd = 0xFF06101B,
            synthPreset = 3,
            bpm = 64,
            isLiked = false,
            isDownloaded = false,
            playCount = 6,
            lastPlayedAt = System.currentTimeMillis() - 28000_000L,
            lyricsEncoded = encodeLyrics(
                listOf(
                    LyricLine(0L, "Ufuk çizgisi kaybolur lacivertte"),
                    LyricLine(28_000L, "Uzaklardan gelen dingin bir uğultu"),
                    LyricLine(62_000L, "Her dalga götürür dünün yorgunluğunu"),
                    LyricLine(98_000L, "Yıldızlar suyun üzerinde titrerken"),
                    LyricLine(140_000L, "Derin nefeslerle büyür sessiz alan"),
                    LyricLine(185_000L, "Uykudan önceki en berrak an"),
                )
            ),
            addedAt = 1700000008L
        ),
        TrackEntity(
            id = "tr_kizil_nabiz",
            title = "Kızıl Nabız",
            artist = "Arda Yılmazer",
            album = "Elektro Şehir",
            genre = "Elektronik",
            mood = "Enerji",
            durationMs = 198_000L,
            coverKey = "grad_ember",
            accentStart = 0xFF6B2537,
            accentEnd = 0xFF150C14,
            synthPreset = 6,
            bpm = 122,
            isLiked = true,
            isDownloaded = true,
            playCount = 19,
            lastPlayedAt = System.currentTimeMillis() - 5200_000L,
            lyricsEncoded = encodeLyrics(
                listOf(
                    LyricLine(0L, "Ritim başladığında yerçekimi azalır"),
                    LyricLine(16_000L, "Sokaklarda ışıklar tempo tutuyor"),
                    LyricLine(34_000L, "Adımlarımız aynı frekansta buluşur"),
                    LyricLine(54_000L, "Baslar göğüste yankılanan bir enerji"),
                    LyricLine(76_000L, "Durma, bu gece sınırların ötesindeyiz"),
                    LyricLine(98_000L, "Eller yukarı, gökyüzü açık"),
                    LyricLine(122_000L, "Kızıl nabız şehri uyandırıyor"),
                    LyricLine(152_000L, "Sabahın ilk ışıklarına kadar dans"),
                )
            ),
            addedAt = 1700000007L
        ),
        TrackEntity(
            id = "tr_kadife_saat",
            title = "Kadife Saat",
            artist = "Mina Özdemir",
            album = "Gece Kulübü Cazı",
            genre = "Caz",
            mood = "Chill",
            durationMs = 205_000L,
            coverKey = "grad_plum",
            accentStart = 0xFF3E2B5C,
            accentEnd = 0xFF100E1B,
            synthPreset = 5,
            bpm = 88,
            isLiked = false,
            isDownloaded = false,
            playCount = 8,
            lastPlayedAt = System.currentTimeMillis() - 50000_000L,
            lyricsEncoded = encodeLyrics(
                listOf(
                    LyricLine(0L, "Piyano tuşlarında yumuşak bir duman"),
                    LyricLine(22_000L, "Loş ışık altında sakin kadehler"),
                    LyricLine(46_000L, "Her akor başka bir hikaye fısıldar"),
                    LyricLine(74_000L, "Kadife saatte acele yok"),
                    LyricLine(104_000L, "Fırça vuruşları zamanı esnetir"),
                    LyricLine(138_000L, "Gece yarısına zarif bir selam"),
                    LyricLine(170_000L, "Son nota havada asılı kalır"),
                )
            ),
            addedAt = 1700000006L
        ),
        TrackEntity(
            id = "tr_yagmur_penceresi",
            title = "Yağmur Penceresi",
            artist = "Kuzey Veral",
            album = "Camların Ardında",
            genre = "Lo-Fi",
            mood = "Odak",
            durationMs = 178_000L,
            coverKey = "lofi",
            accentStart = 0xFF2B3A55,
            accentEnd = 0xFF0E131E,
            synthPreset = 0,
            bpm = 74,
            isLiked = true,
            isDownloaded = true,
            playCount = 12,
            lastPlayedAt = System.currentTimeMillis() - 19000_000L,
            lyricsEncoded = encodeLyrics(
                listOf(
                    LyricLine(0L, "Sayfalar çevrilir yağmur eşliğinde"),
                    LyricLine(20_000L, "Uzak trenlerin tatlı düdük sesi"),
                    LyricLine(44_000L, "Kaset çalarda hafif bir hışırtı"),
                    LyricLine(72_000L, "Sıcak bir melodi sarar omuzları"),
                    LyricLine(106_000L, "Gözler kapanır, şehir uzaklaşır"),
                    LyricLine(142_000L, "Her damla yeni bir ritim yazar"),
                )
            ),
            addedAt = 1700000005L
        ),
        TrackEntity(
            id = "tr_ufuk_cizgisi",
            title = "Ufuk Çizgisi",
            artist = "Bora Demir",
            album = "Solar Drift",
            genre = "Synthwave",
            mood = "Enerji",
            durationMs = 216_000L,
            coverKey = "synth",
            accentStart = 0xFF145B50,
            accentEnd = 0xFF0A141A,
            synthPreset = 1,
            bpm = 118,
            isLiked = false,
            isDownloaded = false,
            playCount = 10,
            lastPlayedAt = System.currentTimeMillis() - 40000_000L,
            lyricsEncoded = encodeLyrics(
                listOf(
                    LyricLine(0L, "Ufukta doğan dijital güneş"),
                    LyricLine(22_000L, "Gölgeler çekilir, renkler canlanır"),
                    LyricLine(48_000L, "Cam gibi denizde yansıyan halkalar"),
                    LyricLine(78_000L, "Hızlı ama dingin bir yolculuk"),
                    LyricLine(112_000L, "İleriye doğru hiç durmadan"),
                    LyricLine(148_000L, "Sonsuz yankı, yeni başlangıç"),
                    LyricLine(184_000L, "Işık hızında bir sabah"),
                )
            ),
            addedAt = 1700000004L
        ),
        TrackEntity(
            id = "tr_altin_sap",
            title = "Altın Şafak",
            artist = "Emirhan Solak",
            album = "Ahşap & Tel",
            genre = "Akustik",
            mood = "Enerji",
            durationMs = 190_000L,
            coverKey = "acoustic",
            accentStart = 0xFF5A3E1B,
            accentEnd = 0xFF17110A,
            synthPreset = 2,
            bpm = 98,
            isLiked = false,
            isDownloaded = false,
            playCount = 7,
            lastPlayedAt = 0L,
            lyricsEncoded = encodeLyrics(
                listOf(
                    LyricLine(0L, "Perde aralandığında ilk altın ışık"),
                    LyricLine(24_000L, "Güne başlamak için tatlı bir akor"),
                    LyricLine(52_000L, "Ağaçların arasından süzülen umut"),
                    LyricLine(84_000L, "Yol açık, adımlar hafif"),
                    LyricLine(120_000L, "Her yeni sabah yeni bir şarkıdır"),
                    LyricLine(158_000L, "İçindeki ritmi takip et"),
                )
            ),
            addedAt = 1700000003L
        ),
        TrackEntity(
            id = "tr_uzay_istasyonu",
            title = "Sessiz Yörünge",
            artist = "Nehir Atlas",
            album = "Yıldız Haritası",
            genre = "Ambient",
            mood = "Odak",
            durationMs = 232_000L,
            coverKey = "hero",
            accentStart = 0xFF0E3E4C,
            accentEnd = 0xFF080E14,
            synthPreset = 7,
            bpm = 72,
            isLiked = true,
            isDownloaded = false,
            playCount = 11,
            lastPlayedAt = 0L,
            lyricsEncoded = encodeLyrics(
                listOf(
                    LyricLine(0L, "Yörüngeye oturuyor sinematik akorlar"),
                    LyricLine(32_000L, "Dünya mavi bir inci gibi aşağıda"),
                    LyricLine(72_000L, "Zamanın ağırlığı kalmadı burada"),
                    LyricLine(116_000L, "Geniş yaylılar doldurur boşluğu"),
                    LyricLine(164_000L, "Derin huzur, berrak ufuk"),
                    LyricLine(200_000L, "Sessiz yörüngede süzülürken"),
                )
            ),
            addedAt = 1700000002L
        ),
        TrackEntity(
            id = "tr_elektro_zumrut",
            title = "Zümrüt Frekans",
            artist = "Arda Yılmazer",
            album = "Elektro Şehir",
            genre = "Elektronik",
            mood = "Enerji",
            durationMs = 188_000L,
            coverKey = "grad_emerald",
            accentStart = 0xFF0E573B,
            accentEnd = 0xFF091410,
            synthPreset = 6,
            bpm = 126,
            isLiked = false,
            isDownloaded = true,
            playCount = 15,
            lastPlayedAt = System.currentTimeMillis() - 9000_000L,
            lyricsEncoded = encodeLyrics(
                listOf(
                    LyricLine(0L, "Temiz bir bas hattı açar kapıyı"),
                    LyricLine(18_000L, "Zümrüt ışıklar dans eder duvarda"),
                    LyricLine(40_000L, "Hisset, hızlan, özgür bırak kendini"),
                    LyricLine(68_000L, "Ses dalgaları taşıyor bizi yukarı"),
                    LyricLine(100_000L, "Durdurulamaz bir ritim akışı"),
                    LyricLine(134_000L, "Anın içinde kal, enerjiyi yakala"),
                    LyricLine(162_000L, "Frekans zirvede, her şey net"),
                )
            ),
            addedAt = 1700000001L
        ),
    )

    val playlists: List<PlaylistEntity> = listOf(
        PlaylistEntity(
            id = "pl_gece_surusu",
            name = "Gece Sürüşü",
            description = "Şehir ışıkları, derin synth dalgaları ve gece atmosferi.",
            coverKey = "synth",
            isUserCreated = false,
            isDownloaded = true,
            accentStart = 0xFF0D4F4A,
            accentEnd = 0xFF09131F,
            createdAt = 1700000105L
        ),
        PlaylistEntity(
            id = "pl_odak_lofi",
            name = "Odaklanma & Lo-Fi",
            description = "Çalışırken veya okurken akışta kalman için sıcak ritimler.",
            coverKey = "lofi",
            isUserCreated = false,
            isDownloaded = true,
            accentStart = 0xFF1B3A4B,
            accentEnd = 0xFF0A141C,
            createdAt = 1700000104L
        ),
        PlaylistEntity(
            id = "pl_akustik_aksam",
            name = "Akustik Akşamlar",
            description = "Samimi gitar tınıları, kadife caz ve huzurlu geçişler.",
            coverKey = "acoustic",
            isUserCreated = false,
            isDownloaded = false,
            accentStart = 0xFF4F341D,
            accentEnd = 0xFF14100D,
            createdAt = 1700000103L
        ),
        PlaylistEntity(
            id = "pl_sabah_enerji",
            name = "Yüksek Enerji",
            description = "Tempo artıran elektronik baslar ve parlak synth melodileri.",
            coverKey = "grad_ember",
            isUserCreated = false,
            isDownloaded = false,
            accentStart = 0xFF6B2537,
            accentEnd = 0xFF150C14,
            createdAt = 1700000102L
        ),
        PlaylistEntity(
            id = "pl_derin_ambient",
            name = "Derin Ambient",
            description = "Uyku, meditasyon ve dinlenme için geniş atmosferik sesler.",
            coverKey = "grad_ocean",
            isUserCreated = false,
            isDownloaded = false,
            accentStart = 0xFF0B3B5C,
            accentEnd = 0xFF06101B,
            createdAt = 1700000101L
        ),
    )

    val playlistRefs: List<PlaylistTrackCrossRef> = listOf(
        // Gece Sürüşü
        PlaylistTrackCrossRef("pl_gece_surusu", "tr_aurora_hatti", 0),
        PlaylistTrackCrossRef("pl_gece_surusu", "tr_ufuk_cizgisi", 1),
        PlaylistTrackCrossRef("pl_gece_surusu", "tr_kizil_nabiz", 2),
        PlaylistTrackCrossRef("pl_gece_surusu", "tr_kadife_saat", 3),
        // Odaklanma & Lo-Fi
        PlaylistTrackCrossRef("pl_odak_lofi", "tr_gece_yankisi", 0),
        PlaylistTrackCrossRef("pl_odak_lofi", "tr_yagmur_penceresi", 1),
        PlaylistTrackCrossRef("pl_odak_lofi", "tr_kristal_odak", 2),
        PlaylistTrackCrossRef("pl_odak_lofi", "tr_uzay_istasyonu", 3),
        // Akustik Akşamlar
        PlaylistTrackCrossRef("pl_akustik_aksam", "tr_ceviz_agaci", 0),
        PlaylistTrackCrossRef("pl_akustik_aksam", "tr_altin_sap", 1),
        PlaylistTrackCrossRef("pl_akustik_aksam", "tr_kadife_saat", 2),
        // Yüksek Enerji
        PlaylistTrackCrossRef("pl_sabah_enerji", "tr_kizil_nabiz", 0),
        PlaylistTrackCrossRef("pl_sabah_enerji", "tr_elektro_zumrut", 1),
        PlaylistTrackCrossRef("pl_sabah_enerji", "tr_ufuk_cizgisi", 2),
        PlaylistTrackCrossRef("pl_sabah_enerji", "tr_aurora_hatti", 3),
        // Derin Ambient
        PlaylistTrackCrossRef("pl_derin_ambient", "tr_deniz_kabugu", 0),
        PlaylistTrackCrossRef("pl_derin_ambient", "tr_uzay_istasyonu", 1),
        PlaylistTrackCrossRef("pl_derin_ambient", "tr_kristal_odak", 2),
    )
}
