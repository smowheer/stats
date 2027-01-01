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

    private fun Stats.pin(name: String) = save(name, element(name)!!.copy(pinned = true))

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
    fun `sorts by the last count`() {
        // The same clock time in another time zone is another moment.
        val later = OffsetDateTime.parse("2026-12-31T09:05:00-05:00")
        val counted = stats.countUp("cherry", evening).countUp("cherry", evening).countUp("Box", later)
        assertEquals(listOf("cherry", "Box", "Melon", "Äpfel"), counted.find("", emptyMap(), Sort.LAST).map { it.name })
        val back = counted.countDown("cherry").countDown("cherry")
        assertEquals(listOf("Box", "Melon", "Äpfel", "cherry"), back.find("", emptyMap(), Sort.LAST).map { it.name })
        val pinned = counted.pin("Äpfel").find("", emptyMap(), Sort.LAST).map { it.name }
        assertEquals(listOf("Äpfel", "cherry", "Box", "Melon"), pinned)
    }

    @Test
    fun `every order can be turned around`() {
        val counted = stats.countUp("cherry", evening).countDown("Box")
        fun names(sort: Sort, descending: Boolean) = counted.find("", emptyMap(), sort, descending).map { it.name }
        // cherry 6, Box 8, Äpfel 5, Melon 2
        assertEquals(listOf("Box", "cherry", "Äpfel", "Melon"), names(Sort.COUNT, true))
        assertEquals(listOf("Melon", "Äpfel", "cherry", "Box"), names(Sort.COUNT, false))
        assertEquals(listOf("Äpfel", "Box", "cherry", "Melon"), names(Sort.NAME, false))
        assertEquals(listOf("Melon", "cherry", "Box", "Äpfel"), names(Sort.NAME, true))
        assertEquals(listOf("cherry", "Melon", "Äpfel", "Box"), names(Sort.LAST, true))
        assertEquals(listOf("Melon", "cherry", "Äpfel", "Box"), names(Sort.LAST, false))
        // Equal counts stay alphabetical, and pins stay on top.
        val ties = stats.pin("Box").find("", emptyMap(), Sort.COUNT, false).map { it.name }
        assertEquals(listOf("Box", "Melon", "Äpfel", "cherry"), ties)
    }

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
    fun `pinned elements come first`() {
        val pinned = stats.pin("Melon").pin("cherry")
        fun names(query: String, filters: Filters, sort: Sort) = pinned.find(query, filters, sort).map { it.name }
        assertEquals(listOf("cherry", "Melon", "Box", "Äpfel"), names("", emptyMap(), Sort.COUNT))
        assertEquals(listOf("cherry", "Melon", "Äpfel", "Box"), names("", emptyMap(), Sort.NAME))
        assertEquals(listOf("cherry", "Äpfel"), names("", mapOf("Color" to setOf("red")), Sort.NAME))
        assertEquals(listOf("Äpfel"), names("ä", emptyMap(), Sort.NAME))
    }

    @Test
    fun `search applies on top of the filter`() =
        assertEquals(listOf("cherry"), names("ch", mapOf("Color" to setOf("red"))))

    @Test
    fun `renaming a category and a value updates the elements`() {
        // The two values trade names, which must not mix them up.
        val new = stats.saveCategory("Color", "Colour", listOf("red" to "green", "green" to "red", null to "blue"), null)
        assertEquals(Category("Colour", listOf("green", "red", "blue")), new.categories[0])
        assertEquals(mapOf("Colour" to "green", "Size" to "small"), new.element("cherry")!!.values)
        assertEquals(mapOf("Colour" to "red", "Size" to "big"), new.element("Melon")!!.values)
        assertEquals(listOf(morning), new.element("Melon")!!.times)
        assertEquals(emptyMap<String, String>(), new.element("Box")!!.values)
    }

    @Test
    fun `removing a value or a category keeps elements and counts`() {
        val noRed = stats.saveCategory("Color", "Color", listOf("green" to "green"), null)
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
        assertEquals("stats 4\ncategory\tColor\tred\tgreen\n", text.lines().take(2).joinToString("\n") + "\n")
        assertEquals("element\tcherry\t5\tColor\tred\tSize\tsmall", text.lines()[3])
        assertEquals("element\tMelon\t2\tColor\tgreen\tSize\tbig", text.lines()[4])
        assertEquals("counted\t2026-12-31T09:05+01:00", text.lines()[5])
        assertEquals(stats, Stats.fromText(text))
        assertEquals(Stats(), Stats.fromText(Stats().toText()))
        val pinned = stats.pin("Melon")
        assertEquals("pinned", pinned.toText().lines()[5])
        assertEquals(pinned, Stats.import(pinned.toText()))
    }

    @Test
    fun `other text is refused`() {
        val lines = listOf(
            "element\tA", "element\tA\tmany", "other", "counted\t2026-12-31T09:05+01:00",
            "element\tA\t1\ncounted\ttoday", "element\tA\t0\ncounted\t2026-12-31T09:05+01:00",
        )
        for (text in listOf("", "stats 5\n") + lines.map { "stats 2\n$it\n" }) {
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
    fun `data from older versions still opens`() {
        val old = Stats.fromText("stats 1\ncategory\tColor\tred\nelement\tApple\t12\tColor\tred\n")
        assertEquals(Stats(listOf(Category("Color", listOf("red"))), listOf(Element("Apple", 12, mapOf("Color" to "red")))), old)
        assertEquals(old, Stats.fromText(old.toText()))
        val newer = "stats 2\nelement\tApple\t12\ncounted\t2026-12-31T18:03:10+01:00\n"
        assertEquals(listOf(Element("Apple", 12, times = listOf(evening))), Stats.fromText(newer).elements)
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

    private val nested = Stats(
        listOf(
            Category("AB", listOf("A", "B")),
            Category("Kind", listOf("x", "y"), Parent("AB", "A")),
            Category("Shade", listOf("light", "dark"), Parent("Kind", "x")),
            Category("Form", listOf("round"), Parent("AB", "B")),
        ),
        listOf(
            Element("One", 1, mapOf("AB" to "A", "Kind" to "x", "Shade" to "dark")),
            Element("Two", 2, mapOf("AB" to "B")),
            Element("Three", 3, mapOf("AB" to "A")),
        ),
    )

    @Test
    fun `subcategories can be nested`() {
        fun names(vararg values: Pair<String, String>) = nested.applicable(mapOf(*values)).map { it.name }
        assertEquals(listOf("AB"), names())
        assertEquals(listOf("AB", "Kind"), names("AB" to "A"))
        assertEquals(listOf("AB", "Kind", "Shade"), names("AB" to "A", "Kind" to "x"))
        assertEquals(listOf("AB", "Form"), names("AB" to "B", "Kind" to "x"))
        // Nothing can belong to itself or to something below it.
        assertEquals(listOf(Parent("AB", "A"), Parent("AB", "B"), Parent("Form", "round")), nested.possibleParents("Kind"))
        assertEquals(emptyList<Parent>(), nested.possibleParents("AB"))
        val moved = nested.save("One", nested.element("One")!!.let { it.copy(values = it.values + ("AB" to "B")) })
        assertEquals(mapOf("AB" to "B"), moved.element("One")!!.values)
        assertEquals(nested, Stats.import(nested.toText()))
        assertEquals("subcategory\tAB\tA\tKind\tx\ty", nested.toText().lines()[2])
    }

    @Test
    fun `renaming keeps subcategories`() {
        val new = nested.saveCategory("AB", "Group", listOf("B" to "B", "A" to "Alpha"), null)
        assertEquals(listOf("Group", "Form", "Kind", "Shade"), new.categories.map { it.name })
        assertEquals(Parent("Group", "Alpha"), new.category("Kind")!!.parent)
        assertEquals(mapOf("Group" to "Alpha", "Kind" to "x", "Shade" to "dark"), new.element("One")!!.values)
        assertEquals(0, new.elementsWithLosses(nested))
    }

    @Test
    fun `reordering categories keeps subcategories with their value`() {
        val more = nested.saveCategory(null, "Look", listOf(null to "l"), Parent("AB", "A"))
            .saveCategory(null, "Size", listOf(null to "s"), null)
        assertEquals(listOf("AB", "Kind", "Shade", "Look", "Form", "Size"), more.categories.map { it.name })
        val new = more.reorderCategories(listOf("Size", "Form", "Look", "Shade", "Kind", "AB"))
        // Kind and Look belong to A, which is before B, the value of Form.
        assertEquals(listOf("Size", "AB", "Look", "Kind", "Shade", "Form"), new.categories.map { it.name })
        assertEquals(more.categories.toSet(), new.categories.toSet())
        assertEquals(more.elements, new.elements)
    }

    @Test
    fun `moving a category to another value drops what no longer applies`() {
        val new = nested.saveCategory("Kind", "Kind", listOf("x" to "x", "y" to "y"), Parent("AB", "B"))
        assertEquals(mapOf("AB" to "A"), new.element("One")!!.values)
        assertEquals(1, new.elementsWithLosses(nested))
    }

    @Test
    fun `not set in a subcategory finds only elements it applies to`() {
        assertEquals(listOf("Three"), nested.find("", mapOf("Kind" to setOf(null)), Sort.NAME).map { it.name })
        assertEquals(listOf("Two"), nested.find("", mapOf("Form" to setOf(null)), Sort.NAME).map { it.name })
    }

    @Test
    fun `import refuses values of a subcategory that does not apply`() {
        val start = "stats 3\ncategory\tAB\tA\tB\nsubcategory\tAB\tA\tKind\tx\n"
        for (line in listOf("element\tOne\t0\tAB\tB\tKind\tx", "element\tOne\t0\tKind\tx", "subcategory\tAB\tC\tForm\tx")) {
            assertEquals(line, 4, assertThrows(FormatException::class.java) { Stats.import(start + line) }.line)
        }
    }

    @Test
    fun `a list is read with any separator`() {
        fun read(text: String, separator: String) =
            readBatch(text, separator, Stats()).map { line -> line.element?.let { it.name to it.count } ?: line.problem }
        val both = listOf("name one" to 12L, "name2" to 2L)
        assertEquals(both, read("name one | 12\r\n\r\n name2|2 \n", "|"))
        assertEquals(both, read("name one | 12\nname2 | 2", " | "))
        assertEquals(both, read("name one 12\nname2   2", " "))
        assertEquals(both, read("name one\t12\nname2\t2", "\\t"))
        assertEquals(both, read("name one\t12\nname2\t2", "\t"))
        assertEquals(both, read("name one => 12\nname2 => 2", "=>"))
        assertEquals(listOf("a-b" to 3L), read("a-b - 3", "-"))
        assertEquals(
            listOf(Problem.NO_NAME, Problem.NO_COUNT, Problem.NO_COUNT, Problem.NO_COUNT, "a" to 0L, Problem.EXISTS),
            read("| 1\na | many\na | -1\na | 1.5\na | 0\nA | 5", "|"),
        )
    }

    @Test
    fun `a line with only a name counts 0`() {
        fun read(text: String, separator: String) =
            readBatch(text, separator, Stats()).map { Triple(it.element?.name, it.element?.count, it.hasCount) }
        val names = listOf(Triple("name one", 0L, false), Triple("name2", 5L, true))
        assertEquals(names, read("name one\nname2 | 5", "|"))
        assertEquals(names, read("name one |\nname2 | 5", "|"))
        assertEquals(names, read("name one\nname2 5", " "))
        assertEquals(names, read("name one\nname2\t5", "\\t"))
        assertEquals(names.take(1), read("name one", ""))
        // A count that can't be read is not taken for a part of the name.
        assertEquals(Problem.NO_COUNT, readBatch("name 1.5", " ", Stats()).single().problem)
    }

    @Test
    fun `values are shown without the name of their category`() {
        fun short(name: String, vararg values: String) = Category(name, values.toList()).shortValues.values.toList()
        assertEquals(listOf("small", "middle", "large"), short("A", "small A", "middle a", "A large"))
        assertEquals(listOf("Apple", "A", "dark red"), short("A", "Apple", "A", "dark A red"))
        assertEquals(listOf("small A", "small"), short("A", "small A", "small"))
    }

    @Test
    fun `the list of collections is readable text`() {
        val list = CollectionList(listOf(StatsCollection("stats.txt", "Books"), StatsCollection("stats-2.txt", "Birds")), "stats-2.txt")
        val text = "collections 1\ncollection\tstats.txt\tBooks\ncollection\tstats-2.txt\tBirds\ndefault\n"
        assertEquals(text, list.toText())
        assertEquals(list, CollectionList.fromText(text))
        for (wrong in listOf("", "collections 1\n", "collections 1\ndefault\n", text.replace("-2.txt", "/../x"), text + "default\n")) {
            assertThrows(FormatException::class.java) { CollectionList.fromText(wrong) }
        }
    }

    @Test
    fun `import adds and never changes what is there`() {
        val here = Stats(
            listOf(Category("Color", listOf("red", "green"))),
            listOf(Element("Apple", 5, mapOf("Color" to "red"), listOf(morning), pinned = true), Element("Box", 0)),
        )
        val file = Stats(
            listOf(Category("Color", listOf("green"))),
            listOf(Element("apple", 90, mapOf("Color" to "green")), Element("Plum", 3, mapOf("Color" to "green"), listOf(evening))),
        )
        val merged = here.add(file)
        assertEquals(here.elements + file.elements[1], merged.elements)
        assertEquals(here.categories, merged.categories)
        assertEquals(merged, merged.add(file))
        assertEquals(here, here.add(Stats()))
        assertEquals(file, Stats().add(file))
    }

    @Test
    fun `import adds missing categories and values`() {
        val here = Stats(listOf(Category("Color", listOf("red", "green")), Category("Size", listOf("big"))))
        val file = Stats(
            listOf(
                Category("color", listOf("blue", "Red")),
                Category("Shade", listOf("dark"), Parent("color", "Red")),
                Category("Depth", listOf("deep"), Parent("Shade", "dark")),
            ),
            listOf(Element("Plum", 3, mapOf("color" to "Red", "Shade" to "dark", "Depth" to "deep"))),
        )
        val merged = here.add(file)
        assertEquals(
            listOf(
                Category("Color", listOf("red", "green", "blue")),
                Category("Shade", listOf("dark"), Parent("Color", "red")),
                Category("Depth", listOf("deep"), Parent("Shade", "dark")),
                Category("Size", listOf("big")),
            ),
            merged.categories,
        )
        assertEquals(mapOf("Color" to "red", "Shade" to "dark", "Depth" to "deep"), merged.elements.single().values)
        // What was merged can be read again.
        assertEquals(merged, Stats.import(merged.toText()))

        // A category that applies to something else here stays like that.
        val other = Stats(listOf(Category("Color", listOf("red", "green")), Category("Shade", listOf("light"), Parent("Color", "green"))))
        val kept = other.add(file)
        assertEquals(Parent("Color", "green"), kept.category("Shade")!!.parent)
        assertEquals(mapOf("Color" to "red"), kept.elements.single().values)
    }
}
