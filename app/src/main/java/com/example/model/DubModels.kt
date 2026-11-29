package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLang { AR, EN }

enum class PlayMode { PARALLEL, CHARACTER, SOLO }

enum class VoiceEffect(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val emoji: String
) {
    NORMAL("NORMAL", "طبيعي", "Normal", "🎙️"),
    CHIPMUNK("CHIPMUNK", "سنجاب", "Chipmunk", "🐿️"),
    MONSTER("MONSTER", "وحش", "Monster", "👹"),
    ROBOT("ROBOT", "روبوت", "Robot", "🤖"),
    ECHO("ECHO", "صدى", "Echo", "🏔️"),
    PHONE("PHONE", "هاتف", "Phone", "📞");

    companion object {
        fun fromId(raw: String): VoiceEffect =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class ReactionType(
    val id: String,
    val emoji: String,
    val labelAr: String,
    val labelEn: String
) {
    FIRE("FIRE", "🔥", "نار!", "Fire!"),
    LAUGH("LAUGH", "😂", "ضحك!", "Hilarious!"),
    STAR("STAR", "⭐", "نجم!", "Star!"),
    OSCAR("OSCAR", "🏆", "أوسكار!", "Oscar!");

    companion object {
        fun fromId(raw: String): ReactionType =
            entries.firstOrNull { it.name == raw } ?: FIRE
    }
}

enum class RoomStatus(val id: String) {
    LOBBY("LOBBY"),
    RECORDING("RECORDING"),
    SHOWCASE("SHOWCASE"),
    VOTING("VOTING"),
    RESULTS("RESULTS");

    companion object {
        fun fromId(raw: String): RoomStatus =
            entries.firstOrNull { it.name == raw } ?: LOBBY
    }
}

data class DubRole(
    val index: Int,
    val nameAr: String,
    val nameEn: String,
    val badgeColorHex: Long
)

data class DubCueLine(
    val index: Int,
    val roleIndex: Int,
    val promptAr: String,
    val promptEn: String,
    val hintAr: String,
    val hintEn: String,
    val durationSec: Int
)

data class DubScene(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val genreAr: String,
    val genreEn: String,
    @DrawableRes val imageRes: Int,
    val roles: List<DubRole>,
    val cues: List<DubCueLine>,
    val customVideoUri: String? = null
)

object BuiltInScenes {
    val all: List<DubScene> = listOf(
        DubScene(
            id = "alien_cockpit",
            titleAr = "ذعر في الفضاء",
            titleEn = "Cosmic Panic",
            genreAr = "خيال علمي كوميدي",
            genreEn = "Sci-Fi Comedy",
            imageRes = R.drawable.img_scene_alien,
            roles = listOf(
                DubRole(0, "القائد الفضائي", "Alien Captain", 0xFF00E5FF),
                DubRole(1, "رائد الفضاء المرتبك", "Clumsy Astronaut", 0xFFFF3D68)
            ),
            cues = listOf(
                DubCueLine(0, 0, "أخبرتك أن الزر الأحمر ليس للقهوة!", "I told you the red button is NOT for coffee!", "غضب مضحك", "Panicked yell", 4),
                DubCueLine(1, 1, "لكنه كان يشبه آلة الإسبريسو تماماً!", "Wait, it looked exactly like an espresso machine!", "تبرير مرتبك", "Nervous excuse", 4),
                DubCueLine(2, 0, "نحن الآن متجهون نحو ثقب أسود بسبب كوب لاتيه!", "We are flying into a black hole because of a latte!", "دراما مبالغ فيها", "Over-dramatic", 5),
                DubCueLine(3, 1, "على الأقل... رغوة الحليب ممتازة؟", "At least... the milk foam is great?", "همس خائف", "Tiny squeak", 4)
            )
        ),
        DubScene(
            id = "museum_heist",
            titleAr = "سرقة منتصف الليل",
            titleEn = "Midnight Museum",
            genreAr = "أكشن وكوميديا",
            genreEn = "Heist Comedy",
            imageRes = R.drawable.img_scene_heist,
            roles = listOf(
                DubRole(0, "اللص الراكون", "Sneaky Raccoon", 0xFFFFB800),
                DubRole(1, "الحارس المصدوم", "Panicked Guard", 0xFF00E5FF)
            ),
            cues = listOf(
                DubCueLine(0, 0, "تجمّد! هذه الجوهرة لي... أو لحظة، هل هذه بطاطس مقلية؟", "Freeze! This gem is mine... wait, is this a french fry?", "واثق ثم مرتبك", "Suave then confused", 5),
                DubCueLine(1, 1, "هل أنت راكون يرتدي معطف محقق؟!", "Are you a raccoon wearing a trench coat?!", "صدمة حقيقية", "Shocked gasp", 4),
                DubCueLine(2, 0, "أخرس! أنا أعمل متخفياً لصالح الموضة!", "Shh! I am undercover for high fashion!", "همس درامي", "Dramatic whisper", 4),
                DubCueLine(3, 1, "المصباح سقط مني... سأتظاهر أنني لم أرَ شيئاً!", "I dropped my flashlight... I'll pretend I saw nothing!", "هروب سريع", "Backing away", 4)
            )
        ),
        DubScene(
            id = "dragon_negotiation",
            titleAr = "إجازة التنين",
            titleEn = "Dragon's Day Off",
            genreAr = "فانتازيا ساخرة",
            genreEn = "Fantasy Spoof",
            imageRes = R.drawable.img_scene_dragon,
            roles = listOf(
                DubRole(0, "الفارس الصغير", "Tiny Knight", 0xFF00E5FF),
                DubRole(1, "التنين الكسول", "Sleepy Dragon", 0xFFA855F7)
            ),
            cues = listOf(
                DubCueLine(0, 0, "أيها التنين العظيم! لقد جئت لـ... يا إلهي، خوذتي تغطي عيني!", "Mighty dragon! I came to... oh no, my helmet is too big!", "حماس ينهار", "Heroic then clumsy", 5),
                DubCueLine(1, 1, "اسمع يا صغيري، اليوم عطلة نهاية الأسبوع ولا أنفث النار مجاناً.", "Listen kid, it's the weekend and I don't breathe fire for free.", "صوت عميق كسول", "Deep chill voice", 5),
                DubCueLine(2, 0, "هل تقبل الدفع بالتقسيط أو قسيمة بيتزا؟", "Do you accept installments or a pizza coupon?", "مفاوضة جادة", "Serious bargain", 4),
                DubCueLine(3, 1, "ضع البيتزا عند الكنز واخرج بهدوء!", "Leave the pizza by the gold and walk away!", "قهقهة شريرة", "Chuckle", 4)
            )
        ),
        DubScene(
            id = "podcaster_meltdown",
            titleAr = "انهيار البودكاست",
            titleEn = "Podcaster Meltdown",
            genreAr = "برامج حوارية",
            genreEn = "Talk Show Chaos",
            imageRes = R.drawable.img_studio_stage,
            roles = listOf(
                DubRole(0, "المذيع المندفع", "Hype Host", 0xFFFF3D68),
                DubRole(1, "الضيف الغامض", "Mystery Guest", 0xFFFFB800)
            ),
            cues = listOf(
                DubCueLine(0, 0, "أهلاً بكم في أقوى حلقة بالتاريخ! ضيفنا اليوم يدّعي أنه اخترع النوم!", "Welcome to the wildest episode! Today's guest claims he invented sleep!", "حماس مذيع", "Radio announcer", 5),
                DubCueLine(1, 1, "نعم، قبل عام 2010 كان الناس يحدقون بالسقف ثماني ساعات فقط.", "Yes, before 2010 people just stared at the ceiling for eight hours.", "جدية مضحكة", "Deadpan serious", 5),
                DubCueLine(0, 0, "هذا غير معقول! الميكروفون لا يتحمل هذه العبقرية!", "Unbelievable! The microphone can't handle this genius!", "انفعال مضحك", "Explosive hype", 4)
            )
        ),
        DubScene(
            id = "alien_hr_review",
            titleAr = "تقييم الأداء الفضائي",
            titleEn = "Alien HR Review",
            genreAr = "كوميديا مكاتب",
            genreEn = "Office Comedy",
            imageRes = R.drawable.img_scene_alien,
            roles = listOf(
                DubRole(0, "مدير الموارد الفضائية", "Alien HR Boss", 0xFF10B981),
                DubRole(1, "المتدرب الأرضي", "Earth Intern", 0xFFFF3D68)
            ),
            cues = listOf(
                DubCueLine(0, 0, "مكتوب هنا في ملفك أنك قدت المركبة بالخلف لمدة ساعتين!", "Says here on your review you flew the ship in reverse for two hours!", "نبرة مدير صارم", "Strict boss", 5),
                DubCueLine(1, 1, "كنت أبحث عن موقف سيارات قريب من المريخ!", "I was looking for parking near Mars!", "ارتباك", "Flustered intern", 4),
                DubCueLine(0, 0, "حسناً... لكن لا تتوقع زيادة في رواتب النجوم هذا الشهر!", "Fine... just don't expect a star-credit raise this month!", "تنهيدة", "Exasperated sigh", 4)
            )
        ),
        DubScene(
            id = "banana_alibi",
            titleAr = "حجة الموزة",
            titleEn = "The Banana Alibi",
            genreAr = "تحقيق بوليسي",
            genreEn = "Noir Spoof",
            imageRes = R.drawable.img_scene_heist,
            roles = listOf(
                DubRole(0, "المحقق الجاد", "Gritty Detective", 0xFF00E5FF),
                DubRole(1, "المشتبه به الدرامي", "Dramatic Suspect", 0xFFFF3D68)
            ),
            cues = listOf(
                DubCueLine(0, 0, "أين كنت ليلة الثلاثاء عندما اختفى الكرواسان الملكي؟", "Where were you Tuesday night when the royal croissant vanished?", "تحقيق غامض", "Noir gravel", 5),
                DubCueLine(1, 1, "أقسم لك يا حضرة المحقق... كنت أدرّب قطتي على الكونغ فو!", "I swear Detective... I was teaching my cat kung fu!", "بكاء تمثيلي", "Fake crying", 4),
                DubCueLine(0, 0, "قصة مقنعة... لكن لماذا القطة ترتدي تاجاً ذهبياً؟!", "Convincing story... then why is the cat wearing a golden crown?!", "كشف الحقيقة", "Plot twist!", 5)
            )
        )
    )

    fun findById(id: String): DubScene = all.firstOrNull { it.id == id } ?: all.first()
}

// --- Firestore Models ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val preferredLang: String = "ar",
    val gamesPlayed: Long = 0L,
    val wins: Long = 0L,
    val avatarColor: String = "#FF3D68",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedDub(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val sceneId: String = "",
    val sceneTitle: String = "",
    val mode: String = "SOLO",
    val effectSummary: String = "NORMAL",
    val durationMs: Long = 1000L,
    val audioChunks: List<String> = emptyList(),
    val lineLabels: List<String> = emptyList(),
    val lineEffects: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val code: String = "",
    val hostId: String = "",
    val mode: String = "PARALLEL",
    val sceneId: String = "alien_cockpit",
    val status: String = "LOBBY",
    val roundSeconds: Long = 90L,
    val showcaseIndex: Long = 0L,
    val winnerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val memberRoles: List<Long> = emptyList(),
    val memberSubmitted: List<Boolean> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomTake(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val lineIndex: Long = 0L,
    val roleIndex: Long = 0L,
    val effect: String = "NORMAL",
    val audioB64: String = "",
    val durationMs: Long = 1000L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomVote(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val targetUid: String = "",
    val reaction: String = "FIRE",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- Local Recording / Party Models ---

data class RecordedCueTake(
    val playerIndex: Int,
    val playerName: String,
    val lineIndex: Int,
    val roleIndex: Int,
    val effect: VoiceEffect,
    val pcm16k: ShortArray,
    val durationMs: Long
)

data class LocalPartySession(
    val mode: PlayMode,
    val scene: DubScene,
    val playerNames: List<String>,
    val takes: List<RecordedCueTake> = emptyList(),
    val votes: Map<Int, Int> = emptyMap() // playerIndex -> voteCount
)
