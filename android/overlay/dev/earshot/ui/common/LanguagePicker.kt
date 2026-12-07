package dev.earshot.ui.common

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import dev.earshot.AppLanguage
import dev.earshot.R
import java.util.Locale

private val languages = listOf("zh-Hans" to "简体中文", "zh-Hant" to "繁體中文", "en" to "English")

@Composable
internal fun LanguagePicker(modifier: Modifier = Modifier) {
    val activity = LocalActivity.current ?: return
    val configuration = LocalConfiguration.current
    val selected = remember(activity, configuration) {
        val tag = AppLanguage.selected(activity).substringBefore(',')
        val locale = Locale.forLanguageTag(tag)
        when (locale.language) {
            "zh" -> if (locale.script == "Hant" ||
                (locale.script.isEmpty() && locale.country in setOf("TW", "HK", "MO"))
            ) "zh-Hant" else "zh-Hans"
            "en" -> "en"
            else -> tag
        }
    }
    val system = stringResource(R.string.language_system)
    val options = languages + ("" to system)
    val current = options.firstOrNull { it.first == selected }?.second
        ?: configuration.locales[0].let { it.getDisplayName(it) }
    var expanded by remember { mutableStateOf(false) }

    Box(modifier) {
        TextButton(onClick = { expanded = true }) {
            Text(stringResource(R.string.language_picker, current))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (tag, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    modifier = Modifier.semantics { this.selected = tag == selected },
                    trailingIcon = if (tag == selected) {
                        { Text("✓") }
                    } else null,
                    onClick = {
                        expanded = false
                        AppLanguage.select(activity, tag)
                    },
                )
            }
        }
    }
}
