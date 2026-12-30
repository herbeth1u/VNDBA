package org.vndba.domain.vnformatting

import org.vndba.domain.designsystem.message.UiText
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

private val namesById: Map<Int, String> = R.string::class.java.fields.associate { it.getInt(null) to it.name }

private val textsByName: Map<String, String> by lazy {
    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/values/strings.xml"))
    val strings = document.getElementsByTagName("string")
    (0 until strings.length).map { strings.item(it) as Element }.associate { it.getAttribute("name") to it.textContent }
}

/** What the file of this module writes for a text without an argument. */
internal fun UiText.inEnglish(): String =
    when (this) {
        is UiText.Plain -> value
        is UiText.Resource -> textsByName.getValue(namesById.getValue(id)).replace("\\u00A0", "\u00A0")
        else -> error("Not a text of this module: $this")
    }
