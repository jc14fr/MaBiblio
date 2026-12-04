package fr.exemple.biblio

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.File
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@Composable
fun EcranDetailObjet(objet: Objet, onRetour: () -> Unit, onOuvrirObjet: (Objet) -> Unit) {
    BackHandler(onBack = onRetour)

    val contexte = LocalContext.current
    val base = remember { BiblioDatabase.get(contexte) }
    val scope = rememberCoroutineScope()
    val tous by base.objetDao().tous().collectAsState(initial = emptyList())

    var enEdition by rememberSaveable { mutableStateOf(false) }
    var titre by rememberSaveable { mutableStateOf(objet.titre) }
    var auteur by rememberSaveable { mutableStateOf(objet.auteur) }
    var isbn by rememberSaveable { mutableStateOf(objet.isbn ?: "") }
    var serie by rememberSaveable { mutableStateOf(objet.serie ?: "") }
    var tome by rememberSaveable { mutableStateOf(objet.numeroTome?.toString() ?: "") }
    var statutNom by rememberSaveable { mutableStateOf(objet.statut.name) }
    var confirmerSuppression by remember { mutableStateOf(false) }

    // Nouvelle pochette choisie en mode édition (chemin local), sinon celle d'origine
    var nouvelleCouverture by rememberSaveable { mutableStateOf<String?>(null) }
    var cheminPhotoEnCours by rememberSaveable { mutableStateOf<String?>(null) }
    var messagePochette by rememberSaveable { mutableStateOf("") }

    val couvertureAffichee = nouvelleCouverture ?: objet.couvertureUrl

    val image = remember(couvertureAffichee) {
        val chemin = couvertureAffichee
        if (chemin != null && File(chemin).exists()) {
            BitmapFactory.decodeFile(chemin)?.asImageBitmap()
        } else {
            null
        }
    }

    // Photo prise avec l'appareil : réduite puis proposée comme nouvelle pochette
    val photoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok) {
            cheminPhotoEnCours?.let {
                compresserPhoto(File(it))
                nouvelleCouverture = it
                messagePochette = "Nouvelle photo enregistrée"
            }
        } else {
            messagePochette = "Photo annulée"
        }
    }

    val nomSerie = serie.trim()
    val numero = tome.trim().toIntOrNull()
    val suivant: Objet? = if (nomSerie.isNotBlank() && numero != null) {
        tous.find { it.id != objet.id && it.serie?.trim() == nomSerie && it.numeroTome == numero + 1 }
    } else {
        null
    }

        Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        TextButton(onClick = onRetour) { Text("← Retour") }

        val bitmap = image
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Couverture de ${objet.titre}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(220.dp)
            )
            Spacer(Modifier.height(12.dp))
        }

        if (!enEdition) {
            Text(titre, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            if (auteur.isNotBlank()) {
                Text("Auteur : $auteur", style = MaterialTheme.typography.bodyLarge)
            }
            if (isbn.isNotBlank()) {
                Text("ISBN : $isbn", style = MaterialTheme.typography.bodyLarge)
            }
            if (nomSerie.isNotBlank()) {
                Text(
                    "Série : $nomSerie" + (numero?.let { ", tome $it" } ?: ""),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (nomSerie.isNotBlank() && numero != null) {
                if (suivant != null) {
                    TextButton(onClick = { onOuvrirObjet(suivant) }) {
                        Text("Tome suivant : ${suivant.titre}")
                    }
                } else {
                    Text(
                        "Tome suivant (n°${numero + 1}) : pas dans ta bibliothèque",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Text(
                if (statutNom == Statut.SOUHAITE.name) "Statut : souhait" else "Statut : possédé",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(16.dp))
            Row {
                Button(onClick = { enEdition = true }) { Text("Modifier") }
                OutlinedButton(onClick = { confirmerSuppression = true }) { Text("Supprimer") }
            }
        } else {
            OutlinedTextField(
                value = titre,
                onValueChange = { titre = it },
                label = { Text("Titre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = auteur,
                onValueChange = { auteur = it },
                label = { Text("Auteur") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = isbn,
                onValueChange = { isbn = it },
                label = { Text("ISBN") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = serie,
                onValueChange = { serie = it },
                label = { Text("Série (facultatif)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = tome,
                onValueChange = { tome = it },
                label = { Text("Numéro de tome (facultatif)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            // Changement de pochette
            Text("Couverture", style = MaterialTheme.typography.titleSmall)
            Row {
                OutlinedButton(onClick = {
                    val (fichier, uri) = preparerFichierPhoto(contexte)
                    cheminPhotoEnCours = fichier.absolutePath
                    photoLauncher.launch(uri)
                }) {
                    Text("Prendre une photo")
                }
                Spacer(Modifier.height(0.dp))
                OutlinedButton(onClick = {
                    val code = isbn.trim()
                    if (code.isBlank()) {
                        messagePochette = "Saisis d'abord l'ISBN"
                    } else {
                        messagePochette = "Recherche en cours..."
                        scope.launch {
                            val infos = chercherParIsbn(code) ?: chercherBnf(code)
                            val url = infos?.urlCouverture
                            if (url != null) {
                                val chemin = telechargerPochette(contexte, url)
                                if (chemin != null) {
                                    nouvelleCouverture = chemin
                                    messagePochette = "Pochette trouvée en ligne"
                                } else {
                                    messagePochette = "Téléchargement impossible"
                                }
                            } else {
                                messagePochette = "Aucune pochette trouvée en ligne"
                            }
                        }
                    }
                }) {
                    Text("Chercher en ligne")
                }
            }
            if (messagePochette.isNotBlank()) {
                Text(messagePochette, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))

            Row {
                Button(onClick = {
                    if (titre.isNotBlank()) {
                        val nouveau = objet.copy(
                            titre = titre.trim(),
                            auteur = auteur.trim(),
                            isbn = isbn.trim().ifBlank { null },
                            serie = nomSerie.ifBlank { null },
                            numeroTome = numero,
                            statut = Statut.valueOf(statutNom),
                            couvertureUrl = nouvelleCouverture ?: objet.couvertureUrl
                        )
                        scope.launch { base.objetDao().modifier(nouveau) }
                        enEdition = false
                        messagePochette = ""
                    }
                }) {
                    Text("Enregistrer")
                }
                OutlinedButton(onClick = {
                    titre = objet.titre
                    auteur = objet.auteur
                    isbn = objet.isbn ?: ""
                    serie = objet.serie ?: ""
                    tome = objet.numeroTome?.toString() ?: ""
                    statutNom = objet.statut.name
                    nouvelleCouverture = null
                    messagePochette = ""
                    enEdition = false
                }) {
                    Text("Annuler")
                }
            }
        }
    }

    if (confirmerSuppression) {
        AlertDialog(
            onDismissRequest = { confirmerSuppression = false },
            title = { Text("Supprimer l'objet ?") },
            text = {
                Text("« $titre » sera supprimé. Ses prêts et emprunts éventuels seront aussi effacés.")
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { base.objetDao().supprimer(objet) }
                    confirmerSuppression = false
                    onRetour()
                }) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { confirmerSuppression = false }) { Text("Annuler") }
            }
        )
    }
}