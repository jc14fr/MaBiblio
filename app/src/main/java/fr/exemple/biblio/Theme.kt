package fr.exemple.biblio

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

const val THEME_AUTO = "auto"
const val THEME_CLAIR = "clair"
const val THEME_SOMBRE = "sombre"

// Choix courant, observé par l'interface : un changement est appliqué immédiatement
object ThemeApp {
    var choix by mutableStateOf(THEME_AUTO)

    fun charger(contexte: Context) {
        choix = contexte.getSharedPreferences("affichage", Context.MODE_PRIVATE)
            .getString("theme", THEME_AUTO) ?: THEME_AUTO
    }

    fun enregistrer(contexte: Context, nouveau: String) {
        contexte.getSharedPreferences("affichage", Context.MODE_PRIVATE)
            .edit().putString("theme", nouveau).apply()
        choix = nouveau
    }
}

// Renvoie true si le thème sombre doit être utilisé
@Composable
fun sombreActif(): Boolean = when (ThemeApp.choix) {
    THEME_CLAIR -> false
    THEME_SOMBRE -> true
    else -> isSystemInDarkTheme()
}