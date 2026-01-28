package com.japygo.shiftsleep.domain.usecase

import android.content.Context
import com.japygo.shiftsleep.R
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.ui.common.UiText
import javax.inject.Inject
import dagger.hilt.android.qualifiers.ApplicationContext

class SleepAdviceUseCase @Inject constructor(
    @ApplicationContext private val context: Context // Kept for future needs or removed if unused? 
    // Actually UiText avoids needing context here. I can remove it if not used. 
    // But wait, I need context to resolve strings IF I was doing it here. 
    // With UiText, I DON'T need context here. I return UiText objects.
) {
    
    operator fun invoke(lastSession: SleepSessionEntity?): SleepAdvice {
        if (lastSession == null) {
            return SleepAdvice(
                message = UiText.StringResource(R.string.analysis_empty_msg),
                action = UiText.DynamicString("") // Or specific "Start tracking" string
            )
        }
        
        val score = lastSession.sleepScore
        return when {
            score >= 80 -> SleepAdvice(
                message = UiText.StringResource(R.string.sleep_advice_perfect),
                action = UiText.StringResource(R.string.sleep_advice_action_maintain)
            )
            score in 70..79 -> {
                val issues = mutableListOf<UiText>()
                
                // Using scoreDeep < 18 as proxy for < 13% deep sleep ratio
                if (lastSession.scoreDeep < 18) {
                    issues.add(UiText.StringResource(R.string.sleep_advice_deep_shortage))
                }
                if (lastSession.snoringMinutes > 60) {
                    issues.add(UiText.StringResource(R.string.sleep_advice_snoring))
                }
                
                val message = if (issues.isNotEmpty()) {
                    // We need to resolve these strings to join them.
                    // This is a tricky part of UiText in domain.
                    // If we want to join them, we need to defer the joining or resolve here.
                    // "Clean Code" suggests resolving in UI.
                    // But here logic constructs a sentence.
                    // A pragmatic way is to use the context injected to resolve the *partial* strings
                    // and return a DynamicString or a Format string.
                    
                    // Let's use context.getString() here since we have ApplicationContext injected in many places in this app.
                    // It's a pragmatic compromise for dynamic sentence construction.
                    val issueStrings = issues.map { 
                        when(it) {
                            is UiText.StringResource -> context.getString(it.resId, *it.args)
                            is UiText.DynamicString -> it.value
                        }
                    }
                    val joinedIssues = issueStrings.joinToString(", ")
                    UiText.StringResource(R.string.sleep_advice_combined_issues, joinedIssues)
                } else {
                    UiText.StringResource(R.string.sleep_advice_good)
                }
                
                SleepAdvice(
                    message = message,
                    action = UiText.StringResource(R.string.sleep_advice_action_detail)
                )
            }
            score in 60..69 -> SleepAdvice(
                message = UiText.StringResource(R.string.sleep_advice_normal),
                action = UiText.StringResource(R.string.sleep_advice_action_reschedule)
            )
            else -> SleepAdvice(
                message = UiText.StringResource(R.string.sleep_advice_bad),
                action = UiText.StringResource(R.string.sleep_advice_action_nap)
            )
        }
    }
}

data class SleepAdvice(
    val message: UiText,
    val action: UiText
)
