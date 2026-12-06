// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.anime_card

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.cardView: android.widget.LinearLayout get() = syntheticView(findViewById<android.widget.LinearLayout>(R.id.cardView))
inline val Dialog.cardView: android.widget.LinearLayout get() = syntheticView(findViewById<android.widget.LinearLayout>(R.id.cardView))
inline val Fragment.cardView: android.widget.LinearLayout get() = syntheticView(view?.findViewById<android.widget.LinearLayout>(R.id.cardView))
inline val LayoutContainer.cardView: android.widget.LinearLayout get() = syntheticView(containerView?.findViewById<android.widget.LinearLayout>(R.id.cardView))
inline val Activity.image: android.widget.ImageView get() = syntheticView(findViewById<android.widget.ImageView>(R.id.image))
inline val Dialog.image: android.widget.ImageView get() = syntheticView(findViewById<android.widget.ImageView>(R.id.image))
inline val Fragment.image: android.widget.ImageView get() = syntheticView(view?.findViewById<android.widget.ImageView>(R.id.image))
inline val LayoutContainer.image: android.widget.ImageView get() = syntheticView(containerView?.findViewById<android.widget.ImageView>(R.id.image))
inline val Activity.title: android.widget.TextView get() = syntheticView(findViewById<android.widget.TextView>(R.id.title))
inline val Dialog.title: android.widget.TextView get() = syntheticView(findViewById<android.widget.TextView>(R.id.title))
inline val Fragment.title: android.widget.TextView get() = syntheticView(view?.findViewById<android.widget.TextView>(R.id.title))
inline val LayoutContainer.title: android.widget.TextView get() = syntheticView(containerView?.findViewById<android.widget.TextView>(R.id.title))
inline val Activity.subtitle: android.widget.TextView get() = syntheticView(findViewById<android.widget.TextView>(R.id.subtitle))
inline val Dialog.subtitle: android.widget.TextView get() = syntheticView(findViewById<android.widget.TextView>(R.id.subtitle))
inline val Fragment.subtitle: android.widget.TextView get() = syntheticView(view?.findViewById<android.widget.TextView>(R.id.subtitle))
inline val LayoutContainer.subtitle: android.widget.TextView get() = syntheticView(containerView?.findViewById<android.widget.TextView>(R.id.subtitle))
