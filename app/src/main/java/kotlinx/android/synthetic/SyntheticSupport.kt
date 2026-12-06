// Fichier de support du remplaçant local des "synthetics" Kotlin (voir les dossiers main/<layout>).
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic

import android.view.View

/**
 * Reproduit le comportement des synthetics d'origine : si la vue n'existe pas (encore), `null` est renvoyé
 * sans exception, et ne plante que si l'appelant le déréférence (comme un type plateforme Java).
 */
@Suppress("UNCHECKED_CAST")
inline fun <T> syntheticView(view: View?): T = view as T
