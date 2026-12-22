package fr.exemple.biblio

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

const val EMAIL_CONTACT = "apk@jc14fr.ovh"
const val CAFE_URL = "https://revolut.me/jc14fr"

// Bouton « ⋮ » en haut à droite : Version, Thème, Payer un café, Me contacter
@Composable
fun MenuTroisPoints() {
    val contexte = LocalContext.current
    var menuOuvert by remember { mutableStateOf(false) }
    var versionAffichee by remember { mutableStateOf(false) }
    var themeOuvert by remember { mutableStateOf(false) }

    val versionInstallee = remember {
        try {
            contexte.packageManager.getPackageInfo(contexte.packageName, 0).versionName
        } catch (e: Exception) {
            "inconnue"
        }
    }

    IconButton(onClick = { menuOuvert = true }) {
        Text("⋮", style = MaterialTheme.typography.titleLarge)
    }

    DropdownMenu(expanded = menuOuvert, onDismissRequest = { menuOuvert = false }) {
        DropdownMenuItem(
            text = { Text("Version") },
            onClick = {
                menuOuvert = false
                versionAffichee = true
            }
        )
        DropdownMenuItem(
            text = { Text("Thème") },
            onClick = {
                menuOuvert = false
                themeOuvert = true
            }
        )
        DropdownMenuItem(
            text = { Text("Payer un café ☕") },
            onClick = {
                menuOuvert = false
                contexte.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(CAFE_URL)))
            }
        )
        DropdownMenuItem(
            text = { Text("Me contacter") },
            onClick = {
                menuOuvert = false
                val intention = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:$EMAIL_CONTACT")
                    putExtra(Intent.EXTRA_SUBJECT, "Ma Biblio")
                }
                contexte.startActivity(intention)
            }
        )
    }

    if (versionAffichee) {
        AlertDialog(
            onDismissRequest = { versionAffichee = false },
            title = { Text("Version") },
            text = { Text("Ma Biblio, version $versionInstallee") },
            confirmButton = {
                TextButton(onClick = { versionAffichee = false }) { Text("OK") }
            }
        )
    }

    if (themeOuvert) {
        AlertDialog(
            onDismissRequest = { themeOuvert = false },
            title = { Text("Thème") },
            text = {
                Column {
                    TextButton(onClick = {
                        ThemeApp.enregistrer(contexte, THEME_AUTO)
                        themeOuvert = false
                    }) {
                        Text("Automatique (suit le téléphone)")
                    }
                    TextButton(onClick = {
                        ThemeApp.enregistrer(contexte, THEME_CLAIR)
                        themeOuvert = false
                    }) {
                        Text("Clair")
                    }
                    TextButton(onClick = {
                        ThemeApp.enregistrer(contexte, THEME_SOMBRE)
                        themeOuvert = false
                    }) {
                        Text("Sombre")
                    }
                }
            },
            confirmButton = { },
            dismissButton = {
                TextButton(onClick = { themeOuvert = false }) { Text("Annuler") }
            }
        )
    }
}