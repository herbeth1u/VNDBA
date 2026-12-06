// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.preferences_fragment

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.coordinatorLayout: androidx.coordinatorlayout.widget.CoordinatorLayout get() = syntheticView(findViewById<androidx.coordinatorlayout.widget.CoordinatorLayout>(R.id.coordinatorLayout))
inline val Dialog.coordinatorLayout: androidx.coordinatorlayout.widget.CoordinatorLayout get() = syntheticView(findViewById<androidx.coordinatorlayout.widget.CoordinatorLayout>(R.id.coordinatorLayout))
inline val Fragment.coordinatorLayout: androidx.coordinatorlayout.widget.CoordinatorLayout get() = syntheticView(view?.findViewById<androidx.coordinatorlayout.widget.CoordinatorLayout>(R.id.coordinatorLayout))
inline val LayoutContainer.coordinatorLayout: androidx.coordinatorlayout.widget.CoordinatorLayout get() = syntheticView(containerView?.findViewById<androidx.coordinatorlayout.widget.CoordinatorLayout>(R.id.coordinatorLayout))
inline val Activity.toolbar: androidx.appcompat.widget.Toolbar get() = syntheticView(findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar))
inline val Dialog.toolbar: androidx.appcompat.widget.Toolbar get() = syntheticView(findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar))
inline val Fragment.toolbar: androidx.appcompat.widget.Toolbar get() = syntheticView(view?.findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar))
inline val LayoutContainer.toolbar: androidx.appcompat.widget.Toolbar get() = syntheticView(containerView?.findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar))
