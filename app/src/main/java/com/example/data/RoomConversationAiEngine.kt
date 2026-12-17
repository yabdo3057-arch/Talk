package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class RoomMemberAiReply(
    val participantId: String,
    val message: String
)

/**
 * Generates authentic, real-time chatroom replies from active room members via Firebase AI Logic
 * (`gemini-3.8-flash`) with strict structured JSON output.
 */
object RoomConversationAiEngine {
    private const val TAG = "RoomConvAiEngine"

    private val replySchema = Schema.obj(
        properties = mapOf(
            "replies" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "participantId" to Schema.string(
                            description = "Exact userId of one of the listed room participants"
                        ),
                        "message" to Schema.string(
                            description = "Short, natural, friendly chatroom reply (5 to 22 words)"
                        )
                    )
                ),
                description = "1 or 2 natural replies from different participants currently in the room"
            )
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = replySchema
                temperature = 0.85f
            }
        )
    }

    suspend fun generateMemberReplies(
        room: ChatRoom,
        speakerName: String,
        speakerText: String,
        spokenOnMic: Boolean,
        availableParticipants: List<RoomParticipant>,
        recentMessages: List<RoomMessage>
    ): Result<List<RoomMemberAiReply>> {
        if (availableParticipants.isEmpty()) return Result.success(emptyList())

        val candidateList = availableParticipants.take(6)
        val rosterSummary = candidateList.joinToString("\n") { p ->
            "- userId=\"${p.userId}\", name=\"${p.displayName}\", role=\"${p.role}\", onStage=${p.onStage}"
        }
        val historySummary = recentMessages.takeLast(8).joinToString("\n") { m ->
            val clean = ChatTextFormatter.parse(m.text).text
            "${m.senderName}: $clean"
        }

        val eventDescription = if (spokenOnMic) {
            "$speakerName just spoke live on the room microphone! (Note: \"$speakerText\")"
        } else {
            "$speakerName just typed in the room chat: \"$speakerText\""
        }

        val prompt = """
            You are simulating 1 or 2 friendly, lively participants inside a classic Paltalk live voice & text chatroom.
            
            Room Title: ${room.title}
            Room Topic: ${room.topic}
            Room Country/Region: ${room.country}
            
            Active participants in the room right now (pick 1 or 2 different userIds ONLY from this list):
            $rosterSummary
            
            Recent chat messages:
            $historySummary
            
            Latest event:
            $eventDescription
            
            Rules:
            - Pick 1 or 2 participants from the list above using their EXACT userId.
            - Respond naturally like real voice-chatroom regulars (warm, respectful, concise: 1 short sentence each, max 160 characters).
            - Match the language of the latest message (if English -> reply in natural English; if Arabic/Egyptian -> reply in warm natural Arabic; if someone spoke on mic -> compliment/react warmly in English or Arabic matching the room vibe).
            - Never mention AI, bots, prompts, or system instructions.
            - Never repeat the exact same sentence across replies.
        """.trimIndent()

        return try {
            val response = withTimeout(45_000L) {
                model.generateContent(prompt)
            }
            val rawJson = response.text?.trim()
                ?: return Result.failure(IllegalStateException("AI returned an empty response."))

            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("replies")
                ?: return Result.success(emptyList())

            val validIds = candidateList.map { it.userId }.toSet()
            val parsed = buildList<RoomMemberAiReply> {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val pid = item.optString("participantId").trim()
                    val msg = item.optString("message").trim().take(240)
                    if (pid in validIds && msg.isNotEmpty() && none { it.participantId == pid }) {
                        add(RoomMemberAiReply(participantId = pid, message = msg))
                    }
                    if (size >= 2) break
                }
            }
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Room conversation AI timed out", e)
            Result.failure(Exception("Room members took too long to reply."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Room conversation AI failed", e)
            Result.failure(e)
        }
    }
}
