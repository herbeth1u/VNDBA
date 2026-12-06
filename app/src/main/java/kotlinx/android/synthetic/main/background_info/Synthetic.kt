// Fichier GÉNÉRÉ : remplaçant local des "synthetics" Kotlin (kotlinx.android.synthetic), dont le plugin
// kotlin-android-extensions n'existe plus depuis Kotlin 1.8. Permet de garder les imports existants.
@file:Suppress("unused", "NOTHING_TO_INLINE")

package kotlinx.android.synthetic.main.background_info

import com.booboot.vndbandroid.R
import kotlinx.android.synthetic.syntheticView

import android.app.Activity
import android.app.Dialog
import androidx.fragment.app.Fragment
import kotlinx.android.extensions.LayoutContainer

inline val Activity.root: android.widget.LinearLayout get() = syntheticView(findViewById<android.widget.LinearLayout>(R.id.root))
inline val Dialog.root: android.widget.LinearLayout get() = syntheticView(findViewById<android.widget.LinearLayout>(R.id.root))
inline val Fragment.root: android.widget.LinearLayout get() = syntheticView(view?.findViewById<android.widget.LinearLayout>(R.id.root))
inline val LayoutContainer.root: android.widget.LinearLayout get() = syntheticView(containerView?.findViewById<android.widget.LinearLayout>(R.id.root))
inline val Activity.animationView: com.airbnb.lottie.LottieAnimationView get() = syntheticView(findViewById<com.airbnb.lottie.LottieAnimationView>(R.id.animationView))
inline val Dialog.animationView: com.airbnb.lottie.LottieAnimationView get() = syntheticView(findViewById<com.airbnb.lottie.LottieAnimationView>(R.id.animationView))
inline val Fragment.animationView: com.airbnb.lottie.LottieAnimationView get() = syntheticView(view?.findViewById<com.airbnb.lottie.LottieAnimationView>(R.id.animationView))
inline val LayoutContainer.animationView: com.airbnb.lottie.LottieAnimationView get() = syntheticView(containerView?.findViewById<com.airbnb.lottie.LottieAnimationView>(R.id.animationView))
inline val Activity.text: androidx.appcompat.widget.AppCompatTextView get() = syntheticView(findViewById<androidx.appcompat.widget.AppCompatTextView>(R.id.text))
inline val Dialog.text: androidx.appcompat.widget.AppCompatTextView get() = syntheticView(findViewById<androidx.appcompat.widget.AppCompatTextView>(R.id.text))
inline val Fragment.text: androidx.appcompat.widget.AppCompatTextView get() = syntheticView(view?.findViewById<androidx.appcompat.widget.AppCompatTextView>(R.id.text))
inline val LayoutContainer.text: androidx.appcompat.widget.AppCompatTextView get() = syntheticView(containerView?.findViewById<androidx.appcompat.widget.AppCompatTextView>(R.id.text))
inline val Activity.button: com.google.android.material.button.MaterialButton get() = syntheticView(findViewById<com.google.android.material.button.MaterialButton>(R.id.button))
inline val Dialog.button: com.google.android.material.button.MaterialButton get() = syntheticView(findViewById<com.google.android.material.button.MaterialButton>(R.id.button))
inline val Fragment.button: com.google.android.material.button.MaterialButton get() = syntheticView(view?.findViewById<com.google.android.material.button.MaterialButton>(R.id.button))
inline val LayoutContainer.button: com.google.android.material.button.MaterialButton get() = syntheticView(containerView?.findViewById<com.google.android.material.button.MaterialButton>(R.id.button))
