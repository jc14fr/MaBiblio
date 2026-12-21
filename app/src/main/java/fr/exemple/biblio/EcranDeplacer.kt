package fr.exemple.biblio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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

// source = null : objets sans catégorie ; source = une catégorie : ses objets directs
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EcranDeplacer(
    source: Categorie?,
    onRetour: () -> Unit,
    onOuvrirObjet: (Objet) -> Unit
) {
    BackHandler(onBack = onRetour)

    val contexte = LocalContext.current
    val base = remember { BiblioDatabase.get(contexte) }
    val scope = rememberCoroutineScope()

    val objets by (
        if (source == null) base.objetDao().sansCategorie()
        else base.objetDao().dansCategorie(source.id)
    ).collectAsState(initial = emptyList())
    val toutesCategories by base.categorieDao().toutes().collectAsState(initial = emptyList())

    var selection by rememberSaveable { mutableStateOf(listOf<Long>()) }
    var dialogueDeplacer by rememberSaveable { mutableStateOf(false) }

    // Retire de la sélection les objets qui ont été déplacés ou supprimés
    LaunchedEffect(objets) {
        val ids = objets.map { it.id }.toSet()
        selection = selection.filter { it in ids }
    }

    val titre = if (source == null) "Non classés" else "Dans ${source.nom}"

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TextButton(onClick = onRetour) { Text("← Retour") }

        TitreSection(titre, objets.size)
        Text(
            "Appui long pour sélectionner, puis « Déplacer ». " +
                "Seuls les objets rangés directement ici sont concernés.",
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

        if (objets.isEmpty()) {
            Text("Aucun objet ici.", style = MaterialTheme.typography.bodyMedium)
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(objets) { objet ->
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
        // La catégorie d'origine n'est pas proposée
        val choix = aplatirCategories(toutesCategories)
            .filter { it.first.id != source?.id }
        AlertDialog(
            onDismissRequest = { dialogueDeplacer = false },
            title = { Text("Déplacer ${selection.size} objet(s) vers…") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (choix.isEmpty()) {
                        Text("Crée d'abord une autre catégorie.")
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