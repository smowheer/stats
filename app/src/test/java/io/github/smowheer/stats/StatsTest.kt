package io.github.smowheer.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class StatsTest {
    private val stats = Stats(
        listOf(Category("Color", listOf("red", "green")), Category("Size", listOf("small", "big"))),
        listOf(
            Element("cherry", 5, mapOf("Color" to "red", "Size" to "small")),
            Element("Melon", 2, mapOf("Color" to "green", "Size" to "big")),
            Element("Äpfel", 5, mapOf("Color" to "red")),
            Element("Box", 9),
        ),
    )

    private fun names(query: String = "", filters: Filters = emptyMap(), sort: Sort = Sort.NAME) =
        stats.find(query, filters, sort).map { it.name }

    @Test
    fun `search ignores case and accents`() {
        assertEquals(listOf("Äpfel"), names("APF"))
        assertEquals(listOf("cherry"), names("Err"))
        assertEquals(emptyList<String>(), names("xyz"))
    }

    @Test
    fun `sorts by count and then by name`() =
        assertEquals(listOf("Box", "Äpfel", "cherry", "Melon"), names(sort = Sort.COUNT))

    @Test
    fun `sorts by name regardless of case`() =
        assertEquals(listOf("Äpfel", "Box", "cherry", "Melon"), names())

    @Test
    fun `filter matches any value within a category and all categories`() {
        assertEquals(listOf("Äpfel", "cherry", "Melon"), names(filters = mapOf("Color" to setOf("red", "green"))))
        assertEquals(
            listOf("cherry"),
            names(filters = mapOf("Color" to setOf("red", "green"), "Size" to setOf("small"))),
        )
    }

    @Test
    fun `filter finds elements without a value`() {
        assertEquals(listOf("Äpfel", "Box"), names(filters = mapOf("Size" to setOf(null))))
        assertEquals(listOf("Äpfel", "Box", "Melon"), names(filters = mapOf("Size" to setOf(null, "big"))))
    }

    @Test
    fun `search applies on top of the filter`() =
        assertEquals(listOf("cherry"), names("ch", mapOf("Color" to setOf("red"))))

    @Test
    fun `renaming a category and a value updates the elements`() {
        // The two values trade names, which must not mix them up.
        val new = stats.saveCategory("Color", "Colour", listOf("red" to "green", "green" to "red", null to "blue"))
        assertEquals(Category("Colour", listOf("green", "red", "blue")), new.categories[0])
        assertEquals(mapOf("Colour" to "green", "Size" to "small"), new.element("cherry")!!.values)
        assertEquals(mapOf("Colour" to "red", "Size" to "big"), new.element("Melon")!!.values)
        assertEquals(emptyMap<String, String>(), new.element("Box")!!.values)
    }

    @Test
    fun `removing a value or a category keeps elements and counts`() {
        val noRed = stats.saveCategory("Color", "Color", listOf("green" to "green"))
        assertEquals(Element("cherry", 5, mapOf("Size" to "small")), noRed.element("cherry"))
        assertEquals("green", noRed.element("Melon")!!.values["Color"])
        val noColor = stats.deleteCategory("Color")
        assertEquals(listOf("Size"), noColor.categories.map { it.name })
        assertEquals(Element("Melon", 2, mapOf("Size" to "big")), noColor.element("Melon"))
        assertEquals(4, noColor.elements.size)
    }

    @Test
    fun `the file is readable text`() {
        val text = stats.toText()
        assertEquals("stats 1\ncategory\tColor\tred\tgreen\n", text.lines().take(2).joinToString("\n") + "\n")
        assertEquals("element\tcherry\t5\tColor\tred\tSize\tsmall", text.lines()[3])
        assertEquals(stats, Stats.fromText(text))
        assertEquals(Stats(), Stats.fromText(Stats().toText()))
    }

    @Test
    fun `other text is refused`() {
        for (text in listOf("", "stats 2\n", "stats 1\nelement\tA\n", "stats 1\nelement\tA\tmany\n", "stats 1\nother\n")) {
            assertThrows(IllegalArgumentException::class.java) { Stats.fromText(text) }
        }
    }

    @Test
    fun `names never contain tabs or line breaks`() {
        assertEquals("a b c", clean(" a\tb\n c "))
        assertEquals(listOf("a", "c", "f g"), splitValues("a, c,,f\tg, A"))
    }
}
