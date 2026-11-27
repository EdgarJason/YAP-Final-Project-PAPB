package com.example.yap_finalprojectpapb.data

internal fun appendStudioDictation(draft: String, transcript: String, limit: Int): String? {
    val spoken = transcript.trim()
    if (spoken.isEmpty()) return draft
    val separator = if (draft.isNotEmpty() && !draft.last().isWhitespace()) " " else ""
    return (draft + separator + spoken).takeIf { it.length <= limit }
}
