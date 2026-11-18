package com.example

import com.example.data.model.AchievementsResponse
import com.example.data.model.ApiResult
import com.example.data.model.AuthResponse
import com.example.data.model.EldoraxConstants
import com.example.data.model.GameRoundsResponse
import com.example.data.model.LeaderboardResponse
import com.example.data.model.MeResponse
import com.example.data.model.ScenariosResponse
import com.example.data.model.SessionSummaryResponse
import com.example.data.model.TextToSignResponse
import com.example.data.remote.ApiClientFactory
import com.example.data.remote.ApiErrorParser
import com.example.data.remote.safeApiCall
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class EldoraxApiAndLogicTest {

    private val moshi = ApiClientFactory.createMoshi()

    @Test
    fun `persona normalization maps default to amara and back`() {
        assertEquals("amara", EldoraxConstants.normalizePersonaToUi("default"))
        assertEquals("amara", EldoraxConstants.normalizePersonaToUi(null))
        assertEquals("marcus", EldoraxConstants.normalizePersonaToUi("marcus"))
        assertEquals("elena", EldoraxConstants.normalizePersonaToUi("elena"))

        assertEquals("default", EldoraxConstants.personaUiToApi("amara"))
        assertEquals("marcus", EldoraxConstants.personaUiToApi("marcus"))
        assertEquals("elena", EldoraxConstants.personaUiToApi("elena"))
    }

    @Test
    fun `error parser extracts 422 field and path issues`() {
        val payload = """
            {
              "error": "Validation failed",
              "issues": [
                { "path": ["body", "email"], "message": "Invalid email address" },
                { "field": "password", "message": "Password too short" }
              ]
            }
        """.trimIndent()

        val details = ApiErrorParser.parse(422, payload)
        assertEquals(422, details.statusCode)
        assertEquals("Validation failed", details.message)
        assertEquals("Invalid email address", details.fieldErrors["email"])
        assertEquals("Password too short", details.fieldErrors["password"])
    }

    @Test
    fun `moshi parses nested game round image and options`() {
        val json = """
            {
              "rounds": [
                {
                  "answer": "CARD",
                  "image": {
                    "token": "CARD",
                    "kind": "sign",
                    "hint": "Flat hand taps chest",
                    "image": "https://cdn.example.com/signed-url.png"
                  },
                  "options": ["TODAY", "CARD", "HELLO", "DOCTOR"]
                }
              ]
            }
        """.trimIndent()

        val parsed = moshi.adapter(GameRoundsResponse::class.java).fromJson(json)!!
        assertEquals(1, parsed.rounds.size)
        val round = parsed.rounds.first()
        assertEquals("CARD", round.answer)
        assertEquals("https://cdn.example.com/signed-url.png", round.image?.image)
        assertEquals("Flat hand taps chest", round.image?.hint)
        assertEquals(listOf("TODAY", "CARD", "HELLO", "DOCTOR"), round.options)
    }

    @Test
    fun `moshi parses text to sign gloss and null signup session`() {
        val ttsJson = """
            {
              "gloss": [{ "token": "HELLO", "kind": "sign", "hint": "Wave near temple" }],
              "simplified": "HELLO"
            }
        """.trimIndent()
        val glossRes = moshi.adapter(TextToSignResponse::class.java).fromJson(ttsJson)!!
        assertEquals("HELLO", glossRes.gloss.first().token)
        assertEquals("sign", glossRes.gloss.first().kind)
        assertEquals("Wave near temple", glossRes.gloss.first().hint)

        val signupJson = """
            {
              "user": { "id": "u1", "email": "user@eldorax.test" },
              "session": null
            }
        """.trimIndent()
        val authRes = moshi.adapter(AuthResponse::class.java).fromJson(signupJson)!!
        assertEquals("user@eldorax.test", authRes.user?.email)
        assertNull(authRes.session)
    }

    @Test
    fun `moshi parses extended scenarios achievements leaderboard and session summary`() {
        val scenariosJson = """
            {
              "scenarios": [
                {
                  "id": "hospital",
                  "name": "Hospital",
                  "description": "Medical triage",
                  "phrases": [{ "text": "Where does it hurt?", "category": "Triage", "urgent": true }]
                }
              ]
            }
        """.trimIndent()
        val scenarios = moshi.adapter(ScenariosResponse::class.java).fromJson(scenariosJson)!!
        assertEquals("hospital", scenarios.scenarios.first().id)
        assertTrue(scenarios.scenarios.first().phrases.first().urgent)

        val achievementsJson = """
            {
              "streakDays": 4,
              "dailyGoalTarget": 5,
              "dailyCompleted": 3,
              "xp": 320,
              "level": 2,
              "badges": [{ "id": "b1", "title": "First Bridge", "description": "Done", "unlocked": true, "progress": 1, "target": 1 }]
            }
        """.trimIndent()
        val achievements = moshi.adapter(AchievementsResponse::class.java).fromJson(achievementsJson)!!
        assertEquals(4, achievements.streakDays)
        assertEquals(320, achievements.xp)
        assertTrue(achievements.badges.first().unlocked)

        val leaderboardJson = """
            {
              "entries": [{ "rank": 1, "displayName": "Amara", "xp": 1420, "streak": 12, "isCurrentUser": false }]
            }
        """.trimIndent()
        val leaderboard = moshi.adapter(LeaderboardResponse::class.java).fromJson(leaderboardJson)!!
        assertEquals(1, leaderboard.entries.first().rank)
        assertEquals(1420, leaderboard.entries.first().xp)

        val summaryJson = """
            {
              "summary": "Patient intake completed smoothly.",
              "keyPhrases": ["Room 3", "Allergies"],
              "actionItems": ["Follow up in 2 days"]
            }
        """.trimIndent()
        val summary = moshi.adapter(SessionSummaryResponse::class.java).fromJson(summaryJson)!!
        assertEquals("Patient intake completed smoothly.", summary.summary)
        assertEquals(listOf("Room 3", "Allergies"), summary.keyPhrases)
        assertEquals(listOf("Follow up in 2 days"), summary.actionItems)
    }

    @Test
    fun `safeApiCall handles null response body safely without Unit ClassCastException`() = runBlocking {
        // 204/null body for Unit returns Success(Unit)
        val unitResult = safeApiCall<Unit> { Response.success(204, null as Unit?) }
        assertTrue(unitResult is ApiResult.Success)
        assertEquals(Unit, (unitResult as ApiResult.Success).data)

        // 204/null body for non-Unit model returns Error instead of casting Unit to MeResponse
        val meNullResult = safeApiCall<MeResponse> { Response.success(204, null as MeResponse?) }
        assertTrue(meNullResult is ApiResult.Error)
        assertEquals(204, (meNullResult as ApiResult.Error).details.statusCode)

        // Non-null MeResponse succeeds cleanly
        val validMe = safeApiCall { Response.success(MeResponse(id = "u1", email = "user@eldorax.test")) }
        assertTrue(validMe is ApiResult.Success)
        assertEquals("u1", (validMe as ApiResult.Success).data.id)
    }
}
