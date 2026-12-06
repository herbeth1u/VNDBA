// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.vote_button

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.voteButton: com.google.android.material.button.MaterialButton get() = syntheticView(findViewById<com.google.android.material.button.MaterialButton>(R.id.voteButton))
inline val Dialog.voteButton: com.google.android.material.button.MaterialButton get() = syntheticView(findViewById<com.google.android.material.button.MaterialButton>(R.id.voteButton))
inline val Fragment.voteButton: com.google.android.material.button.MaterialButton get() = syntheticView(view?.findViewById<com.google.android.material.button.MaterialButton>(R.id.voteButton))
inline val LayoutContainer.voteButton: com.google.android.material.button.MaterialButton get() = syntheticView(containerView?.findViewById<com.google.android.material.button.MaterialButton>(R.id.voteButton))
