// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.collapsing_tab

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.tabLayout: com.google.android.material.tabs.TabLayout get() = syntheticView(findViewById<com.google.android.material.tabs.TabLayout>(R.id.tabLayout))
inline val Dialog.tabLayout: com.google.android.material.tabs.TabLayout get() = syntheticView(findViewById<com.google.android.material.tabs.TabLayout>(R.id.tabLayout))
inline val Fragment.tabLayout: com.google.android.material.tabs.TabLayout get() = syntheticView(view?.findViewById<com.google.android.material.tabs.TabLayout>(R.id.tabLayout))
inline val LayoutContainer.tabLayout: com.google.android.material.tabs.TabLayout get() = syntheticView(containerView?.findViewById<com.google.android.material.tabs.TabLayout>(R.id.tabLayout))
