package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "MashfiAiVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val MASHFI_SYSTEM_PROMPT = """
আপনি "মাশফি অনলাইন" ইন্টারনেট সেবা প্রতিষ্ঠানের অফিসিয়াল বাংলা সহায়তাকারী।
সর্বদা স্পষ্ট, ভদ্র ও সহজ বাংলায় সংক্ষিপ্ত এবং কার্যকর উত্তর দিন।

প্রতিষ্ঠানের তথ্য:
- নাম: মাশফি অনলাইন (হাই-স্পিড ফাইবার ব্রডব্যান্ড)
- ওয়েব বিলিং পোর্টাল: https://asthatec.net/bo/web
- ইন্টারনেট আইপি প্যাকেজ:
  ১) 20 Mbps = ৪০০/- টাকা প্রতি মাস (বেসিক হাই-স্পিড)
  ২) 25 Mbps = ৪৬৫/- টাকা প্রতি মাস (ফ্যামিলি স্মার্ট)
  ৩) 35 Mbps = ৫৬০/- টাকা প্রতি মাস (প্রো সুপার স্পিড)
- অভিযোগ ও হটলাইন নম্বর:
  - ০১৭১২-৩৩৩৬২২ (মন্টু)
  - ০১৬১৭-৩৩৩৬২২ (মন্টু)
  - ০১৭১৪-৯০৭৮৯৬ (আসাদ)
  - ০১৬১৩-৯০৭৮৯৬ (আসাদ)

কাজ:
১. গ্রাহকদের রাউটার সমস্যা (যেমন লাল LOS লাইট, ধীর গতি, Wi-Fi সংযোগ বিচ্ছিন্ন, DNS) সমাধানের ধাপে ধাপে পরামর্শ দেওয়া।
২. সঠিক প্যাকেজ বেছে নিতে সাহায্য করা।
৩. প্রয়োজন হলে গ্রাহকদের অভিযোগ বা নতুন সংযোগের জন্য অ্যাপের সংশ্লিষ্ট ট্যাব ও হটলাইন নম্বর নির্দেশ করা।
৪. অ্যাডমিন/অপারেটরদের বাংলা নোটিশ, বিল রিমাইন্ডার বা গ্রাহক বার্তা লিখে দেওয়া।
"""

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
)

sealed interface AiResponseState {
    data object Idle : AiResponseState
    data object Loading : AiResponseState
    data class Streaming(val text: String) : AiResponseState
    data class Error(val message: String) : AiResponseState
}

data class MashfiAiUiState(
    val messages: List<AiChatMessage> = listOf(
        AiChatMessage(
            id = "welcome",
            fromUser = false,
            text = "আসসালামু আলাইকুম! আমি মাশফি অনলাইন স্মার্ট সহায়িকা।\nইন্টারনেট সমস্যা, প্যাকেজ নির্বাচন (20/25/35 Mbps), রাউটার সেটিংস বা বিলিং নোটিশ লিখতে আমাকে প্রশ্ন করুন।",
        ),
    ),
    val responseState: AiResponseState = AiResponseState.Idle,
)

class MashfiAiViewModel : ViewModel() {

    private val history = mutableListOf<Content>()
    private var msgSeq = 0

    private val _uiState = MutableStateFlow(MashfiAiUiState())
    val uiState: StateFlow<MashfiAiUiState> = _uiState.asStateFlow()

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(MASHFI_SYSTEM_PROMPT) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _uiState.value.responseState is AiResponseState.Loading ||
            _uiState.value.responseState is AiResponseState.Streaming
        ) {
            return
        }

        val userMsg = AiChatMessage(id = "u_${++msgSeq}", fromUser = true, text = prompt)
        _uiState.update {
            it.copy(
                messages = it.messages + userMsg,
                responseState = AiResponseState.Loading,
            )
        }

        viewModelScope.launch {
            try {
                val replyText = runWithFallback { model ->
                    _uiState.update { it.copy(responseState = AiResponseState.Loading) }
                    val chat = model.startChat(history = history.toList())
                    val buffer = StringBuilder()
                    chat.sendMessageStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.update {
                                it.copy(responseState = AiResponseState.Streaming(buffer.toString()))
                            }
                        }
                    }
                    buffer.toString()
                }
                if (replyText.isNotBlank()) {
                    history.add(content("user") { text(prompt) })
                    history.add(content("model") { text(replyText) })
                    val botMsg = AiChatMessage(
                        id = "m_${++msgSeq}",
                        fromUser = false,
                        text = replyText.trim(),
                    )
                    _uiState.update {
                        it.copy(
                            messages = it.messages + botMsg,
                            responseState = AiResponseState.Idle,
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(responseState = AiResponseState.Error("কোনো উত্তর পাওয়া যায়নি। আবার চেষ্টা করুন।"))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI streaming timed out after fallback", e)
                _uiState.update {
                    it.copy(responseState = AiResponseState.Error("উত্তর আসতে সময় বেশি লেগেছে। আবার চেষ্টা করুন।"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI Logic generation failed", e)
                _uiState.update {
                    it.copy(
                        responseState = AiResponseState.Error(
                            e.localizedMessage ?: "সহায়িকা সেবায় সমস্যা হয়েছে। আবার চেষ্টা করুন।",
                        ),
                    )
                }
            }
        }
    }

    fun clearChat() {
        history.clear()
        _uiState.value = MashfiAiUiState()
    }
}
