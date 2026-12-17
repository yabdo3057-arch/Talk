package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppLanguage(val code: String, val nativeLabel: String, val subtitle: String) {
    ENGLISH("en", "English", "Classic Paltalk Interface"),
    ARABIC("ar", "العربية", "واجهة عربية كاملة");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class ChatFontSize(val key: String, val bodySp: Float) {
    SMALL("small", 12f),
    MEDIUM("medium", 13.5f),
    LARGE("large", 16f);

    companion object {
        fun fromKey(key: String?): ChatFontSize =
            entries.firstOrNull { it.key == key } ?: MEDIUM
    }
}

enum class ChatFontStyle(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val fontFamily: FontFamily
) {
    DEFAULT("sans", "Classic", "كلاسيك", FontFamily.SansSerif),
    SERIF("serif", "Serif", "رسمي", FontFamily.Serif),
    MONO("mono", "Mono", "رقمي", FontFamily.Monospace),
    CURSIVE("cursive", "Script", "مزخرف", FontFamily.Cursive);

    companion object {
        fun fromKey(key: String?): ChatFontStyle =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

enum class ChatTextColor(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val color: Color
) {
    AUTO("auto", "Default", "تلقائي", Color(0xFF141B24)),
    NAVY("navy", "Blue", "أزرق", Color(0xFF0D47A1)),
    CRIMSON("red", "Red", "أحمر", Color(0xFFC62828)),
    EMERALD("green", "Green", "أخضر", Color(0xFF1B7A3E)),
    PURPLE("purple", "Purple", "موف", Color(0xFF6A1B9A)),
    GOLD("gold", "Gold", "ذهبي", Color(0xFF9A6000)),
    MAGENTA("pink", "Pink", "وردي", Color(0xFFAD1457)),
    TEAL("teal", "Teal", "تركواز", Color(0xFF00695C));

    companion object {
        fun fromKey(key: String?): ChatTextColor =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class MicMode(val key: String) {
    HOLD_TO_TALK("hold"),
    TAP_TO_TOGGLE("tap");

    companion object {
        fun fromKey(key: String?): MicMode =
            entries.firstOrNull { it.key == key } ?: HOLD_TO_TALK
    }
}

enum class WhisperPrivacy(val key: String, val labelEn: String, val labelAr: String) {
    EVERYONE("everyone", "Everyone", "الجميع"),
    PALS_ONLY("pals", "Pals Only", "الأصدقاء فقط"),
    OFF("off", "Off", "مغلق");

    companion object {
        fun fromKey(key: String?): WhisperPrivacy =
            entries.firstOrNull { it.key == key } ?: EVERYONE
    }
}

enum class AudioQualityPreset(val key: String, val labelEn: String, val labelAr: String) {
    STANDARD("standard", "Standard Voice", "صوت قياسي"),
    HD_STEREO("hd", "HD Studio Stereo", "استوديو HD");

    companion object {
        fun fromKey(key: String?): AudioQualityPreset =
            entries.firstOrNull { it.key == key } ?: HD_STEREO
    }
}

@Immutable
data class ParsedChatText(
    val text: String,
    val fontStyle: ChatFontStyle = ChatFontStyle.DEFAULT,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val textColor: ChatTextColor = ChatTextColor.AUTO
)

/**
 * Encodes/decodes optional classic Paltalk chat text formatting inside the existing
 * Firestore message text field without breaking strict schema rules or dashboard readability.
 * Plain default messages are stored completely untouched with zero prefix.
 */
object ChatTextFormatter {
    private val prefixRegex = Regex("""^\[f:([a-z0-9,]+)]\s*""")

    fun encode(
        rawText: String,
        fontStyle: ChatFontStyle,
        isBold: Boolean,
        isItalic: Boolean,
        textColor: ChatTextColor
    ): String {
        val clean = rawText.trim()
        if (clean.isEmpty()) return clean
        // Never wrap slash-whisper commands so /nick parsing still works cleanly
        if (clean.startsWith("/")) return clean
        val isDefault = fontStyle == ChatFontStyle.DEFAULT &&
            !isBold &&
            !isItalic &&
            textColor == ChatTextColor.AUTO
        if (isDefault) return clean

        val tokens = buildList {
            if (fontStyle != ChatFontStyle.DEFAULT) add(fontStyle.key)
            if (isBold) add("b")
            if (isItalic) add("i")
            if (textColor != ChatTextColor.AUTO) add(textColor.key)
        }
        val prefix = "[f:${tokens.joinToString(",")}] "
        val maxBody = (500 - prefix.length).coerceAtLeast(1)
        return prefix + clean.take(maxBody)
    }

    fun parse(rawText: String): ParsedChatText {
        val match = prefixRegex.find(rawText) ?: return ParsedChatText(text = rawText)
        val tokens = match.groupValues[1].split(",")
        var font = ChatFontStyle.DEFAULT
        var bold = false
        var italic = false
        var color = ChatTextColor.AUTO
        tokens.forEach { t ->
            when (t) {
                "b" -> bold = true
                "i" -> italic = true
                else -> {
                    ChatFontStyle.entries.firstOrNull { it.key == t }?.let { font = it }
                    ChatTextColor.entries.firstOrNull { it.key == t }?.let { color = it }
                }
            }
        }
        return ParsedChatText(
            text = rawText.removeRange(match.range),
            fontStyle = font,
            isBold = bold,
            isItalic = italic,
            textColor = color
        )
    }
}

@Immutable
data class AppSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val chatFontSize: ChatFontSize = ChatFontSize.MEDIUM,
    val chatFontStyle: ChatFontStyle = ChatFontStyle.DEFAULT,
    val chatTextBold: Boolean = false,
    val chatTextItalic: Boolean = false,
    val chatTextColor: ChatTextColor = ChatTextColor.AUTO,
    val autoExpandVideoStage: Boolean = false,
    val crownShimmerEnabled: Boolean = true,
    val showJoinLeaveMessages: Boolean = true,
    val micMode: MicMode = MicMode.HOLD_TO_TALK,
    val audioQuality: AudioQualityPreset = AudioQualityPreset.HD_STEREO,
    val noiseSuppressionEnabled: Boolean = true,
    val echoCancellationEnabled: Boolean = true,
    val whisperPrivacy: WhisperPrivacy = WhisperPrivacy.EVERYONE,
    val giftSplashEnabled: Boolean = true,
    val keepScreenOnInRooms: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val ownerAutoWelcomeEnabled: Boolean = true,
    val ownerWelcomeMessageEn: String = DEFAULT_OWNER_WELCOME_EN,
    val ownerUseRoomAlias: Boolean = false,
    val ownerRoomAliasNickname: String = "",
    val ownerHideOwnerBadgeInRooms: Boolean = false,
    val liveRoomMemberRepliesEnabled: Boolean = true
)

const val DEFAULT_OWNER_WELCOME_EN =
    "Welcome everyone! Great to see you all here — feel free to grab the mic and enjoy the chat!"

class AppSettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadFromPrefs())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadFromPrefs(): AppSettings = AppSettings(
        language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code)),
        chatFontSize = ChatFontSize.fromKey(prefs.getString(KEY_CHAT_FONT_SIZE, ChatFontSize.MEDIUM.key)),
        chatFontStyle = ChatFontStyle.fromKey(prefs.getString(KEY_CHAT_FONT_STYLE, ChatFontStyle.DEFAULT.key)),
        chatTextBold = prefs.getBoolean(KEY_CHAT_BOLD, false),
        chatTextItalic = prefs.getBoolean(KEY_CHAT_ITALIC, false),
        chatTextColor = ChatTextColor.fromKey(prefs.getString(KEY_CHAT_TEXT_COLOR, ChatTextColor.AUTO.key)),
        autoExpandVideoStage = prefs.getBoolean(KEY_AUTO_EXPAND_STAGE, false),
        crownShimmerEnabled = prefs.getBoolean(KEY_CROWN_SHIMMER, true),
        showJoinLeaveMessages = prefs.getBoolean(KEY_SHOW_JOIN_LEAVE, true),
        micMode = MicMode.fromKey(prefs.getString(KEY_MIC_MODE, MicMode.HOLD_TO_TALK.key)),
        audioQuality = AudioQualityPreset.fromKey(prefs.getString(KEY_AUDIO_QUALITY, AudioQualityPreset.HD_STEREO.key)),
        noiseSuppressionEnabled = prefs.getBoolean(KEY_NOISE_SUPPRESSION, true),
        echoCancellationEnabled = prefs.getBoolean(KEY_ECHO_CANCELLATION, true),
        whisperPrivacy = WhisperPrivacy.fromKey(prefs.getString(KEY_WHISPER_PRIVACY, WhisperPrivacy.EVERYONE.key)),
        giftSplashEnabled = prefs.getBoolean(KEY_GIFT_SPLASH, true),
        keepScreenOnInRooms = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true),
        soundEffectsEnabled = prefs.getBoolean(KEY_SOUND_EFFECTS, true),
        ownerAutoWelcomeEnabled = prefs.getBoolean(KEY_OWNER_AUTO_WELCOME, true),
        ownerWelcomeMessageEn = prefs.getString(KEY_OWNER_WELCOME_MSG_EN, DEFAULT_OWNER_WELCOME_EN)
            ?.ifBlank { DEFAULT_OWNER_WELCOME_EN } ?: DEFAULT_OWNER_WELCOME_EN,
        ownerUseRoomAlias = prefs.getBoolean(KEY_OWNER_USE_ALIAS, false),
        ownerRoomAliasNickname = prefs.getString(KEY_OWNER_ALIAS_NICK, "").orEmpty(),
        ownerHideOwnerBadgeInRooms = prefs.getBoolean(KEY_OWNER_HIDE_BADGE, false),
        liveRoomMemberRepliesEnabled = prefs.getBoolean(KEY_LIVE_MEMBER_REPLIES, true)
    )

    private fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_LANGUAGE, next.language.code)
            .putString(KEY_CHAT_FONT_SIZE, next.chatFontSize.key)
            .putString(KEY_CHAT_FONT_STYLE, next.chatFontStyle.key)
            .putBoolean(KEY_CHAT_BOLD, next.chatTextBold)
            .putBoolean(KEY_CHAT_ITALIC, next.chatTextItalic)
            .putString(KEY_CHAT_TEXT_COLOR, next.chatTextColor.key)
            .putBoolean(KEY_AUTO_EXPAND_STAGE, next.autoExpandVideoStage)
            .putBoolean(KEY_CROWN_SHIMMER, next.crownShimmerEnabled)
            .putBoolean(KEY_SHOW_JOIN_LEAVE, next.showJoinLeaveMessages)
            .putString(KEY_MIC_MODE, next.micMode.key)
            .putString(KEY_AUDIO_QUALITY, next.audioQuality.key)
            .putBoolean(KEY_NOISE_SUPPRESSION, next.noiseSuppressionEnabled)
            .putBoolean(KEY_ECHO_CANCELLATION, next.echoCancellationEnabled)
            .putString(KEY_WHISPER_PRIVACY, next.whisperPrivacy.key)
            .putBoolean(KEY_GIFT_SPLASH, next.giftSplashEnabled)
            .putBoolean(KEY_KEEP_SCREEN_ON, next.keepScreenOnInRooms)
            .putBoolean(KEY_SOUND_EFFECTS, next.soundEffectsEnabled)
            .putBoolean(KEY_OWNER_AUTO_WELCOME, next.ownerAutoWelcomeEnabled)
            .putString(KEY_OWNER_WELCOME_MSG_EN, next.ownerWelcomeMessageEn)
            .putBoolean(KEY_OWNER_USE_ALIAS, next.ownerUseRoomAlias)
            .putString(KEY_OWNER_ALIAS_NICK, next.ownerRoomAliasNickname)
            .putBoolean(KEY_OWNER_HIDE_BADGE, next.ownerHideOwnerBadgeInRooms)
            .putBoolean(KEY_LIVE_MEMBER_REPLIES, next.liveRoomMemberRepliesEnabled)
            .apply()
    }

    fun setLanguage(language: AppLanguage) = update { it.copy(language = language) }
    fun setChatFontSize(size: ChatFontSize) = update { it.copy(chatFontSize = size) }
    fun setChatFontStyle(style: ChatFontStyle) = update { it.copy(chatFontStyle = style) }
    fun setChatTextBold(bold: Boolean) = update { it.copy(chatTextBold = bold) }
    fun setChatTextItalic(italic: Boolean) = update { it.copy(chatTextItalic = italic) }
    fun setChatTextColor(color: ChatTextColor) = update { it.copy(chatTextColor = color) }
    fun setAutoExpandVideoStage(enabled: Boolean) = update { it.copy(autoExpandVideoStage = enabled) }
    fun setCrownShimmerEnabled(enabled: Boolean) = update { it.copy(crownShimmerEnabled = enabled) }
    fun setShowJoinLeaveMessages(enabled: Boolean) = update { it.copy(showJoinLeaveMessages = enabled) }
    fun setMicMode(mode: MicMode) = update { it.copy(micMode = mode) }
    fun setAudioQuality(preset: AudioQualityPreset) = update { it.copy(audioQuality = preset) }
    fun setNoiseSuppressionEnabled(enabled: Boolean) = update { it.copy(noiseSuppressionEnabled = enabled) }
    fun setEchoCancellationEnabled(enabled: Boolean) = update { it.copy(echoCancellationEnabled = enabled) }
    fun setWhisperPrivacy(privacy: WhisperPrivacy) = update { it.copy(whisperPrivacy = privacy) }
    fun setGiftSplashEnabled(enabled: Boolean) = update { it.copy(giftSplashEnabled = enabled) }
    fun setKeepScreenOnInRooms(enabled: Boolean) = update { it.copy(keepScreenOnInRooms = enabled) }
    fun setSoundEffectsEnabled(enabled: Boolean) = update { it.copy(soundEffectsEnabled = enabled) }
    fun setOwnerAutoWelcomeEnabled(enabled: Boolean) = update { it.copy(ownerAutoWelcomeEnabled = enabled) }
    fun setOwnerWelcomeMessageEn(message: String) = update {
        it.copy(ownerWelcomeMessageEn = message.trim().take(240).ifEmpty { DEFAULT_OWNER_WELCOME_EN })
    }
    fun setOwnerUseRoomAlias(enabled: Boolean) = update { it.copy(ownerUseRoomAlias = enabled) }
    fun setOwnerRoomAliasNickname(alias: String) = update {
        it.copy(ownerRoomAliasNickname = alias.trim().take(32))
    }
    fun setOwnerHideOwnerBadgeInRooms(hide: Boolean) = update { it.copy(ownerHideOwnerBadgeInRooms = hide) }
    fun setLiveRoomMemberRepliesEnabled(enabled: Boolean) = update { it.copy(liveRoomMemberRepliesEnabled = enabled) }
    fun resetDefaults() = update { AppSettings(language = it.language) }

    companion object {
        private const val PREFS_NAME = "talkstage_app_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_CHAT_FONT_SIZE = "chat_font_size"
        private const val KEY_CHAT_FONT_STYLE = "chat_font_style"
        private const val KEY_CHAT_BOLD = "chat_bold"
        private const val KEY_CHAT_ITALIC = "chat_italic"
        private const val KEY_CHAT_TEXT_COLOR = "chat_text_color"
        private const val KEY_AUTO_EXPAND_STAGE = "auto_expand_stage"
        private const val KEY_CROWN_SHIMMER = "crown_shimmer"
        private const val KEY_SHOW_JOIN_LEAVE = "show_join_leave"
        private const val KEY_MIC_MODE = "mic_mode"
        private const val KEY_AUDIO_QUALITY = "audio_quality"
        private const val KEY_NOISE_SUPPRESSION = "noise_suppression"
        private const val KEY_ECHO_CANCELLATION = "echo_cancellation"
        private const val KEY_WHISPER_PRIVACY = "whisper_privacy"
        private const val KEY_GIFT_SPLASH = "gift_splash"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_SOUND_EFFECTS = "sound_effects"
        private const val KEY_OWNER_AUTO_WELCOME = "owner_auto_welcome"
        private const val KEY_OWNER_WELCOME_MSG_EN = "owner_welcome_msg_en"
        private const val KEY_OWNER_USE_ALIAS = "owner_use_alias"
        private const val KEY_OWNER_ALIAS_NICK = "owner_alias_nick"
        private const val KEY_OWNER_HIDE_BADGE = "owner_hide_badge"
        private const val KEY_LIVE_MEMBER_REPLIES = "live_member_replies"
    }
}

@Immutable
data class AppStrings(
    val isArabic: Boolean,
    // Bottom Navigation
    val navRooms: String,
    val navPals: String,
    val navProfile: String,
    val navOwner: String,
    // Home / Messenger
    val statusOnline: String,
    val statusAway: String,
    val statusInvisible: String,
    val allContactsBar: String,
    val chatRoomsBar: String,
    val featuredRoomsTitle: String,
    val createRoom: String,
    val openAllPals: String,
    val searchRoomsHint: String,
    val settingsTitle: String,
    // Live Room
    val myCam: String,
    val camOn: String,
    val raiseHand: String,
    val lowerHand: String,
    val holdToTalk: String,
    val tapToTalk: String,
    val onAir: String,
    val giftLabel: String,
    val roomChatHint: String,
    val ownerPrefix: String,
    val membersLabel: String,
    val micQueueTitle: String,
    val roomBadgeWord: String,
    // Profile
    val studioProfile: String,
    val openSettingsLabel: String,
    val openSettingsSubtitle: String,
    val signOut: String,
    // Settings Screen
    val settingsSubtitle: String,
    val sectionLanguage: String,
    val sectionRoomChat: String,
    val sectionVisualsAudio: String,
    val chatFontSizeTitle: String,
    val chatFontSizeSubtitle: String,
    val fontSmall: String,
    val fontMedium: String,
    val fontLarge: String,
    val chatFontSample: String,
    val micModeTitle: String,
    val micModeSubtitle: String,
    val micHoldOption: String,
    val micTapOption: String,
    val joinLeaveTitle: String,
    val joinLeaveSubtitle: String,
    val keepScreenOnTitle: String,
    val keepScreenOnSubtitle: String,
    val crownShimmerTitle: String,
    val crownShimmerSubtitle: String,
    val crownGalleryCaption: String,
    val giftSplashTitle: String,
    val giftSplashSubtitle: String,
    val soundEffectsTitle: String,
    val soundEffectsSubtitle: String,
    val resetDefaults: String,
    val resetDoneToast: String
)

val EnglishAppStrings = AppStrings(
    isArabic = false,
    navRooms = "Rooms",
    navPals = "Pals",
    navProfile = "Profile",
    navOwner = "Owner",
    statusOnline = "Online",
    statusAway = "Away",
    statusInvisible = "Invisible",
    allContactsBar = "All Contacts · Friends",
    chatRoomsBar = "Chat Rooms · Countries",
    featuredRoomsTitle = "Featured Rooms",
    createRoom = "Create Room",
    openAllPals = "All Pals",
    searchRoomsHint = "Search rooms, countries, or topics…",
    settingsTitle = "Account Settings",
    myCam = "My Cam",
    camOn = "Cam On",
    raiseHand = "Raise Hand",
    lowerHand = "Lower Hand",
    holdToTalk = "Hold to Talk",
    tapToTalk = "Tap to Talk",
    onAir = "ON AIR",
    giftLabel = "Gift",
    roomChatHint = "Message, @all, or /nick whisper…",
    ownerPrefix = "Owner",
    membersLabel = "Members",
    micQueueTitle = "Mic Queue",
    roomBadgeWord = "ROOM",
    studioProfile = "Studio Profile",
    openSettingsLabel = "Account & App Settings",
    openSettingsSubtitle = "Profile, privacy, fonts, audio studio, language & cloud sync",
    signOut = "Sign Out",
    settingsSubtitle = "Identity, privacy, fonts, studio audio & dashboard sync",
    sectionLanguage = "Language · اللغة",
    sectionRoomChat = "Writing, Fonts & Chatroom",
    sectionVisualsAudio = "Crowns, Visuals & Sound",
    chatFontSizeTitle = "Chat Text Size",
    chatFontSizeSubtitle = "Adjust message readability inside live chatrooms",
    fontSmall = "Small",
    fontMedium = "Medium",
    fontLarge = "Large",
    chatFontSample = "Welcome to the voice room — mic is open!",
    micModeTitle = "Microphone Activation",
    micModeSubtitle = "Choose classic Push-to-Talk hold or tap-to-toggle mic",
    micHoldOption = "Hold to Talk",
    micTapOption = "Tap to Toggle",
    joinLeaveTitle = "Join & Leave Notices",
    joinLeaveSubtitle = "Show *** user has joined / left the room *** in chat",
    keepScreenOnTitle = "Keep Screen On in Rooms",
    keepScreenOnSubtitle = "Prevent screen sleep while listening or broadcasting",
    crownShimmerTitle = "24k Gold Crown Shimmer",
    crownShimmerSubtitle = "Animated golden glint & inner diamond sparkle on crowns",
    crownGalleryCaption = "Live preview — 5 distinct gold crown levels (left of names)",
    giftSplashTitle = "Full-Screen Gift Splashes",
    giftSplashSubtitle = "Show luxury room-wide banners for high-value virtual gifts",
    soundEffectsTitle = "Classic Room Alert Chimes",
    soundEffectsSubtitle = "Play subtle notification tones for gifts and whispers",
    resetDefaults = "Reset Preferences to Default",
    resetDoneToast = "Settings restored to default"
)

val ArabicAppStrings = AppStrings(
    isArabic = true,
    navRooms = "الغرف",
    navPals = "الأصدقاء",
    navProfile = "حسابي",
    navOwner = "الأونر",
    statusOnline = "متصل",
    statusAway = "بالخارج",
    statusInvisible = "مخفي",
    allContactsBar = "قائمة الأصدقاء · المتصلين",
    chatRoomsBar = "الغرف الصوتية والدول",
    featuredRoomsTitle = "الغرف المميزة الآن",
    createRoom = "إنشاء غرفة",
    openAllPals = "كل الأصدقاء",
    searchRoomsHint = "ابحث عن غرفة أو دولة أو موضوع...",
    settingsTitle = "إعدادات الحساب",
    myCam = "كاميرتي",
    camOn = "الكام شغالة",
    raiseHand = "رفع اليد",
    lowerHand = "إنزال اليد",
    holdToTalk = "اضغط للتحدث",
    tapToTalk = "اضغط للمايك",
    onAir = "على الهواء",
    giftLabel = "هدية",
    roomChatHint = "اكتب رسالة، @all أو /الاسم همس...",
    ownerPrefix = "المالك",
    membersLabel = "الأعضاء",
    micQueueTitle = "قائمة الانتظار",
    roomBadgeWord = "غرفة",
    studioProfile = "ملفي الشخصي",
    openSettingsLabel = "إعدادات الحساب والتطبيق",
    openSettingsSubtitle = "الهوية، الخصوصية، الخطوط، استوديو الصوت، اللغة ومزامنة الموقع",
    signOut = "تسجيل الخروج",
    settingsSubtitle = "إدارة الحساب، الخصوصية، الخطوط، الصوت ومزامنة لوحة التحكم",
    sectionLanguage = "اللغة · Language",
    sectionRoomChat = "الكتابة والخطوط وإعدادات الغرفة",
    sectionVisualsAudio = "التيجان الذهبية والمؤثرات",
    chatFontSizeTitle = "حجم خط الكتابة",
    chatFontSizeSubtitle = "تحكم بحجم الرسائل داخل غرف الدردشة",
    fontSmall = "صغير",
    fontMedium = "متوسط",
    fontLarge = "كبير",
    chatFontSample = "أهلاً بكم في الغرفة الصوتية — المايك مفتوح!",
    micModeTitle = "طريقة تشغيل المايك",
    micModeSubtitle = "اختر الضغط المطوّل للتحدث أو ضغطة واحدة لفتح المايك",
    micHoldOption = "اضغط باستمرار",
    micTapOption = "ضغطة واحدة",
    joinLeaveTitle = "إشعارات الدخول والخروج",
    joinLeaveSubtitle = "إظهار رسائل انضمام ومغادرة الأعضاء في الشات",
    keepScreenOnTitle = "إبقاء الشاشة مضاءة",
    keepScreenOnSubtitle = "منع انطفاء الشاشة أثناء الاستماع داخل الغرفة",
    crownShimmerTitle = "لمعان التيجان الذهبية 24k",
    crownShimmerSubtitle = "تأثير بريق الذهب والألماس المتحرك على التيجان",
    crownGalleryCaption = "معاينة حية للتيجان الذهبية الخمسة المميزة (يسار الأسماء)",
    giftSplashTitle = "بانرات الهدايا الفاخرة",
    giftSplashSubtitle = "إظهار شاشة الاحتفال عند إرسال هدية كبيرة في الغرفة",
    soundEffectsTitle = "نغمات التنبيه الكلاسيكية",
    soundEffectsSubtitle = "تشغيل نغمة خفيفة عند استلام الهدايا والرسائل الخاصة",
    resetDefaults = "استعادة الإعدادات الافتراضية",
    resetDoneToast = "تمت استعادة الإعدادات الافتراضية"
)

fun appStringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.ARABIC) ArabicAppStrings else EnglishAppStrings

fun stringsForLanguage(language: AppLanguage): AppStrings = appStringsFor(language)

val LocalAppSettings = staticCompositionLocalOf { AppSettings() }
val LocalAppStrings = staticCompositionLocalOf { EnglishAppStrings }
