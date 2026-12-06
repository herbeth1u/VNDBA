// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.filter_checkbox

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.filterCheckbox: androidx.appcompat.widget.SwitchCompat get() = syntheticView(findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.filterCheckbox))
inline val Dialog.filterCheckbox: androidx.appcompat.widget.SwitchCompat get() = syntheticView(findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.filterCheckbox))
inline val Fragment.filterCheckbox: androidx.appcompat.widget.SwitchCompat get() = syntheticView(view?.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.filterCheckbox))
inline val LayoutContainer.filterCheckbox: androidx.appcompat.widget.SwitchCompat get() = syntheticView(containerView?.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.filterCheckbox))
