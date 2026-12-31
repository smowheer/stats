package io.github.smowheer.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.OffsetDateTime

class StatsTest {
    private val morning = OffsetDateTime.parse("2026-12-31T09:05:00+01:00")
    private val evening = OffsetDateTime.parse("2026-12-31T18:03:10+01:00")
    private val stats = Stats(
        listOf(Category("Color", listOf("red", "green")), Category("Size", listOf("small", "big"))),
        listOf(
            Element("cherry", 5, mapOf("Color" to "red", "Size" to "small")),
            Element("Melon", 2, mapOf("Color" to "green", "Size" to "big"), listOf(morning)),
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
        assertEquals(listOf(morning), new.element("Melon")!!.times)
        assertEquals(emptyMap<String, String>(), new.element("Box")!!.values)
    }

    @Test
    fun `removing a value or a category keeps elements and counts`() {
        val noRed = stats.saveCategory("Color", "Color", listOf("green" to "green"))
        assertEquals(Element("cherry", 5, mapOf("Size" to "small")), noRed.element("cherry"))
        assertEquals("green", noRed.element("Melon")!!.values["Color"])
        val noColor = stats.deleteCategory("Color")
        assertEquals(listOf("Size"), noColor.categories.map { it.name })
        assertEquals(Element("Melon", 2, mapOf("Size" to "big"), listOf(morning)), noColor.element("Melon"))
        assertEquals(4, noColor.elements.size)
    }

    @Test
    fun `the file is readable text`() {
        val text = stats.toText()
        assertEquals("stats 2\ncategory\tColor\tred\tgreen\n", text.lines().take(2).joinToString("\n") + "\n")
        assertEquals("element\tcherry\t5\tColor\tred\tSize\tsmall", text.lines()[3])
        assertEquals("element\tMelon\t2\tColor\tgreen\tSize\tbig", text.lines()[4])
        assertEquals("counted\t2026-12-31T09:05+01:00", text.lines()[5])
        assertEquals(stats, Stats.fromText(text))
        assertEquals(Stats(), Stats.fromText(Stats().toText()))
    }

    @Test
    fun `other text is refused`() {
        val lines = listOf(
            "element\tA", "element\tA\tmany", "other", "counted\t2026-12-31T09:05+01:00",
            "element\tA\t1\ncounted\ttoday", "element\tA\t0\ncounted\t2026-12-31T09:05+01:00",
        )
        for (text in listOf("", "stats 3\n") + lines.map { "stats 2\n$it\n" }) {
            assertThrows(FormatException::class.java) { Stats.fromText(text) }
        }
    }

    @Test
    fun `counting down removes the latest time`() {
        val up = stats.countUp("Melon", evening)
        assertEquals(3L, up.element("Melon")!!.count)
        assertEquals(listOf(morning, evening), up.element("Melon")!!.times)
        assertEquals(stats, up.countDown("Melon"))
        val typedRest = stats.countDown("Melon")
        assertEquals(1L, typedRest.element("Melon")!!.count)
        assertEquals(emptyList<OffsetDateTime>(), typedRest.element("Melon")!!.times)
    }

    @Test
    fun `data from version 0_1 still opens`() {
        val old = Stats.fromText("stats 1\ncategory\tColor\tred\nelement\tApple\t12\tColor\tred\n")
        assertEquals(Stats(listOf(Category("Color", listOf("red"))), listOf(Element("Apple", 12, mapOf("Color" to "red")))), old)
        assertEquals(old, Stats.fromText(old.toText()))
    }

    @Test
    fun `names never contain tabs or line breaks`() {
        assertEquals("a b c", clean(" a\tb\n c "))
        assertEquals(listOf("a", "c", "f g"), splitValues("a, c,,f\tg, A"))
    }

    @Test
    fun `import accepts text written by hand`() {
        val text = "\uFEFFstats 2\r\ncategory\tColor\tred\r\n\r\nelement\tApple\t2\tColor\tred\r\n" +
            "counted\t2026-12-31T18:03:10+01:00\r\nelement\tPlum\t0"
        assertEquals(
            Stats(
                listOf(Category("Color", listOf("red"))),
                listOf(Element("Apple", 2, mapOf("Color" to "red"), listOf(evening)), Element("Plum")),
            ),
            Stats.import(text),
        )
        assertEquals(stats, Stats.import(stats.toText()))
    }

    @Test
    fun `import names the first wrong line`() {
        val start = "stats 2\ncategory\tColor\tred\nelement\tApple\t2\tColor\tred\n"
        fun wrongLine(text: String) = assertThrows(FormatException::class.java) { Stats.import(text) }.line
        assertEquals(1, wrongLine("just a text"))
        for (line in listOf(
            "element\tapple\t1", "element\tPlum\t1\tColor\tblue", "element\tPlum\t1\tSize\tbig", "element\t\t1",
            "element\tPlum\t-1", "element Plum 1", "category\tcolor\tx", "category\tSize\ta\tA", "category\tSize\ta,b",
        )) {
            assertEquals(line, 4, wrongLine("$start$line\nother"))
        }
    }
}
