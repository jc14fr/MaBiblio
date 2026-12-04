package fr.exemple.biblio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// Liste les catégories dans l'ordre de l'arbre, avec leur niveau de profondeur
fun aplatirCategories(toutes: List<Categorie>): List<Pair<Categorie, Int>> {
    val parParent = toutes.groupBy { it.parentId }
    val resultat = mutableListOf<Pair<Categorie, Int>>()
    fun parcourir(parent: Long?, niveau: Int) {
        parParent[parent].orEmpty().sortedBy { it.nom }.forEach { cat ->
            resultat.add(cat to niveau)
            parcourir(cat.id, niveau + 1)
        }
    }
    parcourir(null, 0)
    return resultat
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EcranNonClasses(onRetour: () -> Unit, onOuvrirObjet: (Objet) -> Unit) {
    BackHandler(onBack = onRetour)

    val contexte = LocalContext.current
    val base = remember { BiblioDatabase.get(contexte) }
    val scope = rememberCoroutineScope()
    val nonClasses by base.objetDao().sansCategorie().collectAsState(initial = emptyList())
    val toutesCategories by base.categorieDao().toutes().collectAsState(initial = emptyList())

    // Identifiants des objets sélectionnés (gardés pendant la session)
    var selection by rememberSaveable { mutableStateOf(listOf<Long>()) }
    var dialogueDeplacer by rememberSaveable { mutableStateOf(false) }

    // Retire de la sélection les objets qui ont été déplacés ou supprimés
    LaunchedEffect(nonClasses) {
        val ids = nonClasses.map { it.id }.toSet()
        selection = selection.filter { it in ids }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TextButton(onClick = onRetour) { Text("← Retour") }

        TitreSection("Non classés", nonClasses.size)
        Text(
            "Appui long pour sélectionner, puis « Déplacer ».",
            style = MaterialTheme.typography.bodySmall
        )

        if (selection.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${selection.size} sélectionné(s)", modifier = Modifier.weight(1f))
                TextButton(onClick = { selection = emptyList() }) { Text("Annuler") }
                Button(onClick = { dialogueDeplacer = true }) { Text("Déplacer") }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (nonClasses.isEmpty()) {
            Text(
                "Tous tes objets sont rangés dans une catégorie.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(nonClasses) { objet ->
                val coche = objet.id in selection
                LigneCarte(
                    titre = (if (coche) "✔ " else "") + objet.titre,
                    sousTitre = objet.auteur.takeIf { it.isNotBlank() },
                    onClick = {
                        if (selection.isEmpty()) {
                            onOuvrirObjet(objet)
                        } else {
                            selection = if (coche) selection - objet.id else selection + objet.id
                        }
                    },
                    onLongClick = {
                        if (!coche) selection = selection + objet.id
                    }
                )
            }
        }
    }

    if (dialogueDeplacer) {
        val choix = aplatirCategories(toutesCategories)
        AlertDialog(
            onDismissRequest = { dialogueDeplacer = false },
            title = { Text("Déplacer ${selection.size} objet(s) vers…") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (choix.isEmpty()) {
                        Text("Crée d'abord une catégorie depuis l'accueil.")
                    }
                    choix.forEach { (cat, niveau) ->
                        val libelle = if (niveau > 0) {
                            "    ".repeat(niveau) + "↳ " + cat.nom
                        } else {
                            cat.nom
                        }
                        TextButton(onClick = {
                            val ids = selection
                            scope.launch { base.objetDao().deplacer(ids, cat.id) }
                            selection = emptyList()
                            dialogueDeplacer = false
                        }) {
                            Text(libelle)
                        }
                    }
                }
            },
            confirmButton = { },
            dismissButton = {
                TextButton(onClick = { dialogueDeplacer = false }) { Text("Annuler") }
            }
        )
    }
}