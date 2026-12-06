// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.language_tag

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.chip: com.google.android.material.chip.Chip get() = syntheticView(findViewById<com.google.android.material.chip.Chip>(R.id.chip))
inline val Dialog.chip: com.google.android.material.chip.Chip get() = syntheticView(findViewById<com.google.android.material.chip.Chip>(R.id.chip))
inline val Fragment.chip: com.google.android.material.chip.Chip get() = syntheticView(view?.findViewById<com.google.android.material.chip.Chip>(R.id.chip))
inline val LayoutContainer.chip: com.google.android.material.chip.Chip get() = syntheticView(containerView?.findViewById<com.google.android.material.chip.Chip>(R.id.chip))
