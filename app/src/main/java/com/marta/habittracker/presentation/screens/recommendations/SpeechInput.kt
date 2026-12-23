package com.marta.habittracker.presentation.screens.recommendations

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.result.contract.ActivityResultContract
import java.util.Locale

/** [languageTag] is a BCP 47 tag. [prompt] is shown by the system panel. */
internal data class SpeechInputRequest(val languageTag: String, val prompt: String)

/** What came back from the voice panel. Never log [Text]: it is what the person said. */
sealed interface SpeechInputResult {
    data class Text(val value: String) : SpeechInputResult
    data object NoMatch : SpeechInputResult
    data object Cancelled : SpeechInputResult
    data class Failed(val resultCode: Int) : SpeechInputResult

    /** The panel could not be opened. */
    data object Unavailable : SpeechInputResult
}

/** Opens the system voice panel. The panel records the audio, so the app needs no microphone permission. */
internal class SpeechInputContract : ActivityResultContract<SpeechInputRequest, SpeechInputResult>() {

    override fun createIntent(context: Context, input: SpeechInputRequest): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, input.languageTag)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, input.prompt)

    override fun parseResult(resultCode: Int, intent: Intent?): SpeechInputResult = when (resultCode) {
        Activity.RESULT_OK -> intent
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull { it.isNotBlank() }
            ?.let { SpeechInputResult.Text(it.trim()) }
            ?: SpeechInputResult.NoMatch
        Activity.RESULT_CANCELED -> SpeechInputResult.Cancelled
        RecognizerIntent.RESULT_NO_MATCH -> SpeechInputResult.NoMatch
        else -> SpeechInputResult.Failed(resultCode)
    }
}

/**
 * The chat language with the region of [locale] when both share the language. Only language and
 * region are used: [Locale.toLanguageTag] can also carry regional preferences (`-u-…`).
 */
internal fun speechLanguageTag(locale: Locale): String {
    val language = appChatLanguage(locale.language)
    val region = locale.country.takeIf { locale.language == language && it.isNotEmpty() }
        ?: if (language == "es") "ES" else "US"
    return "$language-$region"
}

/** Adds [dictated] after [draft], with a space only when the draft does not already end in whitespace. */
internal fun appendDictation(draft: String, dictated: String): String =
    if (draft.isEmpty() || draft.last().isWhitespace()) draft + dictated else "$draft $dictated"
