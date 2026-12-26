package com.example.data.seed

/**
 * Curated English entries (Part 1: 60 entries) focusing on irregular verbs (V1/V2/V3/V-ing/V-s),
 * homographs shared with Indonesian, and core high-frequency vocabulary.
 */
internal fun seedEnglishVerbsAndHomographs(): List<RawSeedEntry> = listOf(
    // --- Homographs (EN side; paired with ID side in SeedIndonesian.kt) ---
    RawSeedEntry(
        headword = "air", lang = 1, pos = "n", shortGloss = "udara; suasana", freqRank = 12,
        ipa = "/eər/", respelling = "air",
        senses = listOf(
            enSense(
                "The invisible gaseous substance surrounding the earth.", "udara, hawa",
                "Open the window to let in fresh air." to "Buka jendela agar udara segar masuk.",
                "Birds soared high through the cool morning air." to "Burung terbang tinggi menembus udara pagi yang sejuk.",
            ),
            enSense(
                "A distinctive quality or atmosphere.", "kesan, suasana",
                "She spoke with an air of confidence." to "Dia berbicara dengan kesan percaya diri.",
            ),
        ),
        synonyms = listOf("atmosphere", "breeze", "wind"),
        antonyms = listOf("vacuum"),
        inflections = listOf(SeedInflection("aired", "V2/V3", "Past/aired"), SeedInflection("airing", "V-ing", "broadcasting / airing")),
    ),
    RawSeedEntry(
        headword = "bank", lang = 1, pos = "n", shortGloss = "bank; tepi sungai", freqRank = 18,
        ipa = "/bæŋk/", respelling = "bangk",
        senses = listOf(
            enSense(
                "A financial institution that holds deposits and issues loans.", "bank, lembaga keuangan",
                "I need to visit the bank before noon." to "Saya perlu pergi ke bank sebelum tengah hari.",
            ),
            enSense(
                "The sloping land alongside a river or lake.", "tepi sungai, bantaran",
                "We rested on the grassy bank of the river." to "Kami beristirahat di tepi sungai yang berumput.",
            ),
        ),
        synonyms = listOf("shore", "edge"),
        inflections = listOf(SeedInflection("banks", "plural", "Plural form of bank")),
    ),
    RawSeedEntry(
        headword = "jam", lang = 1, pos = "n", shortGloss = "selai; kemacetan", freqRank = 42,
        ipa = "/dʒæm/", respelling = "jam",
        senses = listOf(
            enSense(
                "A sweet spread made from boiled fruit and sugar.", "selai",
                "He spread strawberry jam on his toast." to "Dia mengoleskan selai stroberi di roti panggangnya.",
            ),
            enSense(
                "A crowded mass blocking movement, especially traffic.", "kemacetan, sesak",
                "We were stuck in a traffic jam for an hour." to "Kami terjebak kemacetan selama satu jam.",
            ),
        ),
        synonyms = listOf("crowd", "block"),
        inflections = listOf(SeedInflection("jams", "plural", "Plural form of jam"), SeedInflection("jammed", "V2/V3", "Past tense / stuck")),
    ),
    RawSeedEntry(
        headword = "cat", lang = 1, pos = "n", shortGloss = "kucing", freqRank = 25,
        ipa = "/kæt/", respelling = "kat",
        senses = listOf(
            enSense(
                "A small domesticated carnivorous mammal with soft fur.", "kucing",
                "The cat curled up beside the warm lamp." to "Kucing itu meringkuk di samping lampu yang hangat.",
            ),
        ),
        synonyms = listOf("animal"),
        inflections = listOf(SeedInflection("cats", "plural", "Plural form of cat")),
    ),
    RawSeedEntry(
        headword = "bus", lang = 1, pos = "n", shortGloss = "bus, angkutan umum", freqRank = 29,
        ipa = "/bʌs/", respelling = "bas",
        senses = listOf(
            enSense(
                "A large motor vehicle carrying passengers by road.", "bus, bis",
                "She takes the morning bus to school." to "Dia naik bus pagi ke sekolah.",
            ),
        ),
        synonyms = listOf("vehicle", "car"),
        inflections = listOf(SeedInflection("buses", "plural", "Plural form of bus")),
    ),
    RawSeedEntry(
        headword = "bar", lang = 1, pos = "n", shortGloss = "batang; palang; kedai", freqRank = 47,
        ipa = "/bɑːr/", respelling = "baar",
        senses = listOf(
            enSense(
                "A long rigid piece of wood, metal, or chocolate.", "batang, balok",
                "She shared a bar of dark chocolate." to "Dia berbagi sebatang cokelat hitam.",
            ),
            enSense(
                "A counter or establishment serving drinks.", "kedai minuman, bar",
                "They met at a quiet bar near the station." to "Mereka bertemu di bar yang tenang dekat stasiun.",
            ),
        ),
        synonyms = listOf("block", "stick"),
        inflections = listOf(SeedInflection("bars", "plural", "Plural form of bar")),
    ),
    RawSeedEntry(
        headword = "ring", lang = 1, pos = "n", shortGloss = "cincin; dering; arena", freqRank = 51,
        ipa = "/rɪŋ/", respelling = "ring",
        senses = listOf(
            enSense(
                "A small circular band worn on a finger.", "cincin",
                "He bought a simple silver ring." to "Dia membeli cincin perak sederhana.",
            ),
            enSense(
                "A clear resonant sound, as of a bell or phone.", "dering, bunyi lonceng",
                "I heard the ring of the doorbell." to "Saya mendengar dering bel pintu.",
            ),
        ),
        synonyms = listOf("circle", "sound"),
        inflections = listOf(SeedInflection("rang", "V2", "Past tense of ring (to sound)"), SeedInflection("rung", "V3", "Past participle of ring")),
    ),
    RawSeedEntry(
        headword = "fan", lang = 1, pos = "n", shortGloss = "kipas; penggemar", freqRank = 64,
        ipa = "/fæn/", respelling = "fan",
        senses = listOf(
            enSense(
                "A device with rotating blades creating a current of air.", "kipas angin",
                "Turn on the fan because the room feels warm." to "Nyalakan kipas angin karena ruangan terasa hangat.",
            ),
            enSense(
                "An enthusiastic admirer of a person, sport, or art.", "penggemar, fans",
                "She is a loyal fan of classic cinema." to "Dia adalah penggemar setia film klasik.",
            ),
        ),
        synonyms = listOf("breeze", "friend"),
        inflections = listOf(SeedInflection("fans", "plural", "Plural form of fan")),
    ),
    RawSeedEntry(
        headword = "book", lang = 1, pos = "n", shortGloss = "buku; memesan", freqRank = 14,
        ipa = "/bʊk/", respelling = "buk",
        senses = listOf(
            enSense(
                "A set of written or printed pages bound together.", "buku",
                "This book explains grammar clearly." to "Buku ini menjelaskan tata bahasa dengan jelas.",
            ),
            enSense(
                "To reserve a ticket, room, or seat in advance.", "memesan (tiket/kamar)",
                "Let's book our train tickets early." to "Ayo pesan tiket kereta kita lebih awal.",
            ),
        ),
        synonyms = listOf("read", "write", "reserve"),
        inflections = listOf(SeedInflection("books", "plural", "Plural form of book"), SeedInflection("booked", "V2/V3", "Reserved")),
    ),

    // --- Core Irregular Verbs with complete V1/V2/V3/V-ing/V-s ---
    RawSeedEntry(
        headword = "go", lang = 1, pos = "v", shortGloss = "pergi; berangkat; berjalan", freqRank = 1,
        ipa = "/ɡoʊ/", respelling = "goh",
        verbForms = SeedVerbForms("go", "went", "gone", "going", "goes"),
        senses = listOf(
            enSense(
                "To move or travel from one place to another.", "pergi, berangkat",
                "We go to Bandung every weekend." to "Kami pergi ke Bandung setiap akhir pekan.",
                "She went home early after the meeting." to "Dia pulang lebih awal setelah rapat.",
            ),
            enSense(
                "To function or proceed in a particular way.", "berjalan, berlangsung",
                "How did your presentation go?" to "Bagaimana presentasimu berjalan?",
            ),
        ),
        synonyms = listOf("leave", "travel", "move", "walk"),
        antonyms = listOf("come", "stay", "stop", "return"),
        inflections = listOf(
            SeedInflection("went", "V2", "Past tense of go"),
            SeedInflection("gone", "V3", "Past participle of go"),
            SeedInflection("going", "V-ing", "Present participle of go"),
            SeedInflection("goes", "V-s", "Third-person singular of go"),
        ),
    ),
    RawSeedEntry(
        headword = "eat", lang = 1, pos = "v", shortGloss = "makan", freqRank = 8,
        ipa = "/iːt/", respelling = "eet",
        verbForms = SeedVerbForms("eat", "ate", "eaten", "eating", "eats"),
        senses = listOf(
            enSense(
                "To put food into the mouth, chew, and swallow it.", "makan, menyantap",
                "We eat breakfast together at seven." to "Kami sarapan bersama pukul tujuh.",
                "He has already eaten lunch." to "Dia sudah makan siang.",
            ),
        ),
        synonyms = listOf("drink", "cook"),
        antonyms = listOf("fast"),
        inflections = listOf(
            SeedInflection("ate", "V2", "Past tense of eat"),
            SeedInflection("eaten", "V3", "Past participle of eat"),
            SeedInflection("eating", "V-ing", "Present participle of eat"),
            SeedInflection("eats", "V-s", "Third-person singular of eat"),
        ),
    ),
    RawSeedEntry(
        headword = "drive", lang = 1, pos = "v", shortGloss = "mengemudi; mendorong", freqRank = 22,
        ipa = "/draɪv/", respelling = "dryv",
        verbForms = SeedVerbForms("drive", "drove", "driven", "driving", "drives"),
        senses = listOf(
            enSense(
                "To operate and control the direction of a vehicle.", "mengemudi, menyetir",
                "She learned to drive at nineteen." to "Dia belajar mengemudi pada usia sembilan belas.",
                "He has driven across Java twice." to "Dia telah menyetir melintasi Jawa dua kali.",
            ),
            enSense(
                "To propel or motivate strongly forward.", "mendorong, memotivasi",
                "Curiosity continues to drive his research." to "Rasa ingin tahu terus mendorong penelitiannya.",
            ),
        ),
        synonyms = listOf("move", "travel", "push"),
        antonyms = listOf("stop", "walk"),
        inflections = listOf(
            SeedInflection("drove", "V2", "Past tense of drive"),
            SeedInflection("driven", "V3", "Past participle of drive"),
            SeedInflection("driving", "V-ing", "Present participle of drive"),
            SeedInflection("drives", "V-s", "Third-person singular of drive"),
        ),
    ),
    RawSeedEntry(
        headword = "write", lang = 1, pos = "v", shortGloss = "menulis", freqRank = 11,
        ipa = "/raɪt/", respelling = "ryt",
        verbForms = SeedVerbForms("write", "wrote", "written", "writing", "writes"),
        senses = listOf(
            enSense(
                "To mark letters, words, or symbols on a surface.", "menulis, mencatat",
                "Please write your full name below." to "Silakan tulis nama lengkap Anda di bawah.",
                "She has written three short novels." to "Dia telah menulis tiga novel pendek.",
            ),
        ),
        synonyms = listOf("record", "create"),
        antonyms = listOf("read", "erase"),
        inflections = listOf(
            SeedInflection("wrote", "V2", "Past tense of write"),
            SeedInflection("written", "V3", "Past participle of write"),
            SeedInflection("writing", "V-ing", "Present participle of write"),
            SeedInflection("writes", "V-s", "Third-person singular of write"),
        ),
    ),
    RawSeedEntry(
        headword = "read", lang = 1, pos = "v", shortGloss = "membaca", freqRank = 10,
        ipa = "/riːd/", respelling = "reed",
        verbForms = SeedVerbForms("read", "read", "read", "reading", "reads"),
        senses = listOf(
            enSense(
                "To look at and comprehend written or printed language.", "membaca",
                "I read for thirty minutes every night." to "Saya membaca selama tiga puluh menit setiap malam.",
            ),
        ),
        synonyms = listOf("study", "learn"),
        antonyms = listOf("write"),
        inflections = listOf(
            SeedInflection("reading", "V-ing", "Present participle of read"),
            SeedInflection("reads", "V-s", "Third-person singular of read"),
        ),
    ),
    RawSeedEntry(
        headword = "speak", lang = 1, pos = "v", shortGloss = "berbicara; bertutur", freqRank = 16,
        ipa = "/spiːk/", respelling = "speek",
        verbForms = SeedVerbForms("speak", "spoke", "spoken", "speaking", "speaks"),
        senses = listOf(
            enSense(
                "To say words aloud in order to communicate.", "berbicara, berkata",
                "Could you speak a little more slowly?" to "Bisakah Anda berbicara sedikit lebih pelan?",
            ),
            enSense(
                "To be able to use a particular language.", "fasih berbahasa",
                "They speak both Indonesian and English." to "Mereka berbicara bahasa Indonesia dan Inggris.",
            ),
        ),
        synonyms = listOf("talk", "say", "tell"),
        antonyms = listOf("listen", "silence"),
        inflections = listOf(
            SeedInflection("spoke", "V2", "Past tense of speak"),
            SeedInflection("spoken", "V3", "Past participle of speak"),
            SeedInflection("speaking", "V-ing", "Present participle of speak"),
            SeedInflection("speaks", "V-s", "Third-person singular of speak"),
        ),
    ),
    RawSeedEntry(
        headword = "take", lang = 1, pos = "v", shortGloss = "mengambil; membawa; butuh", freqRank = 4,
        ipa = "/teɪk/", respelling = "tayk",
        verbForms = SeedVerbForms("take", "took", "taken", "taking", "takes"),
        senses = listOf(
            enSense(
                "To lay hold of something with one's hands.", "mengambil",
                "Take an umbrella before you leave." to "Ambil payung sebelum kamu berangkat.",
            ),
            enSense(
                "To require a certain amount of time or effort.", "memerlukan, memakan waktu",
                "The trip took nearly two hours." to "Perjalanan itu memakan waktu hampir dua jam.",
            ),
        ),
        synonyms = listOf("bring", "hold", "choose"),
        antonyms = listOf("give", "send", "drop"),
        inflections = listOf(
            SeedInflection("took", "V2", "Past tense of take"),
            SeedInflection("taken", "V3", "Past participle of take"),
            SeedInflection("taking", "V-ing", "Present participle of take"),
            SeedInflection("takes", "V-s", "Third-person singular of take"),
        ),
    ),
    RawSeedEntry(
        headword = "give", lang = 1, pos = "v", shortGloss = "memberi; menyerahkan", freqRank = 5,
        ipa = "/ɡɪv/", respelling = "giv",
        verbForms = SeedVerbForms("give", "gave", "given", "giving", "gives"),
        senses = listOf(
            enSense(
                "To freely transfer the possession of something to someone.", "memberi, memberikan",
                "She gave me a helpful book." to "Dia memberi saya sebuah buku yang bermanfaat.",
            ),
        ),
        synonyms = listOf("send", "share", "help"),
        antonyms = listOf("take", "keep", "buy"),
        inflections = listOf(
            SeedInflection("gave", "V2", "Past tense of give"),
            SeedInflection("given", "V3", "Past participle of give"),
            SeedInflection("giving", "V-ing", "Present participle of give"),
            SeedInflection("gives", "V-s", "Third-person singular of give"),
        ),
    ),
    RawSeedEntry(
        headword = "see", lang = 1, pos = "v", shortGloss = "melihat; memahami", freqRank = 3,
        ipa = "/siː/", respelling = "see",
        verbForms = SeedVerbForms("see", "saw", "seen", "seeing", "sees"),
        senses = listOf(
            enSense(
                "To perceive with the eyes.", "melihat, memandang",
                "I can see the mountains from this balcony." to "Saya bisa melihat pegunungan dari balkon ini.",
            ),
            enSense(
                "To understand or realize something.", "memahami, mengerti",
                "Now I see what you mean." to "Sekarang saya paham maksudmu.",
            ),
        ),
        synonyms = listOf("look", "watch", "know"),
        antonyms = listOf("hide", "forget"),
        inflections = listOf(
            SeedInflection("saw", "V2", "Past tense of see"),
            SeedInflection("seen", "V3", "Past participle of see"),
            SeedInflection("seeing", "V-ing", "Present participle of see"),
            SeedInflection("sees", "V-s", "Third-person singular of see"),
        ),
    ),
    RawSeedEntry(
        headword = "make", lang = 1, pos = "v", shortGloss = "membuat; menjadikan", freqRank = 2,
        ipa = "/meɪk/", respelling = "mayk",
        verbForms = SeedVerbForms("make", "made", "made", "making", "makes"),
        senses = listOf(
            enSense(
                "To form something by putting parts together or creating it.", "membuat, menciptakan",
                "He made a cup of warm coffee." to "Dia membuat secangkir kopi hangat.",
            ),
            enSense(
                "To cause someone or something to become or do.", "menjadikan, menyebabkan",
                "Good news makes everyone smile." to "Kabar baik membuat semua orang tersenyum.",
            ),
        ),
        synonyms = listOf("build", "create", "cook"),
        antonyms = listOf("break", "destroy"),
        inflections = listOf(
            SeedInflection("made", "V2/V3", "Past / Past participle of make"),
            SeedInflection("making", "V-ing", "Present participle of make"),
            SeedInflection("makes", "V-s", "Third-person singular of make"),
        ),
    ),
    RawSeedEntry(
        headword = "come", lang = 1, pos = "v", shortGloss = "datang; tiba", freqRank = 6,
        ipa = "/kʌm/", respelling = "kam",
        verbForms = SeedVerbForms("come", "came", "come", "coming", "comes"),
        senses = listOf(
            enSense(
                "To move toward the speaker or a specified place.", "datang, tiba",
                "Please come inside out of the rain." to "Silakan masuk ke dalam menghindari hujan.",
            ),
        ),
        synonyms = listOf("arrive", "return", "visit"),
        antonyms = listOf("go", "leave"),
        inflections = listOf(
            SeedInflection("came", "V2", "Past tense of come"),
            SeedInflection("coming", "V-ing", "Present participle of come"),
            SeedInflection("comes", "V-s", "Third-person singular of come"),
        ),
    ),
    RawSeedEntry(
        headword = "break", lang = 1, pos = "v", shortGloss = "memecahkan; istirahat", freqRank = 31,
        ipa = "/breɪk/", respelling = "brayk",
        verbForms = SeedVerbForms("break", "broke", "broken", "breaking", "breaks"),
        senses = listOf(
            enSense(
                "To separate into pieces suddenly or violently.", "memecahkan, mematahkan",
                "Be careful not to break that glass." to "Hati-hati jangan sampai memecahkan gelas itu.",
            ),
            enSense(
                "To pause work or activity briefly.", "beristirahat sejenak",
                "Let's take a short break." to "Mari kita beristirahat sebentar.",
            ),
        ),
        synonyms = listOf("destroy", "stop"),
        antonyms = listOf("fix", "build", "make"),
        inflections = listOf(
            SeedInflection("broke", "V2", "Past tense of break"),
            SeedInflection("broken", "V3", "Past participle of break"),
            SeedInflection("breaking", "V-ing", "Present participle of break"),
            SeedInflection("breaks", "V-s", "Third-person singular of break"),
        ),
    ),
    RawSeedEntry(
        headword = "choose", lang = 1, pos = "v", shortGloss = "memilih", freqRank = 35,
        ipa = "/tʃuːz/", respelling = "chooz",
        verbForms = SeedVerbForms("choose", "chose", "chosen", "choosing", "chooses"),
        senses = listOf(
            enSense(
                "To pick out or select as the best or most appropriate.", "memilih, menentukan",
                "Choose the option that fits your schedule." to "Pilih opsi yang sesuai dengan jadwalmu.",
            ),
        ),
        synonyms = listOf("pick", "select", "decide"),
        antonyms = listOf("leave", "drop"),
        inflections = listOf(
            SeedInflection("chose", "V2", "Past tense of choose"),
            SeedInflection("chosen", "V3", "Past participle of choose"),
            SeedInflection("choosing", "V-ing", "Present participle of choose"),
            SeedInflection("chooses", "V-s", "Third-person singular of choose"),
        ),
    ),
    RawSeedEntry(
        headword = "fly", lang = 1, pos = "v", shortGloss = "terbang; lalat", freqRank = 38,
        ipa = "/flaɪ/", respelling = "fly",
        verbForms = SeedVerbForms("fly", "flew", "flown", "flying", "flies"),
        senses = listOf(
            enSense(
                "To move through the air using wings or an aircraft.", "terbang, naik pesawat",
                "They flew to Yogyakarta this morning." to "Mereka terbang ke Yogyakarta pagi ini.",
            ),
        ),
        synonyms = listOf("travel", "move"),
        antonyms = listOf("land", "fall"),
        inflections = listOf(
            SeedInflection("flew", "V2", "Past tense of fly"),
            SeedInflection("flown", "V3", "Past participle of fly"),
            SeedInflection("flying", "V-ing", "Present participle of fly"),
            SeedInflection("flies", "V-s", "Third-person singular of fly"),
        ),
    ),
    RawSeedEntry(
        headword = "run", lang = 1, pos = "v", shortGloss = "berlari; menjalankan", freqRank = 13,
        ipa = "/rʌn/", respelling = "ran",
        verbForms = SeedVerbForms("run", "ran", "run", "running", "runs"),
        senses = listOf(
            enSense(
                "To move at a speed faster than a walk.", "berlari",
                "He runs five kilometers every morning." to "Dia berlari lima kilometer setiap pagi.",
            ),
            enSense(
                "To manage, operate, or execute a program or business.", "menjalankan, mengelola",
                "The app runs smoothly without internet." to "Aplikasi ini berjalan lancar tanpa internet.",
            ),
        ),
        synonyms = listOf("move", "walk", "lead"),
        antonyms = listOf("stop", "stay"),
        inflections = listOf(
            SeedInflection("ran", "V2", "Past tense of run"),
            SeedInflection("running", "V-ing", "Present participle of run"),
            SeedInflection("runs", "V-s", "Third-person singular of run"),
        ),
    ),
    RawSeedEntry(
        headword = "know", lang = 1, pos = "v", shortGloss = "tahu; mengenal; mengetahui", freqRank = 7,
        ipa = "/noʊ/", respelling = "noh",
        verbForms = SeedVerbForms("know", "knew", "known", "knowing", "knows"),
        senses = listOf(
            enSense(
                "To be aware of through observation, inquiry, or information.", "tahu, mengetahui",
                "Do you know where the library is?" to "Apakah kamu tahu di mana perpustakaannya?",
            ),
            enSense(
                "To be familiar with a person, place, or skill.", "mengenal, menguasai",
                "She knows this neighborhood well." to "Dia sangat mengenal lingkungan ini.",
            ),
        ),
        synonyms = listOf("learn", "understand"),
        antonyms = listOf("forget"),
        inflections = listOf(
            SeedInflection("knew", "V2", "Past tense of know"),
            SeedInflection("known", "V3", "Past participle of know"),
            SeedInflection("knowing", "V-ing", "Present participle of know"),
            SeedInflection("knows", "V-s", "Third-person singular of know"),
        ),
    ),
    RawSeedEntry(
        headword = "think", lang = 1, pos = "v", shortGloss = "berpikir; mengira", freqRank = 9,
        ipa = "/θɪŋk/", respelling = "thingk",
        verbForms = SeedVerbForms("think", "thought", "thought", "thinking", "thinks"),
        senses = listOf(
            enSense(
                "To use one's mind to consider or reason.", "berpikir, merenungkan",
                "Think carefully before you answer." to "Berpikirlah matang sebelum menjawab.",
            ),
            enSense(
                "To hold a belief or opinion about something.", "mengira, berpendapat",
                "I think today will be sunny." to "Saya kira hari ini akan cerah.",
            ),
        ),
        synonyms = listOf("believe", "plan", "understand"),
        antonyms = listOf("forget"),
        inflections = listOf(
            SeedInflection("thought", "V2/V3", "Past / Past participle of think"),
            SeedInflection("thinking", "V-ing", "Present participle of think"),
            SeedInflection("thinks", "V-s", "Third-person singular of think"),
        ),
    ),
    RawSeedEntry(
        headword = "buy", lang = 1, pos = "v", shortGloss = "membeli", freqRank = 20,
        ipa = "/baɪ/", respelling = "by",
        verbForms = SeedVerbForms("buy", "bought", "bought", "buying", "buys"),
        senses = listOf(
            enSense(
                "To obtain in exchange for payment.", "membeli",
                "We bought fresh fruit at the market." to "Kami membeli buah segar di pasar.",
            ),
        ),
        synonyms = listOf("pay"),
        antonyms = listOf("sell", "give"),
        inflections = listOf(
            SeedInflection("bought", "V2/V3", "Past / Past participle of buy"),
            SeedInflection("buying", "V-ing", "Present participle of buy"),
            SeedInflection("buys", "V-s", "Third-person singular of buy"),
        ),
    ),
    RawSeedEntry(
        headword = "sell", lang = 1, pos = "v", shortGloss = "menjual", freqRank = 24,
        ipa = "/sɛl/", respelling = "sel",
        verbForms = SeedVerbForms("sell", "sold", "sold", "selling", "sells"),
        senses = listOf(
            enSense(
                "To give or hand over in exchange for money.", "menjual",
                "That shop sells local coffee beans." to "Toko itu menjual biji kopi lokal.",
            ),
        ),
        synonyms = listOf("trade"),
        antonyms = listOf("buy"),
        inflections = listOf(
            SeedInflection("sold", "V2/V3", "Past / Past participle of sell"),
            SeedInflection("selling", "V-ing", "Present participle of sell"),
            SeedInflection("sells", "V-s", "Third-person singular of sell"),
        ),
    ),
    RawSeedEntry(
        headword = "bring", lang = 1, pos = "v", shortGloss = "membawa", freqRank = 19,
        ipa = "/brɪŋ/", respelling = "bring",
        verbForms = SeedVerbForms("bring", "brought", "brought", "bringing", "brings"),
        senses = listOf(
            enSense(
                "To carry or accompany someone or something to a place.", "membawa, mendatangkan",
                "Please bring your notebook tomorrow." to "Tolong bawa buku catatanmu besok.",
            ),
        ),
        synonyms = listOf("take", "carry"),
        antonyms = listOf("leave", "send"),
        inflections = listOf(
            SeedInflection("brought", "V2/V3", "Past / Past participle of bring"),
            SeedInflection("bringing", "V-ing", "Present participle of bring"),
            SeedInflection("brings", "V-s", "Third-person singular of bring"),
        ),
    ),
    RawSeedEntry(
        headword = "begin", lang = 1, pos = "v", shortGloss = "mulai; memulai", freqRank = 21,
        ipa = "/bɪˈɡɪn/", respelling = "bi-GIN",
        verbForms = SeedVerbForms("begin", "began", "begun", "beginning", "begins"),
        senses = listOf(
            enSense(
                "To perform or undergo the first part of an action.", "mulai, memulai",
                "The lesson begins at eight o'clock." to "Pelajaran dimulai pukul delapan.",
            ),
        ),
        synonyms = listOf("start", "open"),
        antonyms = listOf("end", "finish", "stop"),
        inflections = listOf(
            SeedInflection("began", "V2", "Past tense of begin"),
            SeedInflection("begun", "V3", "Past participle of begin"),
            SeedInflection("beginning", "V-ing", "Present participle of begin"),
            SeedInflection("begins", "V-s", "Third-person singular of begin"),
        ),
    ),
    RawSeedEntry(
        headword = "drink", lang = 1, pos = "v", shortGloss = "minum; minuman", freqRank = 27,
        ipa = "/drɪŋk/", respelling = "dringk",
        verbForms = SeedVerbForms("drink", "drank", "drunk", "drinking", "drinks"),
        senses = listOf(
            enSense(
                "To take a liquid into the mouth and swallow.", "minum",
                "Drink plenty of water during hot weather." to "Minum banyak air saat cuaca panas.",
            ),
        ),
        synonyms = listOf("eat", "water"),
        inflections = listOf(
            SeedInflection("drank", "V2", "Past tense of drink"),
            SeedInflection("drunk", "V3", "Past participle of drink"),
            SeedInflection("drinking", "V-ing", "Present participle of drink"),
            SeedInflection("drinks", "V-s", "Third-person singular of drink"),
        ),
    ),
    RawSeedEntry(
        headword = "sleep", lang = 1, pos = "v", shortGloss = "tidur", freqRank = 30,
        ipa = "/sliːp/", respelling = "sleep",
        verbForms = SeedVerbForms("sleep", "slept", "slept", "sleeping", "sleeps"),
        senses = listOf(
            enSense(
                "To rest with the eyes closed and mind inactive.", "tidur",
                "Try to sleep at least seven hours." to "Usahakan tidur setidaknya tujuh jam.",
            ),
        ),
        synonyms = listOf("rest"),
        antonyms = listOf("wake"),
        inflections = listOf(
            SeedInflection("slept", "V2/V3", "Past / Past participle of sleep"),
            SeedInflection("sleeping", "V-ing", "Present participle of sleep"),
            SeedInflection("sleeps", "V-s", "Third-person singular of sleep"),
        ),
    ),
    RawSeedEntry(
        headword = "wake", lang = 1, pos = "v", shortGloss = "bangun; membangunkan", freqRank = 48,
        ipa = "/weɪk/", respelling = "wayk",
        verbForms = SeedVerbForms("wake", "woke", "woken", "waking", "wakes"),
        senses = listOf(
            enSense(
                "To emerge from sleep or stop sleeping.", "bangun tidur, terjaga",
                "I woke up before the alarm rang." to "Saya bangun sebelum alarm berbunyi.",
            ),
        ),
        synonyms = listOf("rise", "start"),
        antonyms = listOf("sleep"),
        inflections = listOf(
            SeedInflection("woke", "V2", "Past tense of wake"),
            SeedInflection("woken", "V3", "Past participle of wake"),
            SeedInflection("waking", "V-ing", "Present participle of wake"),
            SeedInflection("wakes", "V-s", "Third-person singular of wake"),
        ),
    ),
    RawSeedEntry(
        headword = "find", lang = 1, pos = "v", shortGloss = "menemukan", freqRank = 15,
        ipa = "/faɪnd/", respelling = "fynd",
        verbForms = SeedVerbForms("find", "found", "found", "finding", "finds"),
        senses = listOf(
            enSense(
                "To discover or locate something lost or sought.", "menemukan, mendapati",
                "Did you find your missing keys?" to "Apakah kamu menemukan kuncimu yang hilang?",
            ),
        ),
        synonyms = listOf("search", "learn"),
        antonyms = listOf("lose"),
        inflections = listOf(
            SeedInflection("found", "V2/V3", "Past / Past participle of find"),
            SeedInflection("finding", "V-ing", "Present participle of find"),
            SeedInflection("finds", "V-s", "Third-person singular of find"),
        ),
    ),
    RawSeedEntry(
        headword = "lose", lang = 1, pos = "v", shortGloss = "kehilangan; kalah", freqRank = 33,
        ipa = "/luːz/", respelling = "looz",
        verbForms = SeedVerbForms("lose", "lost", "lost", "losing", "loses"),
        senses = listOf(
            enSense(
                "To be deprived of or cease to have something.", "kehilangan",
                "Don't lose your boarding pass." to "Jangan sampai kehilangan boarding pass-mu.",
            ),
            enSense(
                "To fail to win a game or contest.", "kalah",
                "They refused to lose without trying." to "Mereka menolak kalah tanpa berusaha.",
            ),
        ),
        synonyms = listOf("drop", "miss"),
        antonyms = listOf("find", "win", "keep"),
        inflections = listOf(
            SeedInflection("lost", "V2/V3", "Past / Past participle of lose"),
            SeedInflection("losing", "V-ing", "Present participle of lose"),
            SeedInflection("loses", "V-s", "Third-person singular of lose"),
        ),
    ),
    RawSeedEntry(
        headword = "build", lang = 1, pos = "v", shortGloss = "membangun; menyusun", freqRank = 26,
        ipa = "/bɪld/", respelling = "bild",
        verbForms = SeedVerbForms("build", "built", "built", "building", "builds"),
        senses = listOf(
            enSense(
                "To construct something by putting parts together.", "membangun, mendirikan",
                "They built a new bridge across the canal." to "Mereka membangun jembatan baru di atas kanal.",
            ),
        ),
        synonyms = listOf("make", "create"),
        antonyms = listOf("break", "destroy"),
        inflections = listOf(
            SeedInflection("built", "V2/V3", "Past / Past participle of build"),
            SeedInflection("building", "V-ing", "Present participle / gedung"),
            SeedInflection("builds", "V-s", "Third-person singular of build"),
        ),
    ),
    RawSeedEntry(
        headword = "send", lang = 1, pos = "v", shortGloss = "mengirim", freqRank = 28,
        ipa = "/sɛnd/", respelling = "send",
        verbForms = SeedVerbForms("send", "sent", "sent", "sending", "sends"),
        senses = listOf(
            enSense(
                "To cause to go or be taken to a destination.", "mengirim, mengirimkan",
                "I sent the summary by email." to "Saya mengirim ringkasan itu lewat surel.",
            ),
        ),
        synonyms = listOf("give", "bring"),
        antonyms = listOf("take", "keep"),
        inflections = listOf(
            SeedInflection("sent", "V2/V3", "Past / Past participle of send"),
            SeedInflection("sending", "V-ing", "Present participle of send"),
            SeedInflection("sends", "V-s", "Third-person singular of send"),
        ),
    ),
    RawSeedEntry(
        headword = "hold", lang = 1, pos = "v", shortGloss = "memegang; mengadakan", freqRank = 32,
        ipa = "/hoʊld/", respelling = "hohld",
        verbForms = SeedVerbForms("hold", "held", "held", "holding", "holds"),
        senses = listOf(
            enSense(
                "To grasp, carry, or support with the hands.", "memegang, menahan",
                "Hold the handle firmly." to "Pegang gagangnya dengan kuat.",
            ),
            enSense(
                "To organize or host an event or meeting.", "mengadakan, menyelenggarakan",
                "The club holds meetings on Fridays." to "Klub itu mengadakan rapat setiap Jumat.",
            ),
        ),
        synonyms = listOf("keep", "carry", "take"),
        antonyms = listOf("drop", "leave"),
        inflections = listOf(
            SeedInflection("held", "V2/V3", "Past / Past participle of hold"),
            SeedInflection("holding", "V-ing", "Present participle of hold"),
            SeedInflection("holds", "V-s", "Third-person singular of hold"),
        ),
    ),
    RawSeedEntry(
        headword = "keep", lang = 1, pos = "v", shortGloss = "menyimpan; menjaga; tetap", freqRank = 17,
        ipa = "/kiːp/", respelling = "keep",
        verbForms = SeedVerbForms("keep", "kept", "kept", "keeping", "keeps"),
        senses = listOf(
            enSense(
                "To retain possession of something.", "menyimpan, mempertahankan",
                "Keep the receipt in your wallet." to "Simpan struknya di dompetmu.",
            ),
            enSense(
                "To continue in a specified condition.", "tetap, menjaga",
                "Keep the door closed at night." to "Biarkan pintu tetap tertutup di malam hari.",
            ),
        ),
        synonyms = listOf("hold", "save", "stay"),
        antonyms = listOf("give", "drop", "lose"),
        inflections = listOf(
            SeedInflection("kept", "V2/V3", "Past / Past participle of keep"),
            SeedInflection("keeping", "V-ing", "Present participle of keep"),
            SeedInflection("keeps", "V-s", "Third-person singular of keep"),
        ),
    ),
    RawSeedEntry(
        headword = "leave", lang = 1, pos = "v", shortGloss = "meninggalkan; berangkat", freqRank = 23,
        ipa = "/liːv/", respelling = "leev",
        verbForms = SeedVerbForms("leave", "left", "left", "leaving", "leaves"),
        senses = listOf(
            enSense(
                "To go away from a place or person.", "meninggalkan, berangkat",
                "The train leaves at nine sharp." to "Kereta berangkat tepat pukul sembilan.",
            ),
        ),
        synonyms = listOf("go", "drop"),
        antonyms = listOf("stay", "come", "arrive"),
        inflections = listOf(
            SeedInflection("left", "V2/V3", "Past / Past participle of leave"),
            SeedInflection("leaving", "V-ing", "Present participle of leave"),
            SeedInflection("leaves", "V-s", "Third-person singular of leave"),
        ),
    ),
    RawSeedEntry(
        headword = "say", lang = 1, pos = "v", shortGloss = "berkata; mengatakan", freqRank = 1,
        ipa = "/seɪ/", respelling = "say",
        verbForms = SeedVerbForms("say", "said", "said", "saying", "says"),
        senses = listOf(
            enSense(
                "To utter words to convey information or feeling.", "berkata, mengatakan",
                "She said the meeting starts soon." to "Dia mengatakan rapat akan segera dimulai.",
            ),
        ),
        synonyms = listOf("speak", "tell", "talk"),
        antonyms = listOf("listen"),
        inflections = listOf(
            SeedInflection("said", "V2/V3", "Past / Past participle of say"),
            SeedInflection("saying", "V-ing", "Present participle of say"),
            SeedInflection("says", "V-s", "Third-person singular of say"),
        ),
    ),
    RawSeedEntry(
        headword = "tell", lang = 1, pos = "v", shortGloss = "memberitahu; menceritakan", freqRank = 12,
        ipa = "/tɛl/", respelling = "tel",
        verbForms = SeedVerbForms("tell", "told", "told", "telling", "tells"),
        senses = listOf(
            enSense(
                "To communicate information, facts, or a story to someone.", "memberitahu, menceritakan",
                "Tell me about your journey." to "Ceritakan padaku tentang perjalananmu.",
            ),
        ),
        synonyms = listOf("say", "speak", "talk"),
        antonyms = listOf("listen", "hide"),
        inflections = listOf(
            SeedInflection("told", "V2/V3", "Past / Past participle of tell"),
            SeedInflection("telling", "V-ing", "Present participle of tell"),
            SeedInflection("tells", "V-s", "Third-person singular of tell"),
        ),
    ),
    RawSeedEntry(
        headword = "teach", lang = 1, pos = "v", shortGloss = "mengajar; mendidik", freqRank = 41,
        ipa = "/tiːtʃ/", respelling = "teech",
        verbForms = SeedVerbForms("teach", "taught", "taught", "teaching", "teaches"),
        senses = listOf(
            enSense(
                "To impart knowledge or skill to someone.", "mengajar, mengajarkan",
                "He teaches math at a local school." to "Dia mengajar matematika di sekolah setempat.",
            ),
        ),
        synonyms = listOf("help", "lead"),
        antonyms = listOf("learn", "study"),
        inflections = listOf(
            SeedInflection("taught", "V2/V3", "Past / Past participle of teach"),
            SeedInflection("teaching", "V-ing", "Present participle of teach"),
            SeedInflection("teaches", "V-s", "Third-person singular of teach"),
        ),
    ),
    RawSeedEntry(
        headword = "learn", lang = 1, pos = "v", shortGloss = "belajar; mempelajari", freqRank = 18,
        ipa = "/lɜːrn/", respelling = "lurn",
        verbForms = SeedVerbForms("learn", "learned", "learned", "learning", "learns"),
        senses = listOf(
            enSense(
                "To gain knowledge or skill through study or experience.", "belajar, mempelajari",
                "Children learn new words rapidly." to "Anak-anak mempelajari kata baru dengan cepat.",
            ),
        ),
        synonyms = listOf("study", "know", "read"),
        antonyms = listOf("teach", "forget"),
        inflections = listOf(
            SeedInflection("learned", "V2/V3", "Past / Past participle of learn"),
            SeedInflection("learnt", "V2/V3", "British past form of learn"),
            SeedInflection("learning", "V-ing", "Present participle of learn"),
        ),
    ),
    RawSeedEntry(
        headword = "forget", lang = 1, pos = "v", shortGloss = "lupa; melupakan", freqRank = 39,
        ipa = "/fərˈɡɛt/", respelling = "fur-GET",
        verbForms = SeedVerbForms("forget", "forgot", "forgotten", "forgetting", "forgets"),
        senses = listOf(
            enSense(
                "To fail to remember something.", "lupa, melupakan",
                "Don't forget to lock the front gate." to "Jangan lupa mengunci gerbang depan.",
            ),
        ),
        synonyms = listOf("lose", "miss"),
        antonyms = listOf("remember", "know"),
        inflections = listOf(
            SeedInflection("forgot", "V2", "Past tense of forget"),
            SeedInflection("forgotten", "V3", "Past participle of forget"),
            SeedInflection("forgetting", "V-ing", "Present participle of forget"),
        ),
    ),
    RawSeedEntry(
        headword = "understand", lang = 1, pos = "v", shortGloss = "mengerti; memahami", freqRank = 20,
        ipa = "/ˌʌndərˈstænd/", respelling = "un-der-STAND",
        verbForms = SeedVerbForms("understand", "understood", "understood", "understanding", "understands"),
        senses = listOf(
            enSense(
                "To perceive the intended meaning of words or actions.", "memahami, mengerti",
                "I understand the instructions clearly." to "Saya memahami petunjuknya dengan jelas.",
            ),
        ),
        synonyms = listOf("know", "learn"),
        antonyms = listOf("forget"),
        inflections = listOf(
            SeedInflection("understood", "V2/V3", "Past / Past participle of understand"),
            SeedInflection("understanding", "V-ing", "Present participle / pemahaman"),
        ),
    ),
    RawSeedEntry(
        headword = "sing", lang = 1, pos = "v", shortGloss = "bernyanyi", freqRank = 49,
        ipa = "/sɪŋ/", respelling = "sing",
        verbForms = SeedVerbForms("sing", "sang", "sung", "singing", "sings"),
        senses = listOf(
            enSense(
                "To produce musical sounds with the voice.", "bernyanyi, menyanyikan",
                "They sang together around the campfire." to "Mereka bernyanyi bersama di sekitar api unggun.",
            ),
        ),
        synonyms = listOf("speak"),
        inflections = listOf(
            SeedInflection("sang", "V2", "Past tense of sing"),
            SeedInflection("sung", "V3", "Past participle of sing"),
            SeedInflection("singing", "V-ing", "Present participle of sing"),
        ),
    ),
    RawSeedEntry(
        headword = "swim", lang = 1, pos = "v", shortGloss = "berenang", freqRank = 53,
        ipa = "/swɪm/", respelling = "swim",
        verbForms = SeedVerbForms("swim", "swam", "swum", "swimming", "swims"),
        senses = listOf(
            enSense(
                "To propel the body through water using limbs.", "berenang",
                "The kids swam in the clear lake." to "Anak-anak berenang di danau yang jernih.",
            ),
        ),
        synonyms = listOf("move", "water"),
        inflections = listOf(
            SeedInflection("swam", "V2", "Past tense of swim"),
            SeedInflection("swum", "V3", "Past participle of swim"),
            SeedInflection("swimming", "V-ing", "Present participle of swim"),
        ),
    ),
    RawSeedEntry(
        headword = "win", lang = 1, pos = "v", shortGloss = "menang; memenangkan", freqRank = 34,
        ipa = "/wɪn/", respelling = "win",
        verbForms = SeedVerbForms("win", "won", "won", "winning", "wins"),
        senses = listOf(
            enSense(
                "To be victorious in a contest, game, or effort.", "menang, memenangkan",
                "Our team won the championship." to "Tim kami memenangkan kejuaraan.",
            ),
        ),
        synonyms = listOf("achieve", "earn"),
        antonyms = listOf("lose"),
        inflections = listOf(
            SeedInflection("won", "V2/V3", "Past / Past participle of win"),
            SeedInflection("winning", "V-ing", "Present participle of win"),
            SeedInflection("wins", "V-s", "Third-person singular of win"),
        ),
    ),
    RawSeedEntry(
        headword = "fall", lang = 1, pos = "v", shortGloss = "jatuh; musim gugur", freqRank = 36,
        ipa = "/fɔːl/", respelling = "fawl",
        verbForms = SeedVerbForms("fall", "fell", "fallen", "falling", "falls"),
        senses = listOf(
            enSense(
                "To drop downward freely under gravity.", "jatuh, terjatuh",
                "Leaves fall slowly in autumn." to "Daun-daun jatuh perlahan di musim gugur.",
            ),
        ),
        synonyms = listOf("drop"),
        antonyms = listOf("rise", "fly"),
        inflections = listOf(
            SeedInflection("fell", "V2", "Past tense of fall"),
            SeedInflection("fallen", "V3", "Past participle of fall"),
            SeedInflection("falling", "V-ing", "Present participle of fall"),
        ),
    ),
    RawSeedEntry(
        headword = "rise", lang = 1, pos = "v", shortGloss = "naik; terbit; bangkit", freqRank = 43,
        ipa = "/raɪz/", respelling = "ryz",
        verbForms = SeedVerbForms("rise", "rose", "risen", "rising", "rises"),
        senses = listOf(
            enSense(
                "To move upward or increase in height or value.", "naik, meningkat, terbit",
                "The sun rises over the hills." to "Matahari terbit di balik perbukitan.",
            ),
        ),
        synonyms = listOf("grow", "wake"),
        antonyms = listOf("fall", "drop"),
        inflections = listOf(
            SeedInflection("rose", "V2", "Past tense of rise"),
            SeedInflection("risen", "V3", "Past participle of rise"),
            SeedInflection("rising", "V-ing", "Present participle of rise"),
        ),
    ),
    RawSeedEntry(
        headword = "grow", lang = 1, pos = "v", shortGloss = "tumbuh; berkembang", freqRank = 37,
        ipa = "/ɡroʊ/", respelling = "groh",
        verbForms = SeedVerbForms("grow", "grew", "grown", "growing", "grows"),
        senses = listOf(
            enSense(
                "To increase in size, number, or maturity over time.", "tumbuh, berkembang",
                "The seedlings grew rapidly after the rain." to "Bibit-bibit itu tumbuh pesat setelah hujan.",
            ),
        ),
        synonyms = listOf("rise", "build"),
        antonyms = listOf("fall", "decrease"),
        inflections = listOf(
            SeedInflection("grew", "V2", "Past tense of grow"),
            SeedInflection("grown", "V3", "Past participle of grow"),
            SeedInflection("growing", "V-ing", "Present participle of grow"),
        ),
    ),
    RawSeedEntry(
        headword = "feel", lang = 1, pos = "v", shortGloss = "merasa; merasakan", freqRank = 16,
        ipa = "/fiːl/", respelling = "feel",
        verbForms = SeedVerbForms("feel", "felt", "felt", "feeling", "feels"),
        senses = listOf(
            enSense(
                "To experience an emotion or physical sensation.", "merasa, merasakan",
                "I feel much calmer today." to "Saya merasa jauh lebih tenang hari ini.",
            ),
        ),
        synonyms = listOf("sense", "touch"),
        inflections = listOf(
            SeedInflection("felt", "V2/V3", "Past / Past participle of feel"),
            SeedInflection("feeling", "V-ing", "Present participle / perasaan"),
        ),
    ),
    RawSeedEntry(
        headword = "hide", lang = 1, pos = "v", shortGloss = "bersembunyi; menyembunyikan", freqRank = 58,
        ipa = "/haɪd/", respelling = "hyd",
        verbForms = SeedVerbForms("hide", "hid", "hidden", "hiding", "hides"),
        senses = listOf(
            enSense(
                "To put or keep out of sight.", "menyembunyikan, bersembunyi",
                "The kitten hid beneath the sofa." to "Anak kucing itu bersembunyi di bawah sofa.",
            ),
        ),
        synonyms = listOf("cover"),
        antonyms = listOf("show", "see", "find"),
        inflections = listOf(
            SeedInflection("hid", "V2", "Past tense of hide"),
            SeedInflection("hidden", "V3", "Past participle of hide"),
            SeedInflection("hiding", "V-ing", "Present participle of hide"),
        ),
    ),
    RawSeedEntry(
        headword = "throw", lang = 1, pos = "v", shortGloss = "melempar", freqRank = 54,
        ipa = "/θroʊ/", respelling = "throh",
        verbForms = SeedVerbForms("throw", "threw", "thrown", "throwing", "throws"),
        senses = listOf(
            enSense(
                "To propel something through the air by arm motion.", "melempar, melemparkan",
                "Throw the ball toward the basket." to "Lempar bola ke arah keranjang.",
            ),
        ),
        synonyms = listOf("drop", "send"),
        antonyms = listOf("catch", "hold"),
        inflections = listOf(
            SeedInflection("threw", "V2", "Past tense of throw"),
            SeedInflection("thrown", "V3", "Past participle of throw"),
            SeedInflection("throwing", "V-ing", "Present participle of throw"),
        ),
    ),
    RawSeedEntry(
        headword = "catch", lang = 1, pos = "v", shortGloss = "menangkap; menyusul", freqRank = 44,
        ipa = "/kætʃ/", respelling = "kach",
        verbForms = SeedVerbForms("catch", "caught", "caught", "catching", "catches"),
        senses = listOf(
            enSense(
                "To intercept and hold a moving object.", "menangkap",
                "She caught the keys in mid-air." to "Dia menangkap kunci itu di udara.",
            ),
        ),
        synonyms = listOf("hold", "take"),
        antonyms = listOf("throw", "drop", "miss"),
        inflections = listOf(
            SeedInflection("caught", "V2/V3", "Past / Past participle of catch"),
            SeedInflection("catching", "V-ing", "Present participle of catch"),
        ),
    ),
    RawSeedEntry(
        headword = "draw", lang = 1, pos = "v", shortGloss = "menggambar; menarik", freqRank = 45,
        ipa = "/drɔː/", respelling = "draw",
        verbForms = SeedVerbForms("draw", "drew", "drawn", "drawing", "draws"),
        senses = listOf(
            enSense(
                "To produce a picture or diagram with a pen or pencil.", "menggambar, melukis",
                "He drew a simple map of the campus." to "Dia menggambar peta sederhana kampus.",
            ),
        ),
        synonyms = listOf("create", "pull"),
        antonyms = listOf("push"),
        inflections = listOf(
            SeedInflection("drew", "V2", "Past tense of draw"),
            SeedInflection("drawn", "V3", "Past participle of draw"),
            SeedInflection("drawing", "V-ing", "Present participle / gambar"),
        ),
    ),
    RawSeedEntry(
        headword = "cut", lang = 1, pos = "v", shortGloss = "memotong; mengurangi", freqRank = 30,
        ipa = "/kʌt/", respelling = "kat",
        verbForms = SeedVerbForms("cut", "cut", "cut", "cutting", "cuts"),
        senses = listOf(
            enSense(
                "To divide or open using a sharp tool.", "memotong, mengiris",
                "Cut the vegetables into small cubes." to "Potong sayuran menjadi dadu kecil.",
            ),
        ),
        synonyms = listOf("break", "decrease"),
        antonyms = listOf("build", "fix", "join"),
        inflections = listOf(
            SeedInflection("cutting", "V-ing", "Present participle of cut"),
            SeedInflection("cuts", "V-s", "Third-person singular of cut"),
        ),
    ),
    RawSeedEntry(
        headword = "sit", lang = 1, pos = "v", shortGloss = "duduk", freqRank = 34,
        ipa = "/sɪt/", respelling = "sit",
        verbForms = SeedVerbForms("sit", "sat", "sat", "sitting", "sits"),
        senses = listOf(
            enSense(
                "To rest with the weight supported by the buttocks.", "duduk",
                "Please sit near the window." to "Silakan duduk di dekat jendela.",
            ),
        ),
        synonyms = listOf("rest", "stay"),
        antonyms = listOf("stand", "walk"),
        inflections = listOf(
            SeedInflection("sat", "V2/V3", "Past / Past participle of sit"),
            SeedInflection("sitting", "V-ing", "Present participle of sit"),
        ),
    ),
    RawSeedEntry(
        headword = "stand", lang = 1, pos = "v", shortGloss = "berdiri; bertahan", freqRank = 32,
        ipa = "/stænd/", respelling = "stand",
        verbForms = SeedVerbForms("stand", "stood", "stood", "standing", "stands"),
        senses = listOf(
            enSense(
                "To be in an upright position on one's feet.", "berdiri",
                "We stood in line for ten minutes." to "Kami berdiri mengantre selama sepuluh menit.",
            ),
        ),
        synonyms = listOf("rise", "stay"),
        antonyms = listOf("sit", "fall"),
        inflections = listOf(
            SeedInflection("stood", "V2/V3", "Past / Past participle of stand"),
            SeedInflection("standing", "V-ing", "Present participle of stand"),
        ),
    ),
    RawSeedEntry(
        headword = "wear", lang = 1, pos = "v", shortGloss = "memakai; mengenakan", freqRank = 40,
        ipa = "/wɛər/", respelling = "wair",
        verbForms = SeedVerbForms("wear", "wore", "worn", "wearing", "wears"),
        senses = listOf(
            enSense(
                "To have clothing, shoes, or accessories on one's body.", "memakai, mengenakan",
                "Wear a jacket; the breeze is chilly." to "Pakai jaket; anginnya agak dingin.",
            ),
        ),
        synonyms = listOf("carry"),
        inflections = listOf(
            SeedInflection("wore", "V2", "Past tense of wear"),
            SeedInflection("worn", "V3", "Past participle of wear"),
            SeedInflection("wearing", "V-ing", "Present participle of wear"),
        ),
    ),
    RawSeedEntry(
        headword = "pay", lang = 1, pos = "v", shortGloss = "membayar", freqRank = 27,
        ipa = "/peɪ/", respelling = "pay",
        verbForms = SeedVerbForms("pay", "paid", "paid", "paying", "pays"),
        senses = listOf(
            enSense(
                "To give money in exchange for goods or services.", "membayar",
                "You can pay with cash or card." to "Anda bisa membayar dengan tunai atau kartu.",
            ),
        ),
        synonyms = listOf("buy", "earn"),
        inflections = listOf(
            SeedInflection("paid", "V2/V3", "Past / Past participle of pay"),
            SeedInflection("paying", "V-ing", "Present participle of pay"),
        ),
    ),
    RawSeedEntry(
        headword = "hear", lang = 1, pos = "v", shortGloss = "mendengar", freqRank = 22,
        ipa = "/hɪər/", respelling = "heer",
        verbForms = SeedVerbForms("hear", "heard", "heard", "hearing", "hears"),
        senses = listOf(
            enSense(
                "To perceive sound with the ear.", "mendengar, mendengarkan",
                "I heard raindrops on the roof." to "Saya mendengar tetes hujan di atap.",
            ),
        ),
        synonyms = listOf("listen"),
        inflections = listOf(
            SeedInflection("heard", "V2/V3", "Past / Past participle of hear"),
            SeedInflection("hearing", "V-ing", "Present participle / pendengaran"),
        ),
    ),
    RawSeedEntry(
        headword = "meet",
        lang = 1, pos = "v", shortGloss = "bertemu", freqRank = 20,
        ipa = "/miːt/", respelling = "meet",
        verbForms = SeedVerbForms("meet", "met", "met", "meeting", "meets"),
        senses = listOf(
            enSense(
                "To come into the presence of someone.", "bertemu, berjumpa",
                "Let's meet at the café after class." to "Ayo bertemu di kafe setelah kelas.",
            ),
        ),
        synonyms = listOf("visit", "join"),
        antonyms = listOf("leave"),
        inflections = listOf(
            SeedInflection("met", "V2/V3", "Past / Past participle of meet"),
            SeedInflection("meeting", "V-ing", "Present participle / rapat"),
        ),
    ),
    RawSeedEntry(
        headword = "lead",
        lang = 1, pos = "v", shortGloss = "memimpin; mengarahkan", freqRank = 45,
        ipa = "/liːd/", respelling = "leed",
        verbForms = SeedVerbForms("lead", "led", "led", "leading", "leads"),
        senses = listOf(
            enSense(
                "To guide or direct a group or effort.", "memimpin, mengarahkan",
                "She led the workshop with clarity." to "Dia memimpin lokakarya dengan jelas.",
            ),
        ),
        synonyms = listOf("guide", "run", "teach"),
        antonyms = listOf("follow"),
        inflections = listOf(
            SeedInflection("led", "V2/V3", "Past / Past participle of lead"),
            SeedInflection("leading", "V-ing", "Present participle of lead"),
        ),
    ),
)
