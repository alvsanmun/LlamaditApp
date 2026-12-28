/*
 * LlamaditApp
 * Copyright (C) 2026 alvsanmun
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.launcherfacil.cuidador

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Idioma de la app del cuidador: el del móvil, o el que elija en la portada. Lo usan la web
 * (cuidador/i18n.js) y los textos nativos (notificaciones, actualizaciones).
 */
object Lang {
    private const val KEY = "lang"

    private fun prefs(context: Context) = context.getSharedPreferences("app", Context.MODE_PRIVATE)

    /** El elegido ("es", "en"…), o "" para usar el del móvil. */
    fun chosen(context: Context): String = prefs(context).getString(KEY, "").orEmpty()

    fun choose(context: Context, tag: String) = prefs(context).edit().putString(KEY, tag).apply()

    fun wrap(base: Context): Context {
        val tag = chosen(base)
        if (tag.isEmpty()) return base
        val config = Configuration(base.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
        return base.createConfigurationContext(config)
    }
}
