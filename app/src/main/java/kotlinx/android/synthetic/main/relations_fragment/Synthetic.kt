// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.relations_fragment

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.recyclerView: androidx.recyclerview.widget.RecyclerView get() = syntheticView(findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recyclerView))
inline val Dialog.recyclerView: androidx.recyclerview.widget.RecyclerView get() = syntheticView(findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recyclerView))
inline val Fragment.recyclerView: androidx.recyclerview.widget.RecyclerView get() = syntheticView(view?.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recyclerView))
inline val LayoutContainer.recyclerView: androidx.recyclerview.widget.RecyclerView get() = syntheticView(containerView?.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recyclerView))
inline val Activity.backgroundInfo: com.booboot.vndbandroid.util.view.BackgroundInfo get() = syntheticView(findViewById<com.booboot.vndbandroid.util.view.BackgroundInfo>(R.id.backgroundInfo))
inline val Dialog.backgroundInfo: com.booboot.vndbandroid.util.view.BackgroundInfo get() = syntheticView(findViewById<com.booboot.vndbandroid.util.view.BackgroundInfo>(R.id.backgroundInfo))
inline val Fragment.backgroundInfo: com.booboot.vndbandroid.util.view.BackgroundInfo get() = syntheticView(view?.findViewById<com.booboot.vndbandroid.util.view.BackgroundInfo>(R.id.backgroundInfo))
inline val LayoutContainer.backgroundInfo: com.booboot.vndbandroid.util.view.BackgroundInfo get() = syntheticView(containerView?.findViewById<com.booboot.vndbandroid.util.view.BackgroundInfo>(R.id.backgroundInfo))
