// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.home_activity

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.drawer: androidx.drawerlayout.widget.DrawerLayout get() = syntheticView(findViewById<androidx.drawerlayout.widget.DrawerLayout>(R.id.drawer))
inline val Dialog.drawer: androidx.drawerlayout.widget.DrawerLayout get() = syntheticView(findViewById<androidx.drawerlayout.widget.DrawerLayout>(R.id.drawer))
inline val Fragment.drawer: androidx.drawerlayout.widget.DrawerLayout get() = syntheticView(view?.findViewById<androidx.drawerlayout.widget.DrawerLayout>(R.id.drawer))
inline val LayoutContainer.drawer: androidx.drawerlayout.widget.DrawerLayout get() = syntheticView(containerView?.findViewById<androidx.drawerlayout.widget.DrawerLayout>(R.id.drawer))
inline val Activity.app_bar_main: android.view.View get() = syntheticView(findViewById<android.view.View>(R.id.app_bar_main))
inline val Dialog.app_bar_main: android.view.View get() = syntheticView(findViewById<android.view.View>(R.id.app_bar_main))
inline val Fragment.app_bar_main: android.view.View get() = syntheticView(view?.findViewById<android.view.View>(R.id.app_bar_main))
inline val LayoutContainer.app_bar_main: android.view.View get() = syntheticView(containerView?.findViewById<android.view.View>(R.id.app_bar_main))
inline val Activity.navigationView: com.google.android.material.navigation.NavigationView get() = syntheticView(findViewById<com.google.android.material.navigation.NavigationView>(R.id.navigationView))
inline val Dialog.navigationView: com.google.android.material.navigation.NavigationView get() = syntheticView(findViewById<com.google.android.material.navigation.NavigationView>(R.id.navigationView))
inline val Fragment.navigationView: com.google.android.material.navigation.NavigationView get() = syntheticView(view?.findViewById<com.google.android.material.navigation.NavigationView>(R.id.navigationView))
inline val LayoutContainer.navigationView: com.google.android.material.navigation.NavigationView get() = syntheticView(containerView?.findViewById<com.google.android.material.navigation.NavigationView>(R.id.navigationView))
