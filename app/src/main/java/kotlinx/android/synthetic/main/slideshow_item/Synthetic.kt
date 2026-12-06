// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.slideshow_item

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.imageView: com.github.chrisbanes.photoview.PhotoView get() = syntheticView(findViewById<com.github.chrisbanes.photoview.PhotoView>(R.id.imageView))
inline val Dialog.imageView: com.github.chrisbanes.photoview.PhotoView get() = syntheticView(findViewById<com.github.chrisbanes.photoview.PhotoView>(R.id.imageView))
inline val Fragment.imageView: com.github.chrisbanes.photoview.PhotoView get() = syntheticView(view?.findViewById<com.github.chrisbanes.photoview.PhotoView>(R.id.imageView))
inline val LayoutContainer.imageView: com.github.chrisbanes.photoview.PhotoView get() = syntheticView(containerView?.findViewById<com.github.chrisbanes.photoview.PhotoView>(R.id.imageView))
