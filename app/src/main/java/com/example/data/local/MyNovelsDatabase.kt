package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.util.Locale

@Database(
    entities = [NovelEntity::class, ChapterEntity::class, BookmarkEntity::class],
    version = 2,
    exportSchema = false
)
abstract class MyNovelsDatabase : RoomDatabase() {
    abstract fun novelDao(): NovelDao

    companion object {
        @Volatile
        private var INSTANCE: MyNovelsDatabase? = null

        fun getInstance(context: Context): MyNovelsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MyNovelsDatabase::class.java,
                    "my_novels_offline.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun seedIfEmpty(dao: NovelDao) {
            if (dao.countNovels() > 0) return
            val isArabicDevice = Locale.getDefault().language.startsWith("ar")
            val seedData = if (isArabicDevice) arabicSeedNovels() else englishSeedNovels()
            seedData.forEach { (novel, chapters) ->
                dao.insertNovelWithChapters(novel, chapters)
            }
        }

        private fun arabicSeedNovels(): List<Pair<NovelEntity, List<ChapterEntity>>> {
            val now = System.currentTimeMillis()
            return listOf(
                NovelEntity(
                    title = "بوابة البُعد الأزرق",
                    author = "طارق المنصور",
                    genre = "خيال علمي",
                    synopsis = "عندما تتفتح تموجات ضبابية زرقاء في قلب الظلام، يكتشف مسافر أن الزمن ليس خطاً مستقيماً بل محيطٌ من الأصداء.",
                    coverKey = CoverKeys.VOID_CHRONICLE,
                    accentHex = 0xFF1E5AE0,
                    languageCode = "ar",
                    currentChapterIndex = 0,
                    currentSentenceIndex = 2,
                    currentWordIndex = 24,
                    anchorWordText = "تموجاتٌ",
                    isFavorite = true,
                    lastOpenedAt = now
                ) to listOf(
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 1,
                        title = "نداء الضباب الأزرق",
                        content = """
                            في البداية لم يكن هناك سوى سوادٍ صامتٍ يبتلع كل صوتٍ وكل ظل في الأفق البعيد.
                            ثم، عند منتصف الليل تماماً، ارتجف الهواء كسطح ماءٍ لمسته يدٌ خفية من عالمٍ آخر.
                            ظهرت تموجاتٌ ضبابية زرقاء داكنة تنسج دوائر متداخلة في عمق العتمة الساكنة.
                            تسللت أشعةٌ ضوئية باردة من شقٍّ غير مرئي، وكأن بوابةً نحو زمنٍ آخر قد استيقظت للتو.
                            وقف ريان على حافة الصخرة السوداء يراقب الشرر الأزرق يتصاعد بهدوء نحو السماء.
                            كان يسمع همساً يشبه نبض ساعةٍ عملاقة تدور إلى الوراء ببطءٍ مهيب يأسر الأنفاس.
                            أدرك في تلك اللحظة أن الخطوة القادمة لن تعيده إلى الأمس، بل إلى عالمٍ لم يولد بعد.
                            مدّ يده نحو التوهج، فشعر بالضوء يلتف حول أصابعه كحريرٍ باردٍ ينبض بالحياة.
                            تناثرت قطرات من الضوء الخافت على معطفه الداكن، وكأن النجوم اختارت أن ترافقه في العبور.
                            تنفس بعمق، ثم همس بكلمةٍ واحدةٍ فتح بها الصمت، وانزلق إلى قلب الضباب المتلألئ.
                        """.trimIndent()
                    ),
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 2,
                        title = "صدى الساعات المنسية",
                        content = """
                            على الجانب الآخر من البوابة، كانت السماء معلقةً بين شفقٍ أزرق وليلٍ أبدي.
                            تطفو الممرات البلورية فوق بحيرةٍ من الضباب الساكن لا تعكس وجوهاً بل ذكريات.
                            كل خطوةٍ يخطوها ريان كانت تترك وراءها أثراً مضيئاً يتلاشى بعد ثوانٍ معدودة.
                            التقى هناك بحارسة الأرشيف التي تحفظ القصص التي لم تُكتب بعد على ألواحٍ من النور.
                            قالت له بصوتٍ هادئ إن كل روايةٍ يقرأها البشر تفتح نافذةً صغيرةً في نسيج الكون.
                            ابتسم ريان وهو يفتح الدفتر المضيء، ليجد الصفحات تكتب نفسها بنبض قلبه.
                        """.trimIndent()
                    ),
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 3,
                        title = "ما وراء الأفق",
                        content = """
                            حين هدأت العاصفة الضوئية، استقر الأفق على لون الياقوت العميق.
                            علم ريان أن البوابة لن تغلق ما دام في الأرض قارئٌ يبحث عن معنى جديد للزمن.
                            رفع عينيه نحو النجوم المنسوجة في الضباب، وبدأ فصلُ رحلته الحقيقية للتو.
                        """.trimIndent()
                    )
                ),
                NovelEntity(
                    title = "مرصد الساعات الكهرمانية",
                    author = "سلمى الدرويش",
                    genre = "غموض",
                    synopsis = "برج ساعةٍ قديم في مدينةٍ يغمرها الضباب الأزرق، حيث يدقّ الجرس مرةً واحدة كل قرنٍ ليوقظ سراً مدفوناً.",
                    coverKey = CoverKeys.AMBER_OBSERVATORY,
                    accentHex = 0xFFF59E0B,
                    languageCode = "ar",
                    currentChapterIndex = 0,
                    currentSentenceIndex = 0,
                    lastOpenedAt = now - 10_000
                ) to listOf(
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 1,
                        title = "المكتبة التي لا يلاحظها أحد",
                        content = """
                            بين المباني الشاهقة والشوارع الصاخبة، كانت هناك مكتبةٌ صغيرةٌ لم يلتفت إليها أحد.
                            ومع ذلك، لمن يخطو إلى داخلها، كان يشعر وكأنه يعبر إلى عالمٍ مختلف تماماً.
                            صفوفٌ من الرفوف الخشبية العتيقة حملت كتباً من كل ركنٍ في الأرض.
                            كل كتابٍ حمل حكايته الخاصة، لا بين صفحاته فحسب، بل في الأيدي التي احتضنته من قبل.
                            كانت بعض المجلدات بالية الحواف، بينما بقيت أخرى ناصعةً تنتظر قارئها الأول.
                            بالنسبة للكثيرين، كان هذا المكان ملاذاً تتنفس فيه القصص وتعود إلى الحياة.
                            تسلل ضوء المصابيح الكهرماني عبر الضباب الأزرق المحيط بالمرصد القديم.
                            وعندما دقت الساعة الواحدة ليلاً، انفتح درجٌ سريٌّ أسفل التلسكوب النحاسي.
                        """.trimIndent()
                    ),
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 2,
                        title = "رسالة في التلسكوب",
                        content = """
                            داخل الدرج السري، استقرت خريطةٌ مرسومةٌ بحبرٍ ذهبيٍّ يتوهج في العتمة.
                            كانت تشير إلى قبة المرصد العلوية حيث تصطف النجوم في زاويةٍ لا تتكرر.
                            أشعلت ليلى مصباحها اليدوي وصعدت الدرج الحلزوني بخطواتٍ حذرة.
                            مع كل درجة، كان صوت التروس النحاسية يعلو وكأن البرج يستعد للبوح بسره الأخير.
                        """.trimIndent()
                    )
                ),
                NovelEntity(
                    title = "أمواج الزمرد المضيئة",
                    author = "كريم الحداد",
                    genre = "فانتازيا",
                    synopsis = "قلعةٌ سوداء على جرفٍ بحريٍّ شاهق، تتراقص تحتها أمواجٌ زمرديةٌ متوهجة تحرس عهداً قديماً.",
                    coverKey = CoverKeys.EMERALD_OCEAN,
                    accentHex = 0xFF10B981,
                    languageCode = "ar",
                    isFavorite = true,
                    lastOpenedAt = now - 20_000
                ) to listOf(
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 1,
                        title = "القلعة فوق العاصفة",
                        content = """
                            كانت الأمواج المضيئة تتكسر على الصخور السوداء كأنها شظايا من الشفق القطبي.
                            من شرفة القلعة العليا، راقبت نور الأشرطة الخضراء تعبر السماء المرصعة بالنجوم.
                            يحكي البحارة أن من يسمع لحن المدّ عند الفجر يستطيع قراءة رسائل الأعماق.
                            وفي تلك الليلة الهادئة، بدأ البحر يهمس باسمها للمرة الأولى منذ مئة عام.
                            فتحت نافذتها الزجاجية ليدخل نسيمٌ باردٌ يحمل رائحة الملح والمطر القريب.
                            على الأفق، ارتفع منارٌ قديم لم يُضَء منذ طفولة جدها، يرسل إشاراتٍ زرقاء متقطعة.
                        """.trimIndent()
                    ),
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 2,
                        title = "مفتاح الأعماق",
                        content = """
                            نزلت الدرج الحجري المنحوت في قلب الجرف حتى لامست حذاءها رغوة الماء المتلألئة.
                            بين الصخور المبتلة، كان هناك حجرٌ أزرق يعكس ضوء النجوم كما لو كان مرآةً للسماء.
                            وما إن التقطته حتى انشقّ الموج في هدوءٍ مدهش كاشفاً عن ممرٍّ يقود إلى المجهول.
                        """.trimIndent()
                    )
                ),
                NovelEntity(
                    title = "كسوف المدينة القرمزي",
                    author = "نادر الشريف",
                    genre = "تشويق",
                    synopsis = "تحت سماءٍ قرمزية وشوارع تلمع تحت المطر، يبحث محققٌ عن الحقيقة بين انعكاسات النيون والظلال.",
                    coverKey = CoverKeys.CRIMSON_ECLIPSE,
                    accentHex = 0xFFF43F5E,
                    languageCode = "ar",
                    lastOpenedAt = now - 30_000
                ) to listOf(
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 1,
                        title = "السطوح المبللة",
                        content = """
                            انطفأت أضواء الشوارع فجأةً ما عدا توهج الكسوف القرمزي فوق المدينة الغارقة في المطر.
                            توقف آدم على حافة السطح الحجري يقرأ المذكرة الأخيرة التي تركها الشاهد الغامض.
                            كانت قطرات المطر تمحو الآثار، لكن انعكاسات النيون على الأسفلت كشفت اتجاه الهرب.
                            ثلاث ساعاتٍ فقط تفصله عن الفجر، وعن كشف اللغز الذي أرق المدينة طوال الشتاء.
                        """.trimIndent()
                    )
                ),
                NovelEntity(
                    title = "همسات الشتاء الأخير",
                    author = "رنا العلي",
                    genre = "فانتازيا",
                    synopsis = "في غابةٍ من الأغصان الساكنة لا يزهر فيها الورد الوردي إلا حين يعود الغائبون، تولد حكايةٌ دافئة.",
                    coverKey = CoverKeys.VOID_CHRONICLE,
                    accentHex = 0xFF38BDF8,
                    languageCode = "ar",
                    lastOpenedAt = now - 40_000
                ) to listOf(
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 1,
                        title = "بتلات فوق الثلج",
                        content = """
                            عندما عبرت مريم الجسر الخشبي المغطى بالصقيع، سمعت طقطقة غصنٍ يستيقظ من سباتٍ طويل.
                            تفتحت برعمةٌ وردية واحدة وسط الليل الأزرق، ثم تساقطت بتلاتها كرسائل صامتة.
                            تذكّرت وعدها القديم بأن تحفظ لكل ذكرى علامةً صغيرة كي لا تضيع بين السطور.
                            وفي صمت الغابة، اشتعل مصباحٌ أزرق هادئ يدلّها إلى الكوخ الدافئ خلف الضباب.
                        """.trimIndent()
                    )
                ),
                NovelEntity(
                    title = "دفتر القطار الليلي",
                    author = "يوسف البدر",
                    genre = "غموض",
                    synopsis = "مسافرٌ يعثر على دفتر جلدٍ أسود في المقعد المجاور، يصف أحداث الرحلة قبل وقوعها بدقائق.",
                    coverKey = CoverKeys.AMBER_OBSERVATORY,
                    accentHex = 0xFF60A5FA,
                    languageCode = "ar",
                    lastOpenedAt = now - 50_000
                ) to listOf(
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 1,
                        title = "العربة الرابعة",
                        content = """
                            كان صوت المطر على زجاج القطار يشبه موسيقى هادئة تهدّئ أفكار المسافرين المتعبين.
                            فتح سامي الدفتر المنسي على الطاولة الصغيرة فوجد اسمه مكتوباً بخطٍّ أنيق في أول سطر.
                            تحت اسمه مباشرةً كُتب: حين يتوقف القطار عند المحطة المهجورة، لا تنظر إلى الخلف.
                            وبينما كان يرفع عينيه ببطء، خفتت أنوار العربة وبدأت الفرامل تصفر في العتمة.
                        """.trimIndent()
                    )
                )
            )
        }

        private fun englishSeedNovels(): List<Pair<NovelEntity, List<ChapterEntity>>> {
            val now = System.currentTimeMillis()
            return listOf(
                NovelEntity(
                    title = "Beyond the Blue Threshold",
                    author = "Tarek Al-Mansoor",
                    genre = "Sci-Fi",
                    synopsis = "When deep sapphire ripples fracture the midnight sky, a lone traveler discovers time is an ocean of echoes.",
                    coverKey = CoverKeys.VOID_CHRONICLE,
                    accentHex = 0xFF1E5AE0,
                    languageCode = "en",
                    currentChapterIndex = 0,
                    currentSentenceIndex = 2,
                    currentWordIndex = 28,
                    anchorWordText = "ripples",
                    isFavorite = true,
                    lastOpenedAt = now
                ) to listOf(
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 1,
                        title = "Call of the Blue Mist",
                        content = """
                            At first there was only silent obsidian darkness, swallowing every shadow and distant sound.
                            Then, precisely at midnight, the air shivered like dark water touched by an unseen hand.
                            Deep cobalt ripples unfolded across the void, weaving luminous rings of drifting mist.
                            Shafts of cold astral light spilled outward as though a gate to another era had awakened.
                            Rayan stood on the obsidian ridge watching sapphire sparks ascend toward the motionless stars.
                            He could hear a faint resonance, like a colossal timepiece turning backward in slow majesty.
                            In that breathless instant he knew the next step would lead not to yesterday, but to an unborn horizon.
                            He reached toward the glow and felt cool light curl around his fingers like living silk.
                            Pale specks of mist settled across his dark coat as if the constellations chose to walk beside him.
                            Drawing a calm breath, he whispered a single syllable and slipped effortlessly through the fog.
                        """.trimIndent()
                    ),
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 2,
                        title = "Echoes of Forgotten Hours",
                        content = """
                            On the far side of the threshold, the sky hung suspended between sapphire twilight and eternal night.
                            Crystalline walkways floated above a tranquil sea of mist that reflected memories instead of faces.
                            Every footstep Rayan took left a faint azure trail that dissolved into stardust seconds later.
                            There he met the Keeper of the Archive, who preserved unwritten stories upon tablets of light.
                            She told him quietly that every novel read by mortals opens a tiny window inside the cosmos.
                            Rayan smiled as he opened the luminous folio and watched its ink write itself to the rhythm of his pulse.
                        """.trimIndent()
                    ),
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 3,
                        title = "Across the Horizon",
                        content = """
                            When the luminous storm finally subsided, the horizon settled into pure midnight sapphire.
                            Rayan understood the portal would remain open as long as someone on Earth still hungered for wonder.
                            He lifted his gaze toward the constellations woven in mist, knowing his true journey had just begun.
                        """.trimIndent()
                    )
                ),
                NovelEntity(
                    title = "The Amber Observatory",
                    author = "Salma Darwish",
                    genre = "Mystery",
                    synopsis = "An ancient brass clocktower rises above blue fog, ringing once each century to awaken a hidden manuscript.",
                    coverKey = CoverKeys.AMBER_OBSERVATORY,
                    accentHex = 0xFFF59E0B,
                    languageCode = "en",
                    lastOpenedAt = now - 10_000
                ) to listOf(
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 1,
                        title = "The Hidden Bookstore",
                        content = """
                            Between tall buildings and bustling streets, there was a little bookstore that no one seemed to notice.
                            Yet, for those who stepped inside, it felt like stepping into a different world.
                            Rows of old wooden shelves held books from every corner of the globe.
                            Each book had its own story, not just within its pages, but in the hands that held it before.
                            Some were worn, with faded covers and dog-eared pages, while others were pristine, waiting for their first reader.
                            For many, this was a place of escape, where stories came alive.
                            Warm amber lantern light spilled out across the swirling blue mist below the clocktower.
                            When the cathedral clock struck one, a brass drawer beneath the telescope clicked open by itself.
                        """.trimIndent()
                    ),
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 2,
                        title = "Ink Under Brass",
                        content = """
                            Inside the secret compartment rested a star chart inked in shimmering gold leaf.
                            Its lines converged on the upper observatory dome where three constellations aligned once a century.
                            Layla lifted her lantern and climbed the spiral stone staircase with steady, measured steps.
                            With every turn, the hum of hidden clockwork grew louder, as if the tower were ready to confess.
                        """.trimIndent()
                    )
                ),
                NovelEntity(
                    title = "Tides of Emerald Light",
                    author = "Karim Haddad",
                    genre = "Fantasy",
                    synopsis = "Beneath a black cliffside fortress, bioluminescent emerald waves guard a century-old maritime oath.",
                    coverKey = CoverKeys.EMERALD_OCEAN,
                    accentHex = 0xFF10B981,
                    languageCode = "en",
                    isFavorite = true,
                    lastOpenedAt = now - 20_000
                ) to listOf(
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 1,
                        title = "Fortress Above the Aurora",
                        content = """
                            Bioluminescent waves shattered against the black basalt cliffs like liquid fragments of aurora.
                            From the high citadel balcony, Noor watched emerald ribbons drift across the starlit horizon.
                            Sailors whispered that whoever heard the dawn tide hum could read messages carried from the deep.
                            On that breathless night, the ocean spoke her name for the first time in a hundred years.
                            She unlatched the glass balcony door as cool rain-scented wind swept through the tower halls.
                            Far across the dark strait, an abandoned lighthouse flickered awake with gentle sapphire pulses.
                        """.trimIndent()
                    ),
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 2,
                        title = "Key of the Deep",
                        content = """
                            She descended the stone steps carved into the cliffside until glowing seafoam brushed her boots.
                            Nestled among wet slate lay a sapphire stone reflecting constellations like a shard of sky.
                            The moment she lifted it, the surging tide parted silently, revealing a path into the unknown.
                        """.trimIndent()
                    )
                ),
                NovelEntity(
                    title = "Crimson Eclipse Nocturne",
                    author = "Nader Al-Sharif",
                    genre = "Thriller",
                    synopsis = "Under a crimson lunar eclipse and rain-slicked neon alleys, a detective races dawn to decode one final note.",
                    coverKey = CoverKeys.CRIMSON_ECLIPSE,
                    accentHex = 0xFFF43F5E,
                    languageCode = "en",
                    lastOpenedAt = now - 30_000
                ) to listOf(
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 1,
                        title = "Rain on Slate Rooftops",
                        content = """
                            Every streetlamp flickered out beneath the crimson eclipse hanging above the rain-drenched city.
                            Adam paused along the wet slate ledge, studying the final cipher left by the vanished witness.
                            Rain washed away footprints, yet neon reflections across the cobblestones betrayed the escape route.
                            Only three hours remained before sunrise, and before the truth vanished into morning fog.
                        """.trimIndent()
                    )
                ),
                NovelEntity(
                    title = "Whispers of the Last Winter",
                    author = "Rana Al-Ali",
                    genre = "Fantasy",
                    synopsis = "In a hushed woodland where pink roses bloom only when travelers climb home, a quiet legend wakes.",
                    coverKey = CoverKeys.VOID_CHRONICLE,
                    accentHex = 0xFF38BDF8,
                    languageCode = "en",
                    lastOpenedAt = now - 40_000
                ) to listOf(
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 1,
                        title = "Petals on Midnight Frost",
                        content = """
                            As Maryam crossed the frosted timber bridge, she heard an ancient branch wake from slumber.
                            A single pink rose unfolded against the indigo night, releasing pale petals like quiet letters.
                            She remembered her promise to anchor every cherished memory so no line would ever be lost.
                            Beyond the drifting mist, a calm blue hearth flame flickered alive inside the hillside cottage.
                        """.trimIndent()
                    )
                ),
                NovelEntity(
                    title = "Notebook on the Night Train",
                    author = "Yousef Al-Badr",
                    genre = "Mystery",
                    synopsis = "A midnight passenger discovers a black leather journal that narrates the journey minutes before it unfolds.",
                    coverKey = CoverKeys.AMBER_OBSERVATORY,
                    accentHex = 0xFF60A5FA,
                    languageCode = "en",
                    lastOpenedAt = now - 50_000
                ) to listOf(
                    ChapterEntity(
                        novelId = 0,
                        chapterNumber = 1,
                        title = "Carriage Four",
                        content = """
                            Steady rain tapped softly across the train window like a lullaby for sleepless travelers.
                            Sami opened the forgotten leather journal on the fold-down table and froze at the opening line.
                            Beneath his own name was a calm warning: when the train halts in the valley, do not look back.
                            As he slowly lifted his eyes, the carriage lamps dimmed and the brakes sighed into darkness.
                        """.trimIndent()
                    )
                )
            )
        }
    }
}

object CoverKeys {
    const val VOID_CHRONICLE = "void_chronicle"
    const val AMBER_OBSERVATORY = "amber_observatory"
    const val EMERALD_OCEAN = "emerald_ocean"
    const val CRIMSON_ECLIPSE = "crimson_eclipse"

    val all = listOf(VOID_CHRONICLE, AMBER_OBSERVATORY, EMERALD_OCEAN, CRIMSON_ECLIPSE)
}
