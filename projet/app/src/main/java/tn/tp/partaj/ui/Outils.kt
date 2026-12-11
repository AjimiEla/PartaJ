package tn.tp.partaj.ui

import android.view.View
import android.widget.ArrayAdapter
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.textfield.MaterialAutoCompleteTextView

/**
 * L'application s'affiche sous la barre d'état (mode bord à bord d'Android récent) :
 * on ajoute à la vue racine des marges égales aux barres système et au clavier.
 */
fun View.appliquerMarges() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { vue, insets ->
        val barres = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
        )
        vue.setPadding(barres.left, barres.top, barres.right, barres.bottom)
        insets
    }
}

/**
 * Configure une liste déroulante (menu exposé) : affiche [elements], sélectionne
 * [indexSelectionne] et appelle [surChoix] seulement quand l'utilisateur choisit.
 */
fun MaterialAutoCompleteTextView.configurer(
    elements: List<String>,
    indexSelectionne: Int,
    surChoix: (Int) -> Unit
) {
    setAdapter(ArrayAdapter(context, android.R.layout.simple_list_item_1, elements))
    setText(elements.getOrElse(indexSelectionne) { "" }, false)
    setOnItemClickListener { _, _, position, _ -> surChoix(position) }
}
