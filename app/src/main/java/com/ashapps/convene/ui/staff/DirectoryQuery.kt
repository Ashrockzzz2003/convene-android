package com.ashapps.convene.ui.staff

import com.ashapps.convene.data.model.ConferenceRole
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.Vertical
import com.ashapps.convene.data.model.label
import com.ashapps.convene.data.remote.toVerticalOrNull

data class DirectoryQueryTokens(
    val text: String,
    val role: ConferenceRole? = null,
    val type: StaffCategory? = null,
    val org: Vertical? = null,
)

private val TOKEN = Regex("""\b(role|type|org):(\S+)""", RegexOption.IGNORE_CASE)

fun parseDirectoryQuery(raw: String): DirectoryQueryTokens {
    var role: ConferenceRole? = null
    var type: StaffCategory? = null
    var org: Vertical? = null
    TOKEN.findAll(raw).forEach { match ->
        val kind = match.groupValues[1].lowercase()
        val value = match.groupValues[2].trim().lowercase().replace('-', '_')
        when (kind) {
            "role" -> role = ConferenceRole.entries.firstOrNull { entry ->
                val name = entry.name.lowercase()
                val label = entry.label().lowercase().replace(' ', '_')
                name == value || label == value || name.contains(value) || label.contains(value)
            }
            "type" -> type = StaffCategory.entries.firstOrNull { entry ->
                entry.name.lowercase() == value || entry.label().lowercase() == value
            }
            "org" -> org = value.toVerticalOrNull()
                ?: Vertical.entries.firstOrNull {
                    it.name.lowercase() == value || it.label().lowercase() == value
                }
        }
    }
    val text = raw.replace(TOKEN, "").trim().replace(Regex("""\s+"""), " ")
    return DirectoryQueryTokens(text = text, role = role, type = type, org = org)
}
