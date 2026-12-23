package com.marta.habittracker.presentation.screens.recommendations

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.speech.RecognizerIntent
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26], application = Application::class)
class SpeechInputTest {

    private val contract = SpeechInputContract()

    // CA-02, CA-05
    @Test
    fun `intent asks the system panel for free form speech in the given language`() {
        val intent = contract.createIntent(
            RuntimeEnvironment.getApplication(),
            SpeechInputRequest(languageTag = "es-ES", prompt = "Di tu mensaje"),
        )

        assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, intent.action)
        assertEquals(
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL),
        )
        assertEquals("es-ES", intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
        assertEquals("Di tu mensaje", intent.getStringExtra(RecognizerIntent.EXTRA_PROMPT))
    }

    // CA-03
    @Test
    fun `result is the first option with text, trimmed`() {
        assertEquals(
            SpeechInputResult.Text("cómo voy"),
            contract.parseResult(Activity.RESULT_OK, results("  ", " cómo voy ", "como boy")),
        )
    }

    // CA-08
    @Test
    fun `ok without text is no match`() {
        assertEquals(SpeechInputResult.NoMatch, contract.parseResult(Activity.RESULT_OK, null))
        assertEquals(SpeechInputResult.NoMatch, contract.parseResult(Activity.RESULT_OK, Intent()))
        assertEquals(SpeechInputResult.NoMatch, contract.parseResult(Activity.RESULT_OK, results()))
        assertEquals(SpeechInputResult.NoMatch, contract.parseResult(Activity.RESULT_OK, results("", "  ")))
    }

    // CA-06
    @Test
    fun `cancelled panel is not an error`() {
        assertEquals(SpeechInputResult.Cancelled, contract.parseResult(Activity.RESULT_CANCELED, null))
    }

    // CA-08
    @Test
    fun `error codes are no match or failed, even if they carry text`() {
        assertEquals(
            SpeechInputResult.NoMatch,
            contract.parseResult(RecognizerIntent.RESULT_NO_MATCH, results("ignored")),
        )
        listOf(
            RecognizerIntent.RESULT_CLIENT_ERROR,
            RecognizerIntent.RESULT_SERVER_ERROR,
            RecognizerIntent.RESULT_NETWORK_ERROR,
            RecognizerIntent.RESULT_AUDIO_ERROR,
            99,
        ).forEach { code ->
            assertEquals(SpeechInputResult.Failed(code), contract.parseResult(code, results("ignored")))
        }
    }

    // CA-05
    @Test
    fun `language tag keeps the region only for the chat languages`() {
        val expected = mapOf(
            "es-ES" to "es-ES",
            "es-MX" to "es-MX",
            "es-419" to "es-419",
            "es" to "es-ES",
            "en-GB" to "en-GB",
            "en" to "en-US",
            "fr-FR" to "en-US",
            "es-ES-u-mu-celsius" to "es-ES",
        )

        assertEquals(expected, expected.mapValues { (tag, _) -> speechLanguageTag(Locale.forLanguageTag(tag)) })
    }

    // CA-04
    @Test
    fun `dictation is appended with a single separator`() {
        assertEquals("cómo voy", appendDictation("", "cómo voy"))
        assertEquals("Hola Bloom, cómo voy", appendDictation("Hola Bloom,", "cómo voy"))
        assertEquals("Hola Bloom, cómo voy", appendDictation("Hola Bloom, ", "cómo voy"))
        assertEquals("Hola Bloom,\ncómo voy", appendDictation("Hola Bloom,\n", "cómo voy"))
    }

    private fun results(vararg texts: String): Intent =
        Intent().putStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS, arrayListOf(*texts))
}
