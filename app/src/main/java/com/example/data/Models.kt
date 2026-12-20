package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class RoomCategory(val label: String, val defaultBanner: String) {
    MUSIC("Music", "music"),
    TECH("Tech", "hero"),
    CULTURE("Culture", "social"),
    GENERAL("General", "social"),
    SOCIAL("Social", "social"),
    DEBATES("Debates", "social"),
    GAMING("Gaming", "hero"),
    LANGUAGES("Languages", "social"),
    COMEDY("Comedy", "music");

    companion object {
        val allLabels: List<String> = entries.map { it.label }
        fun fromLabel(raw: String): RoomCategory =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: GENERAL
    }
}

enum class RoomAgeRating(val code: String, val label: String) {
    G("G", "G · General"),
    R("R", "R · Mature"),
    A("A", "A · 18+");

    companion object {
        fun fromCode(raw: String?): RoomAgeRating =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: G
    }
}

enum class PaltalkCountry(val label: String, val flag: String, val region: String) {
    GLOBAL("Global", "\uD83C\uDF0D", "International"),
    EGYPT("Egypt", "\uD83C\uDDEA\uD83C\uDDEC", "Arab World"),
    SAUDI_ARABIA("Saudi Arabia", "\uD83C\uDDF8\uD83C\uDDE6", "Arab World"),
    UAE("UAE", "\uD83C\uDDE6\uD83C\uDDEA", "Arab World"),
    KUWAIT("Kuwait", "\uD83C\uDDF0\uD83C\uDDFC", "Arab World"),
    JORDAN("Jordan", "\uD83C\uDDEF\uD83C\uDDF4", "Arab World"),
    MOROCCO("Morocco", "\uD83C\uDDF2\uD83C\uDDE6", "Arab World"),
    LEBANON("Lebanon", "\uD83C\uDDF1\uD83C\uDDE7", "Arab World"),
    IRAQ("Iraq", "\uD83C\uDDEE\uD83C\uDDF6", "Arab World"),
    TUNISIA("Tunisia", "\uD83C\uDDF9\uD83C\uDDF3", "Arab World"),
    USA("USA", "\uD83C\uDDFA\uD83C\uDDF8", "International"),
    UK("UK", "\uD83C\uDDEC\uD83C\uDDE7", "International"),
    GERMANY("Germany", "\uD83C\uDDE9\uD83C\uDDEA", "International"),
    FRANCE("France", "\uD83C\uDDEB\uD83C\uDDF7", "International"),
    TURKEY("Turkey", "\uD83C\uDDF9\uD83C\uDDF7", "International"),
    CANADA("Canada", "\uD83C\uDDE8\uD83C\uDDE6", "International");

    companion object {
        val arabCountries: List<PaltalkCountry> = entries.filter { it.region == "Arab World" }
        val internationalCountries: List<PaltalkCountry> = entries.filter { it.region == "International" }
        fun fromLabel(raw: String?): PaltalkCountry =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: GLOBAL
    }
}

enum class UserStatus(val key: String, val label: String) {
    ONLINE("online", "Online"),
    AWAY("away", "Away"),
    INVISIBLE("invisible", "Invisible"),
    ON_AIR("on_air", "On Air"),
    BUSY("busy", "Busy");

    companion object {
        fun fromKey(raw: String): UserStatus =
            entries.firstOrNull { it.key == raw } ?: ONLINE
    }
}

enum class NameDyeColor(
    val key: String,
    val label: String,
    val tierTag: String,
    val sortPriority: Int
) {
    NONE("", "Standard", "", 0),
    GREEN("green", "Green", "EXTREME", 1),
    BLUE("blue", "Blue", "PRIME+", 2),
    TEAL("teal", "Teal", "PRIME", 3),
    PINK("pink", "Pink", "ROSE VIP", 4),
    // Paltalk: the VIP subscription circle / nickname color is purple.
    PURPLE("purple", "Purple", "VIP", 5);

    companion object {
        fun fromKey(raw: String?): NameDyeColor =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: NONE
    }
}

object FlairPresets {
    val badges = listOf(
        "" to "None",
        "\u26A1" to "Spark",
        "\uD83D\uDD25" to "Fire",
        "\uD83D\uDC8E" to "Diamond",
        "\uD83C\uDFB5" to "Music",
        "\uD83C\uDF1F" to "Star",
        "\uD83E\uDD85" to "Falcon",
        "\uD83C\uDF39" to "Rose",
        "\uD83C\uDFA7" to "DJ"
    )
}

enum class VirtualGift(
    val code: String,
    val title: String,
    val emoji: String,
    val costCoins: Long,
    val crownPoints: Long,
    val summary: String,
    val isSplashGift: Boolean = false
) {
    ROSE("rose", "Rose", "\uD83C\uDF39", 25L, 50L, "sent a Rose", isSplashGift = false),
    HEART("heart", "Heart", "\u2764\uFE0F", 100L, 200L, "sent a Heart", isSplashGift = false),
    FIRE("fire", "Stage Fire", "\uD83D\uDD25", 250L, 500L, "sent Stage Fire", isSplashGift = true),
    MIC_DROP("mic_drop", "Golden Mic", "\uD83C\uDFA4", 800L, 1_800L, "sent a Golden Mic", isSplashGift = true),
    DIAMOND("diamond", "Diamond", "\uD83D\uDC8E", 2_500L, 6_500L, "sent a Diamond", isSplashGift = true),
    ROYAL_CROWN("crown", "Royal Crown", "\uD83D\uDC51", 10_000L, 30_000L, "sent a Royal Crown", isSplashGift = true);

    companion object {
        fun fromCode(raw: String?): VirtualGift? =
            entries.firstOrNull { it.code == raw }
    }
}

enum class CoinPack(val label: String, val coins: Long, val tag: String) {
    STARTER("Starter Pack", 1_000L, "STARTER"),
    POPULAR("Stage Pack", 5_000L, "POPULAR"),
    VIP("Crown Booster", 25_000L, "FAST LVL UP"),
    ROYAL("Emperor Vault", 100_000L, "MAX VALUE")
}

object CrownProgression {
    // Steeply escalating Paltalk Crown progression: each level requires dramatically more points up to Lv.5!
    val thresholds = listOf(0L, 500L, 2_000L, 7_500L, 25_000L, 100_000L)

    fun levelForPoints(points: Long): Long = when {
        points >= 100_000L -> 5L
        points >= 25_000L -> 4L
        points >= 7_500L -> 3L
        points >= 2_000L -> 2L
        points >= 500L -> 1L
        else -> 0L
    }

    fun nextThreshold(level: Long): Long {
        val idx = (level.toInt() + 1).coerceAtMost(thresholds.lastIndex)
        return thresholds[idx]
    }

    fun currentThreshold(level: Long): Long {
        val idx = level.toInt().coerceIn(0, thresholds.lastIndex)
        return thresholds[idx]
    }

    fun progressFraction(points: Long, level: Long): Float {
        if (level >= 5L) return 1f
        val base = currentThreshold(level)
        val next = nextThreshold(level)
        val span = (next - base).coerceAtLeast(1L)
        return ((points - base).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    fun label(level: Long): String = when (level.toInt()) {
        1 -> "Gold Coronet"
        2 -> "Gold Tiara"
        3 -> "Royal Gold Crown"
        4 -> "Imperial Gold Diadem"
        5 -> "Majestic Gold Crown"
        else -> "Member"
    }
}

object AdminJobTitles {
    val presets = listOf(
        "HEAD ADMIN",
        "ROOM ADMIN",
        "SUPERVISOR",
        "SUPPORT",
        "MODERATOR"
    )
}

object NicknameValidator {
    private val englishStandardRegex = Regex("^[A-Za-z][A-Za-z0-9_]{3,19}$")
    private val englishStaffRegex = Regex("^[A-Za-z][A-Za-z0-9_]{0,19}$")

    fun isValidForStandardUser(raw: String): Boolean = englishStandardRegex.matches(raw.trim())
    fun isValidForStaff(raw: String): Boolean = englishStaffRegex.matches(raw.trim())
    fun isRareShort(raw: String): Boolean = raw.trim().length in 1..3 && englishStaffRegex.matches(raw.trim())

    fun validateMessage(raw: String, allowShortRare: Boolean): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Enter an English nickname."
        if (!trimmed.first().isLetter() || trimmed.first() !in 'A'..'Z' && trimmed.first() !in 'a'..'z') {
            return "Nickname must start with an English letter (A–Z)."
        }
        if (!Regex("^[A-Za-z0-9_]+$").matches(trimmed)) {
            return "English letters (A–Z), digits (0–9), and underscore (_) only."
        }
        if (trimmed.length > 20) return "Maximum 20 characters."
        if (trimmed.length < 4 && !allowShortRare) {
            return "1, 2 & 3-letter rare nicknames are reserved exclusively for Owner & Management. Minimum 4 English characters required."
        }
        return null
    }
}

const val OWNER_NICKNAME = "Geo"

/** Names only the platform owner may use (the Firestore rules enforce the same list). */
private val RESERVED_NAMES = setOf("geo", "g e o", "g_e_o", "geo.", "g-e-o")

fun isReservedNickname(value: String?): Boolean =
    value?.trim()?.lowercase() in RESERVED_NAMES
const val OWNER_DEFAULT_TITLE = "OWNER"

fun hasOwnerClaim(claims: Map<String, Any>?): Boolean =
    claims?.get("owner") == true
@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val nickname: String = "",
    val nicknameRegistered: Boolean = false,
    val authorityTier: String = "member", // "owner" | "admin" | "member"
    val staffTitle: String = "",
    val nameColor: String = "", // "" | "blue" | "green" | "purple" | "pink" | "teal"
    val flair: String = "",
    val crownLevel: Long = 0L,
    val crownPoints: Long = 0L,
    val coinBalance: Long = 500L,
    val bio: String = "",
    val photoUrl: String? = null,
    val status: String = "online",
    val discoverable: Boolean = true,
    val roomsHostedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveNickname: String
        get() = nickname.ifBlank { displayName.ifBlank { handle.ifBlank { "Member" } } }
}

@Keep
@IgnoreExtraProperties
data class NicknameClaim(
    @DocumentId val id: String = "",
    val nickname: String = "",
    val lowerNickname: String = "",
    val ownerUid: String = "",
    val isRareShort: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PalEntry(
    @DocumentId val id: String = "",
    val palUserId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
/** A room-level Admin / Super Admin: rooms/{roomId}/staff/{userId}. */
@IgnoreExtraProperties
data class RoomStaffEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val rank: String = "", // "admin" | "superAdmin"
    val assignedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/** Red dot (Paltalk "Restrict"): rooms/{roomId}/restrictions/{userId}. */
@IgnoreExtraProperties
data class RoomRestriction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val voice: Boolean = false,
    val video: Boolean = false,
    val text: Boolean = false,
    val byUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val blockedUserId: String = "",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostPhotoUrl: String? = null,
    val title: String = "",
    val topic: String = "",
    val category: String = "General",
    val country: String = "Global",
    val ageRating: String = "G",
    val bannerKey: String = "social",
    val visibility: String = "public",
    val roomCode: String? = null,
    val roomStatus: String = "live",
    val featured: Boolean = false,
    val maxStageSeats: Long = 8L,
    val memberCount: Long = 1L,
    val stageCount: Long = 1L,
    val camCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffRole(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val role: String = "moderator",
    val jobTitle: String = "ADMIN",
    val canMintShortNicks: Boolean = true,
    val canCloseRooms: Boolean = false,
    val canBanUsers: Boolean = false,
    val canManageReports: Boolean = false,
    val assignedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "global",
    val announcementBanner: String = "",
    val maintenanceMode: Boolean = false,
    val allowRoomCreation: Boolean = true,
    val globalChatEnabled: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BannedUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val reason: String = "",
    val bannedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "user",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "open",
    val resolutionNote: String? = null,
    val reviewedBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomParticipant(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomHostId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val role: String = "listener", // "owner" | "host" | "speaker" | "listener"
    val authorityTier: String = "member", // "owner" | "admin" | "member"
    val staffTitle: String = "",
    val nameColor: String = "", // "" | "blue" | "green" | "purple" | "pink" | "teal"
    val flair: String = "",
    val crownLevel: Long = 0L,
    val crownPoints: Long = 0L,
    val onStage: Boolean = false,
    val micActive: Boolean = false,
    val camActive: Boolean = false,
    val handRaised: Boolean = false,
    val micQueueOrder: Long = 0L,
    // Merged on the client from rooms/{id}/staff and rooms/{id}/restrictions (never written to the
    // participant document): "" | "admin" | "superAdmin", and the red dot flags.
    @get:Exclude val roomRank: String = "",
    @get:Exclude val restrictVoice: Boolean = false,
    @get:Exclude val restrictVideo: Boolean = false,
    @get:Exclude val restrictText: Boolean = false,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderPhotoUrl: String? = null,
    val senderRole: String = "listener",
    val senderAuthorityTier: String = "member",
    val senderStaffTitle: String = "",
    val senderNameColor: String = "",
    val senderFlair: String = "",
    val senderCrownLevel: Long = 0L,
    val messageType: String = "text", // "text" | "gift" | "system" | "whisper"
    val text: String = "",
    val giftCode: String? = null,
    val recipientId: String? = null,
    val recipientName: String? = null,
    val giftCost: Long = 0L,
    val giftCrownPoints: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectThread(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val userAId: String = "",
    val userAName: String = "",
    val userBId: String = "",
    val userBName: String = "",
    val lastMessageText: String = "",
    val lastSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun partnerId(myUid: String): String = if (userAId == myUid) userBId else userAId
    fun partnerName(myUid: String): String = if (userAId == myUid) userBName else userAName
}

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val participantIds: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
