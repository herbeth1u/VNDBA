// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.platform_tag

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.tagText: androidx.appcompat.widget.AppCompatTextView get() = syntheticView(findViewById<androidx.appcompat.widget.AppCompatTextView>(R.id.tagText))
inline val Dialog.tagText: androidx.appcompat.widget.AppCompatTextView get() = syntheticView(findViewById<androidx.appcompat.widget.AppCompatTextView>(R.id.tagText))
inline val Fragment.tagText: androidx.appcompat.widget.AppCompatTextView get() = syntheticView(view?.findViewById<androidx.appcompat.widget.AppCompatTextView>(R.id.tagText))
inline val LayoutContainer.tagText: androidx.appcompat.widget.AppCompatTextView get() = syntheticView(containerView?.findViewById<androidx.appcompat.widget.AppCompatTextView>(R.id.tagText))
