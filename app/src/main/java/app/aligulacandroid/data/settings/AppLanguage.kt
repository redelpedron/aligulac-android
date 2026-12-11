package app.aligulacandroid.data.settings

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * The app's own language, separate from the device's. Unset (null) means follow the device, which
 * falls back to English for languages the app doesn't ship.
 *
 * Android 13+ keeps the choice itself (it also shows under the system's per-app language
 * settings) and restarts the activity when it changes. Older versions have no per-app language,
 * so the choice is kept here and applied by wrapping each activity's base context in [wrap].
 */
object AppLanguage {
    /**
     * The languages the app ships strings for, as BCP 47 tags: the languages aligulac.com offers,
     * plus Korean. Keep in step with res/xml/locales_config.xml and the values-* folders.
     */
    val supported: List<String> = listOf("en", "fr", "pl", "da", "nb", "zh-Hans", "ko")

    /** Each language named in itself, as the site's language page does. */
    fun nativeName(tag: String): String = when (tag) {
        "en" -> "English"
        "fr" -> "Français"
        "pl" -> "Polski"
        "da" -> "Dansk"
        "nb" -> "Norsk (bokmål)"
        "zh-Hans" -> "中文(简体)"
        "ko" -> "한국어"
        else -> Locale.forLanguageTag(tag).let { it.getDisplayName(it) }
    }

    /** The language picked in the app, or null when it follows the device. */
    fun current(context: Context): String? {
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales
                .takeUnless { it.isEmpty }?.get(0)?.toLanguageTag()
        } else {
            prefs(context).getString(KEY, null)
        }
        return tag?.let(::matchSupported)
    }

    /** Switch to [tag], or back to the device's language with null. Restarts [activity] to apply it. */
    fun set(activity: Activity, tag: String?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // The system stores it and recreates the activity.
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            val editor = prefs(activity).edit()
            if (tag == null) editor.remove(KEY) else editor.putString(KEY, tag)
            // apply() updates the in-memory copy at once, so the recreated activity reads the new value.
            editor.apply()
            activity.recreate()
        }
    }

    /** For Activity.attachBaseContext: applies the stored language below Android 13, else returns [base]. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = prefs(base).getString(KEY, null)
        // Formatters that read the default locale follow the choice too, and go back to the
        // device's language when the choice is cleared.
        val locale = tag?.let(Locale::forLanguageTag) ?: Resources.getSystem().configuration.locales[0]
        Locale.setDefault(locale)
        if (tag == null) return base
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }

    /** "zh-Hans-CN" or "zh-CN" from the system settings map to the "zh-Hans" the app offers. */
    private fun matchSupported(tag: String): String? {
        if (tag in supported) return tag
        val locale = Locale.forLanguageTag(tag)
        return when {
            locale.language == "zh" && locale.script != "Hant" && locale.country !in setOf("TW", "HK", "MO") -> "zh-Hans"
            locale.language == "no" -> "nb"
            else -> supported.firstOrNull { it == locale.language }
        }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private const val PREFS = "app_language"
    private const val KEY = "language_tag"
}
