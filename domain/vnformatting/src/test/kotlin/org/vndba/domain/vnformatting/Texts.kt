package org.vndba.domain.vnformatting

import org.vndba.domain.designsystem.message.UiText
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

private fun idsOf(type: Class<*>): Map<Int, String> = type.fields.associate { it.getInt(null) to it.name }

private val stringNames = idsOf(R.string::class.java)
private val pluralNames = idsOf(R.plurals::class.java)

private val document by lazy {
    DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/values/strings.xml"))
}

private fun Element.elements(tag: String): List<Element> = getElementsByTagName(tag).let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }

private val textsByName: Map<String, String> by lazy {
    document.documentElement.elements("string").associate { it.getAttribute("name") to it.textContent }
}

private val pluralsByName: Map<String, Map<String, String>> by lazy {
    document.documentElement.elements("plurals").associate { plural ->
        plural.getAttribute("name") to plural.elements("item").associate { it.getAttribute("quantity") to it.textContent }
    }
}

private fun String.withArgs(args: List<String>): String = args.foldIndexed(replace("\\u00A0", "\u00A0")) { index, text, arg -> text.replace("%${index + 1}\$s", arg) }

/** What the file of this module writes for a text. */
internal fun UiText.inEnglish(): String =
    when (this) {
        is UiText.Plain -> {
            value
        }

        is UiText.Resource -> {
            textsByName.getValue(stringNames.getValue(id)).withArgs(args)
        }

        is UiText.Plural -> {
            val forms = pluralsByName.getValue(pluralNames.getValue(id))
            forms.getValue(if (quantity == 1) "one" else "other").withArgs(args)
        }

        is UiText.Composed -> {
            textsByName.getValue(stringNames.getValue(id)).withArgs(args.map { it.inEnglish() })
        }
    }
