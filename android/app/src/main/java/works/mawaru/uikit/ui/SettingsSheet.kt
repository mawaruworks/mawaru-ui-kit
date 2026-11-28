package works.mawaru.uikit.ui

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import works.mawaru.uikit.R
import works.mawaru.uikit.containers.MawaruSheet
import works.mawaru.uikit.containers.rememberSheetNav
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/*
 * 設定シート：今は「言語」だけ。
 * 言語は Android 13 からの「アプリごとの言語」（LocaleManager）で切り替える。
 * 端末の 設定 → アプリ → まわる UI Kit → 言語 と同じ設定なので、どちらで変えても同じになる。
 * 切り替えると OS が画面を作り直し、文言とフォント（英語は Allo、日本語はまわるサンズ）が入れ替わる。
 */

private sealed interface SettingsPage {
    data object Root : SettingsPage
    data object Language : SettingsPage
}

/** 選べる言語。null は「システムの言語」。名前はその言語自身で書く（Android の言語の一覧と同じ） */
private val languages = listOf(null, "en", "ja")

private fun languageLabel(tag: String?, systemLabel: String) = when (tag) {
    null -> systemLabel
    "en" -> "English"
    "ja" -> "日本語"
    else -> tag
}

private val perAppLanguageSupported get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/** 今アプリに設定されている言語（未設定なら null） */
private fun appLanguage(context: Context): String? {
    if (!perAppLanguageSupported) return null
    val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
    return if (locales.isEmpty) null else locales[0].language
}

private fun setAppLanguage(context: Context, tag: String?) {
    if (!perAppLanguageSupported) return
    context.getSystemService(LocaleManager::class.java).applicationLocales =
        if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
}

@Composable
fun SettingsSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val res = LocalResources.current
    val nav = rememberSheetNav<SettingsPage>(SettingsPage.Root)
    val current = appLanguage(context)
    val systemLabel = stringResource(R.string.language_system)

    MawaruSheet(
        nav = nav,
        title = { p -> res.getString(if (p is SettingsPage.Language) R.string.language else R.string.settings) },
        onDismiss = onDismiss,
    ) { p ->
        when (p) {
            SettingsPage.Root -> {
                PlainRow(
                    title = stringResource(R.string.language),
                    supporting = if (perAppLanguageSupported) null else stringResource(R.string.language_needs_13),
                    leading = { RowIcon(MawaruIcons.Language) },
                    trailing = { RowValue(languageLabel(current, systemLabel), chevron = perAppLanguageSupported) },
                    onClick = { if (perAppLanguageSupported) nav.push(SettingsPage.Language) },
                )
                Footnote(stringResource(R.string.language_footer))
            }
            SettingsPage.Language -> {
                languages.forEach { tag ->
                    RadioRow(
                        title = languageLabel(tag, systemLabel),
                        selected = tag == current,
                        onClick = {
                            if (tag == current) nav.pop() else setAppLanguage(context, tag)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Footnote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = Mw.colors.inkSub,
        modifier = Modifier.padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.m),
    )
}
