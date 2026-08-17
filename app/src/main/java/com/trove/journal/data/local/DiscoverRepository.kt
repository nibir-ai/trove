package com.trove.journal.data.local

import com.trove.journal.data.models.DiscoverCategoryType
import com.trove.journal.data.models.DiscoverPrompt

class DiscoverRepository {

    private val prompts = listOf(
        DiscoverPrompt(
            id = "prompt-peace-release",
            category = "Reflection Prompt",
            title = "What is something you can release to make space for peace?",
            subtitle = "Inspiration for your journey",
            reflectionNotes = "Let go of what weighs you down so you can welcome more calm, joy, and balance into your life.",
            supportingQuestions = listOf(
                "What no longer serves me?",
                "What am I holding onto out of habit?",
                "How would my life feel lighter?",
                "What would I choose today?"
            ),
            categoryType = DiscoverCategoryType.REFLECTION.name
        ),
        DiscoverPrompt(
            id = "prompt-quiet-victory",
            category = "Reflection Prompt",
            title = "What quiet victory went unnoticed this week?",
            subtitle = "Recognizing subtle progress",
            reflectionNotes = "Not all triumphs arrive with applause. Sometimes staying patient or pausing before reacting is the greatest victory.",
            supportingQuestions = listOf(
                "When did I show resilience quietly?",
                "What small step moved me toward peace?",
                "How can I acknowledge myself today?"
            ),
            categoryType = DiscoverCategoryType.REFLECTION.name
        ),
        DiscoverPrompt(
            id = "prompt-color-of-day",
            category = "Reflection Prompt",
            title = "If today had a color, what would it be and why?",
            subtitle = "Sensory reflection",
            reflectionNotes = "Colors hold emotions and textures. Give today a hue and explore what feeling it carries.",
            supportingQuestions = listOf(
                "What shade captures the mood of the morning?",
                "Is the tone warm, muted, or vibrant?",
                "What does this color invite you to feel?"
            ),
            categoryType = DiscoverCategoryType.REFLECTION.name
        ),
        DiscoverPrompt(
            id = "prompt-gentle-care",
            category = "Self-Care Ideas",
            title = "How can you be gentle with yourself today?",
            subtitle = "Simple practices to nurture well-being",
            reflectionNotes = "Self-care begins with the internal voice you use when things are messy or slow.",
            supportingQuestions = listOf(
                "Where am I demanding perfection from myself?",
                "What would compassion look like right now?",
                "What simple physical comfort do I need today?"
            ),
            categoryType = DiscoverCategoryType.SELF_CARE.name
        ),
        DiscoverPrompt(
            id = "prompt-boundary-peace",
            category = "Self-Care Ideas",
            title = "What boundary protected your peace recently?",
            subtitle = "Honoring your limits",
            reflectionNotes = "Saying no to noise is saying yes to presence.",
            supportingQuestions = listOf(
                "What felt draining before I stepped back?",
                "How did choosing myself create relief?",
                "What future boundary can I gently maintain?"
            ),
            categoryType = DiscoverCategoryType.SELF_CARE.name
        ),
        DiscoverPrompt(
            id = "prompt-letter-future",
            category = "Guided Journeys",
            title = "A letter to your future self in the next season",
            subtitle = "Focused exercises for clarity",
            reflectionNotes = "Speak to the version of you that will read this months from now.",
            supportingQuestions = listOf(
                "What hopes do I hold for that version of me?",
                "What quiet strength do I want them to remember?",
                "What gratitude can I send forward?"
            ),
            categoryType = DiscoverCategoryType.GUIDED_JOURNEYS.name
        ),
        DiscoverPrompt(
            id = "prompt-what-is-enough",
            category = "Guided Journeys",
            title = "What does 'enough' feel like to you?",
            subtitle = "Finding contentment",
            reflectionNotes = "In a world that constantly asks for more, defining 'enough' is an act of quiet freedom.",
            supportingQuestions = listOf(
                "When do I feel genuinely satisfied?",
                "What simple pleasures make a day complete?",
                "How can I rest in this present moment?"
            ),
            categoryType = DiscoverCategoryType.GUIDED_JOURNEYS.name
        )
    )

    fun getDailyPrompt(): DiscoverPrompt {
        return prompts[0]
    }

    fun getPromptById(id: String): DiscoverPrompt? {
        return prompts.find { it.id == id } ?: prompts.firstOrNull()
    }

    fun getPromptsByCategory(type: DiscoverCategoryType): List<DiscoverPrompt> {
        return prompts.filter { it.categoryType == type.name }
    }

    fun getAllPrompts(): List<DiscoverPrompt> {
        return prompts
    }
}
