package com.sahl.theme

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalizationParityTest {
    @Test fun englishArabicKeysAndPlaceholders() {
        val root = generateSequence(File(System.getProperty("user.dir")).absoluteFile) { it.parentFile }
            .first { File(it, "union-catalog.json").isFile }
        for (module in listOf("app", "sahl-theme")) {
            fun read(locale: String): Map<String, List<String>> {
                val path = File(root, "$module/src/main/res/$locale/strings.xml")
                val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(path).getElementsByTagName("string")
                return (0 until nodes.length).associate { index ->
                    val node = nodes.item(index)
                    node.attributes.getNamedItem("name").nodeValue to
                        Regex("%(?:[0-9]+\\$)?[sdif]").findAll(node.textContent).map { it.value }.sorted().toList()
                }
            }
            assertEquals(module, read("values"), read("values-ar"))
        }
    }
}
