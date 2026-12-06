// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.app_bar_main

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.navHost: android.view.View get() = syntheticView(findViewById<android.view.View>(R.id.navHost))
inline val Dialog.navHost: android.view.View get() = syntheticView(findViewById<android.view.View>(R.id.navHost))
inline val Fragment.navHost: android.view.View get() = syntheticView(view?.findViewById<android.view.View>(R.id.navHost))
inline val LayoutContainer.navHost: android.view.View get() = syntheticView(containerView?.findViewById<android.view.View>(R.id.navHost))
