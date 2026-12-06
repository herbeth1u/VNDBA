// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.progress_bar

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.progressBar: android.widget.ProgressBar get() = syntheticView(findViewById<android.widget.ProgressBar>(R.id.progressBar))
inline val Dialog.progressBar: android.widget.ProgressBar get() = syntheticView(findViewById<android.widget.ProgressBar>(R.id.progressBar))
inline val Fragment.progressBar: android.widget.ProgressBar get() = syntheticView(view?.findViewById<android.widget.ProgressBar>(R.id.progressBar))
inline val LayoutContainer.progressBar: android.widget.ProgressBar get() = syntheticView(containerView?.findViewById<android.widget.ProgressBar>(R.id.progressBar))
