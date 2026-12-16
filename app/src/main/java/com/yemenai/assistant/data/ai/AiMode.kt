package com.yemenai.assistant.data.ai

enum class AiMode(
    val code: String,
    val labelAr: String,
    val descriptionAr: String
) {
    CLOUD(
        code = "CLOUD",
        labelAr = "سحابي (يتطلب إنترنت)",
        descriptionAr = "يتصل بخدمة سحابية عبر الإنترنت عند توفر اتصال ومفتاح API."
    ),
    OFFLINE(
        code = "OFFLINE",
        labelAr = "محلي بدون إنترنت",
        descriptionAr = "يعمل بالكامل على الجهاز بالاعتماد على الذاكرة والمعرفة المحفوظة محلياً."
    );

    companion object {
        fun fromCode(value: String?): AiMode {
            return entries.firstOrNull { it.code.equals(value, ignoreCase = true) } ?: OFFLINE
        }
    }
}
