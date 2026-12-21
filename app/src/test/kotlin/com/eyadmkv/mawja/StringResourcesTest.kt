package com.eyadmkv.mawja

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Every user-facing string the app can draw, checked against its English twin.
 *
 * The strings live in each module's own resources, so there is no single catalogue to look at and a
 * missing translation is invisible until an English build shows Arabic. This walks the modules and
 * fails the build instead: a name in the Arabic set with no English one, an English value that is
 * still Arabic, a placeholder that drifted, a plural missing its quantities, and a string the code
 * asks for that no module defines.
 */
class StringResourcesTest {

    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").isFile }

    private val modules: Map<String, ModuleResources> by lazy {
        root.walkTopDown()
            .onEnter { it.name != "build" && it.name != ".git" }
            .filter { it.isDirectory && it.path.endsWith("src/main/res/values") }
            .associate { values ->
                val module = values.parentFile.parentFile.parentFile.parentFile
                module.relativeTo(root).path to ModuleResources(
                    arabic = parse(File(values, "strings.xml")),
                    english = parse(File(values.parentFile, "values-en/strings.xml")),
                )
            }
    }

    @Test
    fun `every module with strings has an English set`() {
        val missing = modules.filterValues { it.english.isEmpty }.keys
        assertTrue("modules with no values-en/strings.xml: $missing", missing.isEmpty())
    }

    @Test
    fun `every Arabic string has an English one, and the other way round`() {
        val problems = mutableListOf<String>()
        modules.forEach { (module, resources) ->
            (resources.arabic.strings.keys - resources.english.strings.keys)
                .forEach { problems += "$module: no English for $it" }
            (resources.english.strings.keys - resources.arabic.strings.keys)
                .forEach { problems += "$module: English has $it, the Arabic does not" }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `no English string is left in Arabic`() {
        val problems = modules.flatMap { (module, resources) ->
            (resources.english.strings + resources.english.plurals.flatMap { (name, quantities) ->
                quantities.map { (quantity, value) -> "$name/$quantity" to value }
            })
                .filterValues { value -> value.any { it in ARABIC_RANGE } }
                .map { (name, value) -> "$module: $name is still Arabic: $value" }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `a translation keeps the placeholders of the string it translates`() {
        val problems = mutableListOf<String>()
        modules.forEach { (module, resources) ->
            resources.arabic.strings.forEach { (name, arabic) ->
                val english = resources.english.strings[name] ?: return@forEach
                check(module, name, arabic, english, problems)
            }
            resources.arabic.plurals.forEach { (name, quantities) ->
                val translated = resources.english.plurals[name] ?: return@forEach
                quantities.forEach { (quantity, arabic) ->
                    val english = translated[quantity] ?: return@forEach
                    check(module, "$name/$quantity", arabic, english, problems)
                }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `every count is a plural in both languages`() {
        val problems = mutableListOf<String>()
        modules.forEach { (module, resources) ->
            (resources.arabic.plurals.keys - resources.english.plurals.keys)
                .forEach { problems += "$module: no English plural for $it" }
            (resources.english.plurals.keys - resources.arabic.plurals.keys)
                .forEach { problems += "$module: English plural $it has no Arabic plural" }
            listOf("Arabic" to resources.arabic, "English" to resources.english).forEach { (language, set) ->
                set.plurals.forEach { (name, quantities) ->
                    if ("one" !in quantities || "other" !in quantities) {
                        problems += "$module: $name needs at least one and other in $language"
                    }
                }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `every string the code asks for exists somewhere`() {
        val defined = modules.values.flatMap { it.arabic.strings.keys + it.arabic.plurals.keys }.toSet()
        val used = mutableSetOf<String>()
        root.walkTopDown()
            .onEnter { it.name != "build" && it.name != ".git" }
            .filter { it.isFile && it.path.contains("/src/main/") && it.name.endsWith(".kt") }
            .forEach { file ->
                REFERENCE.findAll(file.readText()).forEach { used += it.groupValues[1] }
            }
        val missing = used - defined
        assertTrue("strings the code references but no module defines: $missing", missing.isEmpty())
    }

    @Test
    fun `the two languages carry the same number of strings`() {
        val arabicTotal = modules.values.sumOf { it.arabic.strings.size + it.arabic.plurals.size }
        val englishTotal = modules.values.sumOf { it.english.strings.size + it.english.plurals.size }
        assertEquals(arabicTotal, englishTotal)
    }

    private fun check(module: String, name: String, arabic: String, english: String, problems: MutableList<String>) {
        val expected = PLACEHOLDER.findAll(arabic).map { it.value }.toList()
        val actual = PLACEHOLDER.findAll(english).map { it.value }.toList()
        if (expected != actual) problems += "$module: $name has $expected in Arabic and $actual in English"
    }

    private fun parse(file: File): ResourceSet {
        if (!file.isFile) return ResourceSet()
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val strings = linkedMapOf<String, String>()
        val plurals = linkedMapOf<String, Map<String, String>>()
        val nodes = document.documentElement.childNodes
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as? Element ?: continue
            when (element.tagName) {
                "string" -> strings[element.getAttribute("name")] = element.textContent
                "plurals" -> {
                    val items = element.getElementsByTagName("item")
                    val quantities = linkedMapOf<String, String>()
                    for (item in 0 until items.length) {
                        val entry = items.item(item) as Element
                        quantities[entry.getAttribute("quantity")] = entry.textContent
                    }
                    plurals[element.getAttribute("name")] = quantities
                }
            }
        }
        return ResourceSet(strings, plurals)
    }

    private data class ResourceSet(
        val strings: Map<String, String> = emptyMap(),
        val plurals: Map<String, Map<String, String>> = emptyMap(),
    ) {
        val isEmpty: Boolean get() = strings.isEmpty() && plurals.isEmpty()
    }

    private data class ModuleResources(val arabic: ResourceSet, val english: ResourceSet)

    private companion object {
        val ARABIC_RANGE = '\u0600'..'\u06FF'
        val PLACEHOLDER = Regex("""%\d+\$[sd]""")
        val REFERENCE = Regex("""R\.(?:string|plurals)\.([a-zA-Z0-9_]+)""")
    }
}
