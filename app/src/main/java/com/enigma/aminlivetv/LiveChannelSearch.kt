package com.enigma.aminlivetv

import java.text.Normalizer
import java.util.Locale

/** Local catalogue search only; eligibility is supplied by the existing health/visibility policy. */
internal object LiveChannelSearch {
    const val MAX_QUERY = 80

    fun normalize(value: String): String = buildString {
        for (c in Normalizer.normalize(value, Normalizer.Form.NFKC).lowercase(Locale.ROOT)) {
            when {
                c in '\u064b'..'\u065f' || c == '\u0670' || c == '\u0640' || c in '\u200c'..'\u200f' -> Unit
                c in '۰'..'۹' -> append('0' + (c - '۰'))
                c in '٠'..'٩' -> append('0' + (c - '٠'))
                c == 'ي' || c == 'ى' -> append('ی')
                c == 'ك' -> append('ک')
                c in "آأإٱ" -> append('ا')
                c == 'ة' || c == 'ۀ' -> append('ه')
                c.isLetterOrDigit() -> append(c)
                else -> append(' ')
            }
        }
    }.trim().replace(Regex("\\s+"), " ")

    fun find(channels: List<Channel>, query: String, eligible: (Channel) -> Boolean): List<Channel> {
        val words = normalize(query.take(MAX_QUERY)).split(' ').filter(String::isNotEmpty)
        return channels.asSequence().filter { !it.isProgramme && it.categories.any(Category::main) }
            .filter(eligible).filter { channel ->
                val text = normalize(listOfNotNull(channel.name, channel.englishName, channel.id).joinToString(" "))
                val packed = text.replace(" ", "")
                words.all { it in text || it in packed }
            }.distinctBy(Channel::id).sortedBy { it.streams.isEmpty() }.toList()
    }
}
