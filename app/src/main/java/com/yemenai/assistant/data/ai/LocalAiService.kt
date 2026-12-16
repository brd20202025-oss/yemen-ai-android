package com.yemenai.assistant.data.ai

import com.yemenai.assistant.data.local.KnowledgeItemEntity
import com.yemenai.assistant.data.local.MemoryItemEntity

class LocalAiService {

    fun generateOfflineReply(
        prompt: String,
        memories: List<MemoryItemEntity>,
        knowledge: List<KnowledgeItemEntity>
    ): String {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            return "الوضع الحالي: محلي بدون إنترنت.\nاكتب سؤالك وسأبحث في الذاكرة والمعرفة المحفوظة على جهازك."
        }

        val keywords = cleanPrompt
            .lowercase()
            .split(Regex("[\\s،.؟!؛:()\\[\\]\"']+"))
            .filter { it.length >= 2 }
            .distinct()

        val matchedMemories = memories.filter { item ->
            val hay = "${item.title} ${item.content}".lowercase()
            hay.contains(cleanPrompt.lowercase()) || keywords.any { hay.contains(it) }
        }.take(3)

        val matchedKnowledge = knowledge.filter { item ->
            val hay = "${item.title} ${item.content} ${item.source}".lowercase()
            hay.contains(cleanPrompt.lowercase()) || keywords.any { hay.contains(it) }
        }.take(3)

        val sb = StringBuilder()
        sb.appendLine("[الوضع المحلي — بدون إنترنت]")
        sb.appendLine("سؤالك: \"$cleanPrompt\"")
        sb.appendLine()

        if (matchedMemories.isNotEmpty()) {
            sb.appendLine("من الذاكرة المحفوظة:")
            matchedMemories.forEach { mem ->
                sb.appendLine("• ${mem.title}: ${mem.content}")
            }
            sb.appendLine()
        }

        if (matchedKnowledge.isNotEmpty()) {
            sb.appendLine("من قاعدة المعرفة المحفوظة محلياً:")
            matchedKnowledge.forEach { kn ->
                val snippet = kn.content.take(260).let {
                    if (kn.content.length > 260) "$it..." else it
                }
                sb.appendLine("• ${kn.title} (${kn.source}): $snippet")
            }
            sb.appendLine()
        }

        if (matchedMemories.isEmpty() && matchedKnowledge.isEmpty()) {
            sb.appendLine("لم أجد تطابقاً مباشراً في ذاكرتك أو معرفتك المحفوظة محلياً.")
            sb.appendLine("يمكنك إضافة ملاحظة إلى الذاكرة أو استيراد/جلب نص إلى قاعدة المعرفة عند توفر الإنترنت، أو التبديل إلى الوضع السحابي.")
        } else {
            sb.appendLine("ملاحظة: هذه الخلاصة مبنية على البيانات المخزنة محلياً على جهازك فقط.")
        }

        return sb.toString().trim()
    }
}
