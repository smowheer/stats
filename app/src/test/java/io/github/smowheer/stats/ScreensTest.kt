package io.github.smowheer.stats

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Insets
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.MotionEvent
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.ToggleButton
import android.window.OnBackInvokedCallback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlertDialog
import org.robolectric.shadows.ShadowPopupMenu
import org.robolectric.shadows.ShadowToast
import java.io.File
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 35], qualifiers = "w400dp-h800dp")
class ScreensTest {
    private val app = RuntimeEnvironment.getApplication()
    private val noon = OffsetDateTime.parse("2026-12-30T12:00:00Z")
    private val fruit = Stats(
        listOf(Category("Color", listOf("red", "green")), Category("Size", listOf("small", "big"))),
        listOf(
            Element("Cherry", 5, values("Color" to "red", "Size" to "small"), listOf(noon)),
            Element("Melon", 4, values("Color" to "green", "Size" to "big")),
            Element("Box", 0),
        ),
    )

    /** What a newly opened app would read. */
    private val saved get() = Store(app).stats

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private inline fun <reified T : Activity> open(intent: Intent = Intent(app, T::class.java)): T =
        Robolectric.buildActivity(T::class.java, intent).setup().visible().get().also { idle() }

    private fun main(stats: Stats = fruit): MainActivity {
        Store(app).stats = stats
        return open()
    }

    private fun Activity.tap(id: Int) {
        assertTrue(findViewById<View>(id).performClick())
        idle()
    }

    private fun Activity.type(id: Int, text: String) {
        findViewById<EditText>(id).setText(text)
        idle()
    }

    private fun Activity.text(id: Int) = findViewById<TextView>(id).text.toString()

    private fun MainActivity.row(at: Int): View {
        val list = findViewById<ListView>(R.id.elements)
        return list.adapter.getView(at, null, list)
    }

    private fun MainActivity.names(): List<String> = List(findViewById<ListView>(R.id.elements).adapter.count) {
        row(it).findViewById<TextView>(R.id.element_name).text.toString()
    }

    /** What opened the latest screen. */
    private var screenIntent: Intent? = null

    /** The screen that [this] has just opened. */
    private inline fun <reified T : Activity> Activity.next(): T {
        val intent = shadowOf(this).nextStartedActivity
        assertEquals(T::class.java.name, intent.component!!.className)
        screenIntent = intent
        return open(intent)
    }

    private fun views(view: View): List<View> =
        listOf(view) + if (view is ViewGroup) (0 until view.childCount).flatMap { views(view.getChildAt(it)) } else emptyList()

    private fun chips(root: View) = views(root).filterIsInstance<ToggleButton>()

    private fun tapChip(root: View, text: String) {
        chips(root).first { it.text == text }.performClick()
        idle()
    }

    private fun Activity.selected() = chips(window.decorView).filter { it.isChecked }.map { it.text.toString() }

    private fun dialog() = ShadowAlertDialog.getLatestDialog() as AlertDialog

    private fun press(button: Int) {
        dialog().getButton(button).performClick()
        idle()
    }

    @Test
    fun `typing narrows the list`() {
        val main = main()
        assertTrue(main.findViewById<View>(R.id.search).isShown)
        main.type(R.id.search, "e")
        assertEquals(listOf("Cherry", "Melon"), main.names())
        main.type(R.id.search, "el")
        assertEquals(listOf("Melon"), main.names())
        main.tap(R.id.clear_search)
        assertEquals(3, main.names().size)
    }

    @Test
    fun `plus and minus change the count`() {
        val main = main()
        main.row(0).findViewById<View>(R.id.plus).performClick()
        assertEquals(6L, saved.element("Cherry")!!.count)
        assertEquals("6", main.row(0).findViewById<TextView>(R.id.element_count).text.toString())
        main.row(0).findViewById<View>(R.id.minus).performClick()
        assertEquals(5L, saved.element("Cherry")!!.count)
        main.row(2).findViewById<View>(R.id.minus).performClick()
        assertEquals(0L, saved.element("Box")!!.count)
    }

    @Test
    fun `counting does not move the element under the finger`() {
        val main = main()
        repeat(3) { main.row(1).findViewById<View>(R.id.plus).performClick() }
        assertEquals(7L, saved.element("Melon")!!.count)
        assertEquals(listOf("Cherry", "Melon", "Box"), main.names())
        assertEquals(listOf("Melon", "Cherry", "Box"), open<MainActivity>().names())
    }

    @Test
    fun `the chosen order is remembered`() {
        val main = main()
        main.tap(R.id.sort)
        assertEquals(listOf("Box", "Cherry", "Melon"), main.names())
        assertEquals(listOf("Box", "Cherry", "Melon"), open<MainActivity>().names())
    }

    @Test
    fun `filtering shows the selected values`() {
        val main = main()
        assertFalse(main.findViewById<View>(R.id.filter_summary).isShown)
        main.tap(R.id.filter)
        val groups = dialog().findViewById<View>(R.id.groups)
        tapChip(groups, "red")
        tapChip(groups, "small")
        assertEquals(listOf("Cherry"), main.names())
        assertTrue(main.findViewById<View>(R.id.filter_summary).isShown)
        assertEquals("Color: red  ·  Size: small", main.text(R.id.filter_summary))
        press(AlertDialog.BUTTON_NEUTRAL)
        assertEquals(3, main.names().size)
    }

    @Test
    fun `a category is defined with comma separated values`() {
        val category = open<CategoryActivity>()
        category.type(R.id.name, "Starting letter")
        category.type(R.id.new_values, "a,c, f ,g")
        category.tap(R.id.save)
        assertEquals(listOf(Category("Starting letter", listOf("a", "c", "f", "g"))), saved.categories)
        assertTrue(category.isFinishing)
    }

    @Test
    fun `removing a used value asks first`() {
        Store(app).stats = fruit
        fun removeRed(): CategoryActivity {
            val category = open<CategoryActivity>(
                Intent(app, CategoryActivity::class.java).putExtra(CategoryActivity.OLD_NAME, "Color"),
            )
            category.findViewById<ViewGroup>(R.id.value_list).getChildAt(0).findViewById<View>(R.id.remove).performClick()
            category.tap(R.id.save)
            return category
        }
        removeRed()
        assertTrue(shadowOf(dialog()).message.contains("1"))
        press(AlertDialog.BUTTON_NEGATIVE)
        assertEquals(fruit, saved)
        removeRed()
        press(AlertDialog.BUTTON_POSITIVE)
        assertEquals(listOf("green"), saved.categories[0].values)
        assertNull(saved.element("Cherry")!!.values["Color"])
    }

    @Test
    fun `a search without a result becomes a new element`() {
        val main = main()
        main.type(R.id.search, "Plum")
        assertTrue(main.text(R.id.add).contains("Plum"))
        main.tap(R.id.add)
        val screen = main.next<ElementActivity>()
        assertEquals("Plum", screen.text(R.id.name))
        assertEquals(listOf("red", "green", "small", "big"), chips(screen.window.decorView).map { it.text })
        tapChip(screen.window.decorView, "green")
        tapChip(screen.window.decorView, "small")
        screen.tap(R.id.save)
        assertEquals(Element("Plum", 0, values("Color" to "green", "Size" to "small")), saved.element("Plum"))
    }

    @Test
    fun `choosing a value replaces the previous one`() {
        val screen = edit("Cherry")
        tapChip(screen.window.decorView, "green")
        assertEquals(listOf("green", "small"), screen.selected())
        tapChip(screen.window.decorView, "small")
        assertEquals(listOf("green"), screen.selected())
        screen.tap(R.id.save)
        assertEquals(values("Color" to "green"), saved.element("Cherry")!!.values)
    }

    @Test
    fun `a new element starts without values, also when filtered`() {
        val main = main()
        main.tap(R.id.filter)
        val groups = dialog().findViewById<View>(R.id.groups)
        tapChip(groups, "red")
        main.tap(R.id.add)
        assertEquals(emptyList<String>(), main.next<ElementActivity>().selected())
    }

    @Test
    fun `values stay for the next element`() {
        Store(app).stats = fruit
        val screen = open<ElementActivity>()
        tapChip(screen.window.decorView, "red")
        screen.type(R.id.name, "Plum")
        screen.tap(R.id.second)
        assertEquals("", screen.text(R.id.name))
        screen.type(R.id.name, "Raspberry")
        screen.tap(R.id.save)
        assertEquals(values("Color" to "red"), saved.element("Plum")!!.values)
        assertEquals(values("Color" to "red"), saved.element("Raspberry")!!.values)
    }

    @Test
    fun `a missing value is added on the element screen`() {
        val screen = edit("Cherry")
        views(screen.window.decorView).first { it.contentDescription == "New value for Color" }.performClick()
        idle()
        dialog().findViewById<EditText>(R.id.value).setText("dark red")
        press(AlertDialog.BUTTON_POSITIVE)
        screen.tap(R.id.save)
        assertEquals(listOf("red", "green", "dark red"), saved.categories[0].values)
        assertEquals(setOf("dark red"), saved.element("Cherry")!!.values["Color"])
    }

    @Test
    fun `a name that exists is not accepted`() {
        Store(app).stats = fruit
        val screen = open<ElementActivity>()
        screen.type(R.id.name, "cherry")
        screen.tap(R.id.save)
        assertNotNull(screen.findViewById<EditText>(R.id.name).error)
        assertFalse(screen.isFinishing)
        assertEquals(fruit, saved)
    }

    @Test
    fun `name, count and values can be corrected`() {
        val screen = edit("Cherry")
        screen.type(R.id.name, "Sour cherry")
        screen.type(R.id.count, "42")
        tapChip(screen.window.decorView, "big")
        screen.tap(R.id.save)
        assertEquals(Element("Sour cherry", 42, values("Color" to "red", "Size" to "big"), listOf(noon)), saved.elements[0])
        assertEquals(3, saved.elements.size)
    }

    @Test
    fun `every count saves its time`() {
        val main = main()
        val before = OffsetDateTime.now().minusSeconds(1)
        repeat(2) { main.row(1).findViewById<View>(R.id.plus).performClick() }
        val times = saved.element("Melon")!!.times
        assertEquals(2, times.size)
        for (time in times) {
            assertTrue(time.isAfter(before) && !time.isAfter(OffsetDateTime.now()))
            assertEquals(OffsetDateTime.now().offset, time.offset)
            assertEquals(0, time.nano)
        }
    }

    @Test
    fun `a typed count adds no times and drops the latest surplus ones`() {
        val times = listOf("2026-12-30T10:00:00Z", "2026-12-31T11:00:00Z").map { OffsetDateTime.parse(it) }
        fun typed(count: String): List<OffsetDateTime> {
            Store(app).stats = Stats(elements = listOf(Element("Cherry", 5, times = times)))
            val screen = open<ElementActivity>(
                Intent(app, ElementActivity::class.java).putExtra(ElementActivity.OLD_NAME, "Cherry"),
            )
            screen.type(R.id.count, count)
            screen.tap(R.id.save)
            assertEquals(count.toLong(), saved.element("Cherry")!!.count)
            return saved.element("Cherry")!!.times
        }
        assertEquals(times, typed("42"))
        assertEquals(times.take(1), typed("1"))
        assertEquals(emptyList<OffsetDateTime>(), typed("0"))
    }

    @Test
    fun `deleting an element asks first`() {
        val screen = edit("Cherry")
        screen.tap(R.id.second)
        assertNotNull(saved.element("Cherry"))
        press(AlertDialog.BUTTON_POSITIVE)
        assertNull(saved.element("Cherry"))
    }

    /** All entries of the menu, also those one level down. */
    private fun MainActivity.menu(): List<MenuItem> {
        tap(R.id.more)
        fun entries(menu: Menu): List<MenuItem> = (0 until menu.size()).map { menu.getItem(it) }
            .flatMap { listOf(it) + (it.subMenu?.let(::entries) ?: emptyList()) }
        return entries(ShadowPopupMenu.getLatestPopupMenu().menu)
    }

    private fun MainActivity.openMenu(entry: String) {
        val item = menu().first { it.title == entry }
        shadowOf(ShadowPopupMenu.getLatestPopupMenu()).onMenuItemClickListener.onMenuItemClick(item)
        idle()
    }

    private fun MainActivity.openMenu(entry: Int) = openMenu(getString(entry))

    @Test
    fun `the menu shows the installed version`() {
        shadowOf(app.packageManager).getInternalMutablePackageInfo(app.packageName).versionName = "9.8"
        val entry = main().menu().last()
        assertEquals("Version 9.8", entry.title)
        assertFalse(entry.isEnabled)
    }

    /** Picks an entry of the menu and then [file] in Android's file picker. */
    private fun MainActivity.choose(entry: Int, file: File) {
        openMenu(entry)
        val picker = shadowOf(this).nextStartedActivity
        shadowOf(this).receiveResult(picker, Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
        idle()
    }

    @Test
    fun `an exported file brings everything back`() {
        val file = File(app.cacheDir, "export.txt").apply { writeText("older and longer ".repeat(100)) }
        val main = main()
        main.choose(R.string.export_file, file)
        assertEquals(fruit.toText(), file.readText())
        Store(app).stats = Stats()
        val empty = open<MainActivity>()
        empty.choose(R.string.import_file, file)
        press(AlertDialog.BUTTON_POSITIVE)
        assertEquals(fruit, saved)
        assertEquals(listOf("Cherry", "Melon", "Box"), empty.names())
    }

    @Test
    fun `import says what it adds and skips`() {
        val file = File(app.cacheDir, "import.txt").apply {
            writeText("stats 2\ncategory\tSize\tsmall\thuge\ncategory\tTaste\tsweet\nelement\tPlum\t7\tTaste\tsweet\nelement\tcherry\t90")
        }
        val main = main()
        main.choose(R.string.import_file, file)
        val message = shadowOf(dialog()).message.toString()
        for (line in listOf(
            "New elements: 1", "Skipped, because the name already exists: 1",
            "New categories: 1", "New values in existing categories: 1",
        )) assertTrue(message, line in message.lines())
        assertFalse(message, message.contains("lose"))
        press(AlertDialog.BUTTON_NEGATIVE)
        assertEquals(fruit, saved)

        main.choose(R.string.import_file, file)
        press(AlertDialog.BUTTON_POSITIVE)
        assertEquals("Added: 1, skipped: 1", ShadowToast.getTextOfLatestToast())
        assertEquals(fruit.elements + Element("Plum", 7, values("Taste" to "sweet")), saved.elements)
        assertEquals(listOf("Plum", "Cherry", "Melon", "Box"), main.names())

        // The second time, everything is there.
        main.choose(R.string.import_file, file)
        assertEquals(app.getString(R.string.import_nothing, 2), shadowOf(dialog()).message)
    }

    @Test
    fun `import says when elements lose a value`() {
        val file = File(app.cacheDir, "import.txt").apply {
            writeText("stats 4\ncategory\tColor\tred\nsubcategory\tColor\tred\tSize\tsmall\nelement\tPlum\t7\tColor\tred\tSize\tsmall")
        }
        val main = main(Stats(listOf(Category("Color", listOf("green")), Category("Size", listOf("big"), Parent("Color", "green")))))
        main.choose(R.string.import_file, file)
        assertTrue(shadowOf(dialog()).message.contains("applies to something else here: 1"))
        press(AlertDialog.BUTTON_POSITIVE)
        assertEquals(values("Color" to "red"), saved.element("Plum")!!.values)
    }

    @Test
    fun `a file with a mistake is not imported`() {
        val file = File(app.cacheDir, "wrong.txt").apply { writeText("stats 2\nelement\tPlum\tmany") }
        val main = main()
        main.choose(R.string.import_file, file)
        assertTrue(shadowOf(dialog()).message.contains("Line 2"))
        press(AlertDialog.BUTTON_POSITIVE)
        assertEquals(fruit, saved)
        main.choose(R.string.import_file, File(app.cacheDir, "missing.txt"))
        assertEquals(app.getString(R.string.file_failed), shadowOf(dialog()).message)
    }

    @Test
    fun `an unreadable file is reported and left unchanged`() {
        val file = File(app.filesDir, Store.FILE)
        file.writeText("stats 99\nsomething new")
        val main = open<MainActivity>()
        assertTrue(dialog().isShowing)
        press(AlertDialog.BUTTON_POSITIVE)
        assertTrue(main.isFinishing)
        assertEquals("stats 99\nsomething new", file.readText())
    }

    @Test
    fun `the app has no internet permission`() {
        val requested = app.packageManager
            .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse(Manifest.permission.INTERNET in requested)
    }

    /** Opens an element from the list. */
    private fun edit(name: String): ElementActivity {
        val main = main()
        main.row(main.names().indexOf(name)).performClick()
        return main.next()
    }

    private fun editCategory(name: String?) =
        open<CategoryActivity>(Intent(app, CategoryActivity::class.java).putExtra(CategoryActivity.OLD_NAME, name))

    private fun CategoryActivity.valueRow(at: Int) = findViewById<ViewGroup>(R.id.value_list).getChildAt(at)

    @Test
    fun `a value is inserted between two others`() {
        Store(app).stats = fruit
        val category = editCategory("Color")
        category.valueRow(0).findViewById<View>(R.id.insert).performClick()
        category.valueRow(1).findViewById<EditText>(R.id.value).setText("orange, pink")
        category.tap(R.id.save)
        assertEquals(listOf("red", "orange", "pink", "green"), saved.categories[0].values)
        assertEquals(fruit.elements, saved.elements)
        val screen = open<ElementActivity>()
        assertEquals(listOf("red", "orange", "pink", "green"), chips(screen.window.decorView).map { it.text }.take(4))
    }

    private fun top(view: View) = IntArray(2).also { view.getLocationOnScreen(it) }[1]

    /** Sends a touch at [y] on the screen straight to [handle]. */
    private fun touch(handle: View, action: Int, y: Float) {
        // Without a parent offset, the raw position is the position given here.
        handle.dispatchTouchEvent(MotionEvent.obtain(0, 0, action, 0f, y, 0))
        idle()
    }

    @Test
    fun `values are reordered by dragging`() {
        Store(app).stats = fruit.saveCategory("Color", "Color", listOf("red" to "red", "green" to "green", null to "blue"), null)
        val category = editCategory("Color")
        val row = category.valueRow(2)
        val handle = row.findViewById<View>(R.id.drag)
        val list = category.findViewById<View>(R.id.value_list)
        fun touch(action: Int, y: Float) = touch(handle, action, top(list) + y)
        assertTrue(row.height > 0)
        touch(MotionEvent.ACTION_DOWN, row.height * 2.5f)
        touch(MotionEvent.ACTION_MOVE, row.height * 2.2f)
        assertEquals(row, category.valueRow(2))
        touch(MotionEvent.ACTION_MOVE, row.height * 1.4f)
        assertEquals(row, category.valueRow(1))
        touch(MotionEvent.ACTION_MOVE, row.height * 1.4f)
        assertEquals(row, category.valueRow(1))
        touch(MotionEvent.ACTION_MOVE, row.height * 0.4f)
        touch(MotionEvent.ACTION_MOVE, row.height * 1.6f)
        touch(MotionEvent.ACTION_UP, row.height * 1.6f)
        category.tap(R.id.save)
        assertEquals(listOf("red", "blue", "green"), saved.categories[0].values)
        assertEquals(fruit.elements, saved.elements)
    }

    @Test
    fun `a category is limited to one value of another`() {
        Store(app).stats = fruit
        val category = editCategory(null)
        category.type(R.id.name, "Shade")
        category.type(R.id.new_values, "light, dark")
        category.tap(R.id.applies_to)
        val choices = dialog().listView
        assertEquals(
            listOf("all elements", "only Color: red", "only Color: green", "only Size: small", "only Size: big"),
            List(choices.adapter.count) { choices.adapter.getItem(it) },
        )
        shadowOf(choices).performItemClick(1)
        idle()
        category.tap(R.id.save)
        assertEquals(Category("Shade", listOf("light", "dark"), Parent("Color", "red")), saved.categories[1])
        val list = open<CategoriesActivity>()
        assertEquals(listOf("Color", "red › Shade", "Size"), list.titles())
        fun left(name: String) = IntArray(2).also { list.handle(name).getLocationOnScreen(it) }[0]
        assertTrue(left("Shade") > left("Color"))
    }

    @Test
    fun `subcategories appear with their value`() {
        val shade = Category("Shade", listOf("light", "dark"), Parent("Color", "red"))
        Store(app).stats = fruit.copy(categories = listOf(fruit.categories[0], shade, fruit.categories[1]))
        val screen = open<ElementActivity>()
        fun shown() = chips(screen.window.decorView).any { it.text == "dark" }
        screen.type(R.id.name, "Plum")
        assertFalse(shown())
        tapChip(screen.window.decorView, "red")
        assertTrue(shown())
        tapChip(screen.window.decorView, "dark")
        screen.tap(R.id.second)
        assertEquals(values("Color" to "red", "Shade" to "dark"), saved.element("Plum")!!.values)
        screen.type(R.id.name, "Kiwi")
        tapChip(screen.window.decorView, "green")
        assertFalse(shown())
        screen.tap(R.id.save)
        assertEquals(values("Color" to "green"), saved.element("Kiwi")!!.values)
    }

    @Test
    fun `what has subcategories is not removed`() {
        val shade = Category("Shade", listOf("light", "dark"), Parent("Color", "red"))
        val stats = fruit.copy(categories = listOf(fruit.categories[0], shade))
        Store(app).stats = stats
        val category = editCategory("Color")
        category.tap(R.id.delete)
        assertTrue(shadowOf(dialog()).message.contains("Shade"))
        press(AlertDialog.BUTTON_POSITIVE)
        category.valueRow(0).findViewById<View>(R.id.remove).performClick()
        assertTrue(shadowOf(dialog()).message.startsWith("“red”"))
        press(AlertDialog.BUTTON_POSITIVE)
        assertEquals(2, category.findViewById<ViewGroup>(R.id.value_list).childCount)
        assertEquals(stats, saved)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // Measures text like a phone does.
    fun `the list shows all values in full`() {
        val names = List(9) { "Category $it" }
        val values = names.associateWith { "a rather long value for ${it.lowercase()}" }
        val main = main(Stats(names.map { Category(it, listOf(values.getValue(it))) }, listOf(Element("Plum", 0, values.mapValues { setOf(it.value) }))))
        val text = main.findViewById<ListView>(R.id.elements).getChildAt(0).findViewById<TextView>(R.id.element_values)
        assertEquals(names.joinToString("  ") { values.getValue(it) }, text.text.toString())
        assertTrue(text.lineCount > 1)
        assertTrue(text.height >= text.layout.height)
        assertTrue((0 until text.lineCount).all { text.layout.getEllipsisCount(it) == 0 })
    }

    @Test
    fun `the list shows the last count`() {
        // A day of this year that isn't today, whenever the test runs.
        val today = LocalDate.now()
        val day = if (today.dayOfYear == 1) 2 else 1
        val thisYear = today.withDayOfYear(day).atTime(12, 0).atOffset(ZoneOffset.UTC)
        val elements = fruit.elements.map { if (it.name == "Cherry") it.copy(times = listOf(thisYear)) else it } +
            Element("Apple", 1, times = listOf(noon.withYear(2019)))
        val main = main(fruit.copy(elements = elements))
        fun last(at: Int) = main.row(at).findViewById<TextView>(R.id.element_last)
        assertEquals("12/30/2019", last(main.names().indexOf("Apple")).text)
        assertEquals("Jan $day", last(0).text)
        assertEquals(View.GONE, last(1).visibility)
        main.row(0).findViewById<View>(R.id.plus).performClick()
        assertTrue(last(0).text.contains(":"))
        assertTrue(last(0).contentDescription.startsWith("Last count: today, "))
        main.row(0).findViewById<View>(R.id.minus).performClick()
        assertEquals("Jan $day", last(0).text)
    }

    @Test
    fun `the element screen shows date and time of the last count`() {
        val screen = edit("Cherry")
        assertTrue(screen.text(R.id.last), screen.text(R.id.last).startsWith("Last count: Dec 30, 2026, 12:00"))
        assertFalse(edit("Box").findViewById<View>(R.id.last).isShown)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // Measures text like a phone does.
    @Config(qualifiers = "w360dp-h740dp")
    fun `twelve elements fit on the screen`() {
        val elements = List(30) { Element("Element $it", 100, values("Color" to "red", "Size" to "small"), listOf(noon)) }
        val list = main(fruit.copy(elements = elements)).findViewById<ListView>(R.id.elements)
        val visible = (0 until list.childCount).count { list.getChildAt(it).bottom <= list.height }
        assertTrue("$visible", visible >= 12)
    }

    /** The top of each part of the first screen, from the list down, and the bottom of the last one. */
    private fun MainActivity.edges(): List<Int> {
        fun top(view: View): Int = IntArray(2).also(view::getLocationInWindow)[1]
        val parts = listOf(R.id.elements, R.id.filter_summary, R.id.sort, R.id.search, R.id.add).map { findViewById<View>(it) }
        listOf(R.id.direction, R.id.filter, R.id.categories).forEach { assertSame(parts[2].parent, findViewById<View>(it).parent) }
        assertSame(parts[3].parent, findViewById<View>(R.id.more).parent)
        assertTrue(parts.all { it.isShown && it.height > 0 })
        return parts.map(::top) + (top(parts.last()) + parts.last().height)
    }

    private fun MainActivity.filterRed() {
        tap(R.id.filter)
        tapChip(dialog().window!!.decorView, "red")
        press(AlertDialog.BUTTON_POSITIVE)
    }

    @Test
    fun `the controls are below the list`() {
        val main = main()
        main.filterRed()
        val edges = main.edges()
        assertEquals(edges.sorted(), edges)
        assertTrue("$edges", edges.last() > main.window.decorView.height - 60)
        main.type(R.id.search, "nothing like this")
        assertEquals(emptyList<String>(), main.names())
        assertEquals(edges.drop(1), main.edges().drop(1))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // Measures text like a phone does.
    @Config(sdk = [35])
    fun `the controls are above the keyboard`() {
        val main = main()
        main.filterRed()
        val keyboard = 300
        val root = main.window.decorView
        root.dispatchApplyWindowInsets(
            WindowInsets.Builder().setSystemWindowInsets(Insets.of(0, 0, 0, keyboard)).build(),
        )
        idle()
        val edges = main.edges()
        assertEquals(edges.sorted(), edges)
        assertTrue("$edges ${root.height}", edges.last() in root.height - keyboard - 60..root.height - keyboard)
    }

    @Test
    fun `an element is pinned on its screen`() {
        val screen = edit("Melon")
        val pin = screen.findViewById<CheckBox>(R.id.pinned)
        assertFalse(pin.isChecked)
        pin.performClick()
        screen.tap(R.id.save)
        assertTrue(saved.element("Melon")!!.pinned)
        val main = open<MainActivity>()
        assertEquals("Melon", main.names()[0])
        assertEquals(View.VISIBLE, main.row(0).findViewById<View>(R.id.element_pin).visibility)
        assertEquals(View.GONE, main.row(1).findViewById<View>(R.id.element_pin).visibility)
        main.row(0).performClick()
        assertTrue(main.next<ElementActivity>().findViewById<CheckBox>(R.id.pinned).isChecked)
    }

    @Test
    fun `a list is added at once`() {
        val main = main()
        main.openMenu(R.string.batch_title)
        val batch = main.next<BatchActivity>()
        assertFalse(batch.findViewById<View>(R.id.add).isEnabled)
        batch.type(R.id.text, "name1 ; 12\nname2 ; 2")
        assertTrue(batch.text(R.id.summary).contains("without a count, added with 0: 2"))
        batch.type(R.id.separator, ";")
        assertFalse(batch.text(R.id.summary).contains("without a count"))
        assertEquals("Add 2 elements", batch.text(R.id.add))
        batch.tap(R.id.add)
        assertTrue(batch.isFinishing)
        assertEquals(fruit.elements + Element("name1", 12) + Element("name2", 2), saved.elements)
        val list = open<MainActivity>()
        assertEquals("name1", list.names()[0])
        assertEquals(View.GONE, list.row(0).findViewById<View>(R.id.element_last).visibility)
    }

    @Test
    fun `lines that cannot be added stay in the text`() {
        Store(app).stats = fruit
        val batch = open<BatchActivity>()
        batch.type(R.id.text, "Plum | 7\ncherry | 100\nKiwi | x\nFig")
        val summary = batch.text(R.id.summary)
        assertTrue(summary, summary.contains("“Plum”, count 7"))
        assertTrue(summary, summary.contains("Line 2, “cherry | 100”: name already exists"))
        assertTrue(summary, summary.contains("Line 3, “Kiwi | x”: the count is not a whole number"))
        assertTrue(summary, summary.contains("without a count, added with 0: 1"))
        assertEquals(fruit, saved)
        batch.tap(R.id.add)
        assertFalse(batch.isFinishing)
        assertEquals("cherry | 100\nKiwi | x", batch.text(R.id.text))
        assertEquals(fruit.elements + Element("Plum", 7) + Element("Fig"), saved.elements)
        batch.type(R.id.text, "Kiwi | 1")
        batch.tap(R.id.add)
        assertEquals(1L, saved.element("Kiwi")!!.count)
    }

    @Test
    fun `the total follows every count`() {
        val main = main()
        assertEquals("Elements: 3 · Total: 9", main.text(R.id.total))
        main.row(1).findViewById<View>(R.id.plus).performClick()
        assertEquals("Elements: 3 · Total: 10", main.text(R.id.total))
        main.row(1).findViewById<View>(R.id.minus).performClick()
        assertEquals("Elements: 3 · Total: 9", main.text(R.id.total))
    }

    @Test
    fun `the total also shows the sum of a filtered list`() {
        val main = main()
        main.type(R.id.search, "cherry")
        assertEquals("Elements: 1 of 3 · Total: 5 of 9", main.text(R.id.total))
        main.row(0).findViewById<View>(R.id.plus).performClick()
        assertEquals("Elements: 1 of 3 · Total: 6 of 10", main.text(R.id.total))
        main.tap(R.id.clear_search)
        assertEquals("Elements: 3 · Total: 10", main.text(R.id.total))
    }

    @Test
    fun `lucky suggests one of the lowest counts at random`() {
        val stats = fruit.copy(elements = fruit.elements + Element("Fig") + Element("Kiwi"))
        val main = main(stats)
        fun suggested() = shadowOf(dialog()).title.toString()
        val first = List(60) {
            main.tap(R.id.lucky)
            suggested().also { press(AlertDialog.BUTTON_NEGATIVE) }
        }
        assertEquals(setOf("Box", "Fig", "Kiwi"), first.toSet())
        main.tap(R.id.lucky)
        repeat(10) {
            val before = suggested()
            press(AlertDialog.BUTTON_NEUTRAL)
            assertTrue(suggested() != before && suggested() in first)
        }
        assertEquals(stats, saved)
    }

    @Test
    fun `lucky considers only the filtered list`() {
        val main = main()
        main.tap(R.id.filter)
        tapChip(dialog().findViewById(R.id.groups), "red")
        tapChip(dialog().findViewById(R.id.groups), "green")
        press(AlertDialog.BUTTON_POSITIVE)
        main.tap(R.id.lucky)
        assertEquals("Melon", shadowOf(dialog()).title)
        assertEquals(View.GONE, dialog().getButton(AlertDialog.BUTTON_NEUTRAL).visibility)
        press(AlertDialog.BUTTON_POSITIVE)
        assertEquals(listOf("Melon"), main.names())
        main.type(R.id.search, "nothing like this")
        assertFalse(main.findViewById<View>(R.id.lucky).isEnabled)
    }

    private fun CategoriesActivity.titles() = views(findViewById(R.id.category_list))
        .filter { it.id == R.id.category_name }.map { (it as TextView).text.toString() }

    private fun CategoriesActivity.handle(category: String): View =
        views(findViewById(R.id.category_list)).first { it.tag == category }.findViewById(R.id.drag)

    /** Drags [category] by its handle to just inside the top or the bottom of [target]'s row. */
    private fun CategoriesActivity.drag(category: String, target: String, toBottom: Boolean) {
        val handle = handle(category)
        val row = handle(target).parent as View
        val end = top(row) + if (toBottom) row.height - 2f else 2f
        touch(handle, MotionEvent.ACTION_DOWN, top(handle) + 5f)
        repeat(5) { touch(handle, MotionEvent.ACTION_MOVE, end) }
        touch(handle, MotionEvent.ACTION_UP, end)
    }

    private val tree = Stats(
        listOf(
            Category("AB", listOf("A", "B")),
            Category("Kind", listOf("x"), Parent("AB", "A")),
            Category("Look", listOf("l"), Parent("AB", "A")),
            Category("Form", listOf("f"), Parent("AB", "B")),
            Category("Size", listOf("s")),
        ),
        listOf(Element("One", 1, values("AB" to "A", "Kind" to "x", "Look" to "l", "Size" to "s"))),
    )

    @Test
    fun `categories are reordered by dragging`() {
        Store(app).stats = tree
        val list = open<CategoriesActivity>()
        list.drag("Size", "AB", toBottom = false)
        assertEquals(listOf("Size", "AB", "Kind", "Look", "Form"), saved.categories.map { it.name })
        assertEquals(tree.elements, saved.elements)
        val row = open<MainActivity>().row(0)
        assertEquals("s  A  x  l", row.findViewById<TextView>(R.id.element_values).text.toString())
        // A category takes its subcategories along.
        list.drag("AB", "Size", toBottom = false)
        assertEquals(listOf("AB", "Kind", "Look", "Form", "Size"), saved.categories.map { it.name })
        assertEquals(listOf("AB", "A › Kind", "A › Look", "B › Form", "Size"), list.titles())
    }

    @Test
    fun `subcategories are reordered by dragging`() {
        Store(app).stats = tree
        val list = open<CategoriesActivity>()
        list.drag("Kind", "Size", toBottom = true)
        assertEquals(listOf("AB", "Look", "Kind", "Form", "Size"), saved.categories.map { it.name })
        assertEquals(listOf("AB", "A › Look", "A › Kind", "B › Form", "Size"), list.titles())
        list.drag("Form", "AB", toBottom = false)
        assertEquals(listOf("AB", "Look", "Kind", "Form", "Size"), saved.categories.map { it.name })
        assertEquals(tree.elements, saved.elements)
    }

    @Test
    fun `each order keeps its own direction`() {
        val main = main()
        main.row(1).findViewById<View>(R.id.plus).performClick()
        fun shown(activity: MainActivity) =
            listOf(activity.text(R.id.sort), activity.text(R.id.direction)) + activity.names()
        assertEquals(listOf("Sort: count", "↓", "Cherry", "Melon", "Box"), shown(main))
        main.tap(R.id.direction)
        assertEquals(listOf("Sort: count", "↑", "Box", "Cherry", "Melon"), shown(main))
        main.tap(R.id.sort)
        assertEquals(listOf("Sort: name", "↑", "Box", "Cherry", "Melon"), shown(main))
        main.tap(R.id.sort)
        assertEquals(listOf("Sort: last", "↓", "Melon", "Cherry", "Box"), shown(main))
        main.tap(R.id.direction)
        assertEquals(listOf("Sort: last", "↑", "Cherry", "Melon", "Box"), shown(main))
        assertEquals(shown(main), shown(open()))
        main.tap(R.id.sort)
        assertEquals("↑", main.text(R.id.direction))
    }

    @Test
    fun `a long press copies the name`() {
        val main = main()
        main.row(1).performLongClick()
        idle()
        val clip = app.getSystemService(ClipboardManager::class.java).primaryClip!!
        assertEquals("Melon", clip.getItemAt(0).text)
        // Newer versions of Android confirm it themselves.
        val expected = if (Build.VERSION.SDK_INT < 33) "Copied “Melon”" else null
        assertEquals(expected, ShadowToast.getTextOfLatestToast())
        assertEquals(fruit, saved)
    }

    /** The parts of a colored text with their colors. */
    private fun colored(view: TextView): List<Pair<String, Int>> {
        val text = view.text as Spanned
        return text.getSpans(0, text.length, ForegroundColorSpan::class.java)
            .map { text.substring(text.getSpanStart(it), text.getSpanEnd(it)) to it.foregroundColor }
    }

    @Test
    fun `values have the color of their category`() {
        val main = main(
            fruit.saveCategory("Size", "Size", listOf("small" to "small size", "big" to "big size"), null),
        )
        val legend = colored(main.findViewById(R.id.legend))
        assertEquals(listOf("Color", "Size"), legend.map { it.first })
        val values = main.row(0).findViewById<TextView>(R.id.element_values)
        assertEquals(listOf("red" to legend[0].second, "small" to legend[1].second), colored(values))
        assertEquals("Color: red, Size: small size", values.contentDescription)
        assertEquals(setOf("small size"), saved.element("Cherry")!!.values["Size"])
        assertFalse(main(Stats()).findViewById<View>(R.id.legend).isShown)
    }

    private fun checkColors(background: Int) {
        val main = main(Stats(List(11) { Category("C$it", listOf("v")) }))
        val colors = colored(main.findViewById(R.id.legend)).map { it.second }
        assertEquals(10, colors.toSet().size)
        assertEquals(colors[0], colors[10])
        // 4.5 is what the accessibility guidelines ask for.
        for (color in colors) for (behind in listOf(background, main.getColor(R.color.legend))) {
            val (dark, light) = listOf(color, behind).map { Color.luminance(it) }.sorted()
            assertTrue(Integer.toHexString(color), (light + 0.05) / (dark + 0.05) >= 4.5)
        }
    }

    @Test
    fun `category colors are different and readable`() = checkColors(Color.parseColor("#FAFAFA"))

    @Test
    @Config(qualifiers = "night")
    fun `category colors are readable in the dark`() = checkColors(Color.parseColor("#303030"))

    /** What Android calls when the user goes back, or null if it closes the screen itself. */
    private fun MainActivity.backCallback(): OnBackInvokedCallback? {
        val dispatcher = window.decorView.findOnBackInvokedDispatcher()!!
        return dispatcher.javaClass.getMethod("getTopCallback").invoke(dispatcher) as OnBackInvokedCallback?
    }

    /** Goes back where the app handles it. */
    private fun MainActivity.goBack() {
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT >= 33) backCallback()!!.onBackInvoked() else onBackPressed()
        idle()
    }

    @Test
    fun `going back clears the search first`() {
        val main = main()
        val closes = if (Build.VERSION.SDK_INT >= 33) main.backCallback() else null
        repeat(2) {
            main.type(R.id.search, "mel")
            main.goBack()
            assertEquals("", main.text(R.id.search))
            assertEquals(3, main.names().size)
            assertFalse(main.isFinishing)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            assertEquals(closes, main.backCallback())
        } else {
            @Suppress("DEPRECATION")
            main.onBackPressed()
            assertTrue(main.isFinishing)
        }
    }

    /** Types into the dialog that asks for a collection's name. */
    private fun enterName(name: String) {
        dialog().findViewById<EditText>(R.id.value).setText(name)
        press(AlertDialog.BUTTON_POSITIVE)
    }

    private fun MainActivity.addCollection(name: String) {
        openMenu(R.string.new_collection)
        enterName(name)
    }

    private val second get() = Store(app, "stats-2.txt").stats

    @Test
    fun `collections are separate`() {
        val main = main()
        main.addCollection("Birds")
        assertEquals(emptyList<String>(), main.names())
        assertEquals("Elements: 0 · Total: 0", main.text(R.id.total))

        // Every other screen changes the open collection too.
        main.type(R.id.search, "Robin")
        main.tap(R.id.add)
        main.next<ElementActivity>().tap(R.id.save)
        main.tap(R.id.categories)
        val categories = main.next<CategoriesActivity>()
        categories.tap(R.id.add_category)
        val category = categories.next<CategoryActivity>()
        category.type(R.id.name, "Place")
        category.type(R.id.new_values, "garden")
        category.tap(R.id.save)
        main.openMenu(R.string.batch_title)
        val batch = main.next<BatchActivity>()
        batch.type(R.id.text, "Wren | 2")
        batch.tap(R.id.add)
        assertEquals(listOf("Robin" to 0L, "Wren" to 2L), second.elements.map { it.name to it.count })
        assertEquals(listOf("Place"), second.categories.map { it.name })
        assertEquals(fruit, saved)

        main.openMenu("Stats (default)")
        assertEquals(listOf("Cherry", "Melon", "Box"), main.names())
        assertEquals("", main.text(R.id.search))
        main.row(0).findViewById<View>(R.id.plus).performClick()
        assertEquals(6L, saved.element("Cherry")!!.count)
        main.openMenu("Birds")
        assertEquals(listOf("Wren", "Robin"), main.names())
        main.row(0).findViewById<View>(R.id.plus).performClick()
        assertEquals(3L, second.element("Wren")!!.count)
        main.row(0).performClick()
        assertEquals("Wren", main.next<ElementActivity>().text(R.id.name))
    }

    @Test
    fun `a filter does not follow into another collection`() {
        val main = main()
        main.tap(R.id.filter)
        tapChip(dialog().findViewById(R.id.groups), "red")
        main.addCollection("Birds")
        assertFalse(main.findViewById<View>(R.id.filter_summary).isShown)
        main.openMenu("Stats (default)")
        assertEquals(3, main.names().size)
    }

    @Test
    fun `a collection is added and renamed`() {
        val main = main()
        assertFalse(main.findViewById<View>(R.id.collection).isShown)
        main.openMenu(R.string.new_collection)
        enterName(" ")
        assertTrue(dialog().isShowing)
        enterName("stats")
        assertTrue(dialog().isShowing)
        enterName("Birds")
        assertFalse(dialog().isShowing)
        assertTrue(main.findViewById<View>(R.id.collection).isShown)
        assertEquals("Birds", main.text(R.id.collection))
        main.openMenu("Rename “Birds”")
        enterName("Stats")
        assertTrue(dialog().isShowing)
        enterName("Garden birds")
        assertEquals("Garden birds", main.text(R.id.collection))
        assertEquals(listOf("Stats", "Garden birds"), Collections(app).list.all.map { it.name })
    }

    @Test
    fun `the app opens with the default collection`() {
        val main = main()
        main.addCollection("Birds")
        main.goBack()
        assertTrue(main.isFinishing)
        val again = open<MainActivity>()
        assertEquals("Stats", again.text(R.id.collection))
        again.openMenu("Birds")
        again.openMenu("Make “Birds” the default")
        assertEquals("Birds", open<MainActivity>().text(R.id.collection))
    }

    @Test
    fun `the open collection stays open in the background`() {
        Store(app).stats = fruit
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup().visible()
        controller.get().addCollection("Birds")
        controller.pause().resume()
        assertEquals("Birds", controller.get().text(R.id.collection))
        // Android closes the app in the background and restores it.
        val state = Bundle()
        controller.pause().stop().saveInstanceState(state).destroy()
        val restored = Robolectric.buildActivity(MainActivity::class.java).setup(state).visible().get()
        assertEquals("Birds", restored.text(R.id.collection))
        assertEquals(emptyList<String>(), restored.names())
    }

    @Test
    fun `deleting a collection asks first`() {
        val main = main()
        assertTrue(main.menu().none { it.title == "Delete “Stats”" })
        main.addCollection("Birds")
        main.openMenu("Make “Birds” the default")
        main.openMenu("Stats")
        main.openMenu("Delete “Stats”")
        assertTrue(shadowOf(dialog()).message.contains("3 elements"))
        press(AlertDialog.BUTTON_NEGATIVE)
        assertEquals(fruit, saved)
        main.openMenu("Birds (default)")
        main.openMenu("Delete “Birds”")
        press(AlertDialog.BUTTON_POSITIVE)
        assertEquals(listOf("Cherry", "Melon", "Box"), main.names())
        assertEquals(fruit, saved)
        assertEquals("stats.txt", Collections(app).list.default)
        assertTrue(main.menu().none { it.title == "Delete “Stats”" })
        // A new one starts empty, also if it gets the same file.
        main.addCollection("Birds")
        assertEquals(emptyList<String>(), main.names())
    }

    @Test
    fun `data from before collections becomes the first one`() {
        File(app.filesDir, "stats.txt").writeText(fruit.toText())
        val main = open<MainActivity>()
        assertEquals(listOf("Cherry", "Melon", "Box"), main.names())
        main.addCollection("Birds")
        main.goBack()
        assertEquals(listOf("Cherry", "Melon", "Box"), open<MainActivity>().names())
        assertEquals(fruit.toText(), File(app.filesDir, "stats.txt").readText())
    }

    @Test
    fun `export and import use only the open collection`() {
        val main = main()
        main.addCollection("Birds: 1/2")
        val file = File(app.cacheDir, "birds.txt").apply { writeText("stats 2\nelement\tWren\t7") }
        main.choose(R.string.import_file, file)
        press(AlertDialog.BUTTON_POSITIVE)
        assertEquals(listOf("Wren"), main.names())
        assertEquals(fruit, saved)
        main.openMenu(R.string.export_file)
        val picker = shadowOf(main).nextStartedActivity
        assertEquals("Birds- 1-2-${LocalDate.now()}.txt", picker.getStringExtra(Intent.EXTRA_TITLE))
        shadowOf(main).receiveResult(picker, Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
        idle()
        assertEquals(second.toText(), file.readText())
    }

    @Test
    fun `an unreadable list of collections is reported and left unchanged`() {
        val file = File(app.filesDir, Collections.FILE)
        file.writeText("collections 99\n")
        open<MainActivity>()
        assertTrue(dialog().isShowing)
        assertEquals("collections 99\n", file.readText())
    }

    /** The request code that [MainActivity] uses for exports. */
    private val exportRequest = 1

    /** Taps [choice] in the dialog that asks what to export, and returns the request for Android's file picker. */
    private fun MainActivity.exportChoice(choice: String): Intent {
        openMenu(R.string.export_file)
        val list = dialog().listView
        val at = (0 until list.adapter.count).first { list.adapter.getItem(it) == choice }
        shadowOf(list).performItemClick(at)
        idle()
        return shadowOf(this).nextStartedActivity
    }

    private fun answer(file: File) = Intent().setData(Uri.fromFile(file))

    @Test
    fun `export asks whether to write only what is shown`() {
        val file = File(app.cacheDir, "part.txt")
        val main = main()
        main.type(R.id.search, "e")
        val part = main.exportChoice("Only the 2 shown")
        assertEquals("stats-part-${LocalDate.now()}.txt", part.getStringExtra(Intent.EXTRA_TITLE))
        shadowOf(main).receiveResult(part, Activity.RESULT_OK, answer(file))
        assertEquals(fruit.copy(elements = fruit.elements.take(2)), Stats.import(file.readText()))

        val all = main.exportChoice("All 3")
        assertEquals("stats-${LocalDate.now()}.txt", all.getStringExtra(Intent.EXTRA_TITLE))
        shadowOf(main).receiveResult(all, Activity.RESULT_OK, answer(file))
        assertEquals(fruit, Stats.import(file.readText()))

        main.type(R.id.search, "")
        main.tap(R.id.filter)
        tapChip(dialog().findViewById(R.id.groups), "green")
        press(AlertDialog.BUTTON_POSITIVE)
        shadowOf(main).receiveResult(main.exportChoice("Only the 1 shown"), Activity.RESULT_OK, answer(file))
        assertEquals(listOf("Melon"), Stats.import(file.readText()).elements.map { it.name })
        assertEquals(fruit, saved)

        // Nothing is shown, so only everything is left to choose.
        main.type(R.id.search, "xyz")
        main.openMenu(R.string.export_file)
        assertEquals(1, dialog().listView.adapter.count)
    }

    @Test
    fun `a partial export survives a restart of the app`() {
        Store(app).stats = fruit
        val file = File(app.cacheDir, "part.txt")
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup().visible()
        controller.get().type(R.id.search, "mel")
        val picker = controller.get().exportChoice("Only the 1 shown")
        val state = Bundle()
        controller.pause().stop().saveInstanceState(state).destroy()
        val restored = Robolectric.buildActivity(MainActivity::class.java).create(state).start().restoreInstanceState(state)
        val result = Activity::class.java.getDeclaredMethod("onActivityResult", Int::class.java, Int::class.java, Intent::class.java)
        result.isAccessible = true
        result.invoke(restored.get(), exportRequest, Activity.RESULT_OK, answer(file))
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, picker.action)
        assertEquals(listOf("Melon"), Stats.import(file.readText()).elements.map { it.name })
    }

    private fun CategoryActivity.allowSeveral(allow: Boolean) {
        findViewById<CheckBox>(R.id.several).isChecked = allow
        tap(R.id.save)
    }

    @Test
    fun `an element has several values where that is allowed`() {
        Store(app).stats = fruit
        editCategory("Color").allowSeveral(true)
        assertTrue(saved.category("Color")!!.several)
        assertEquals(fruit.elements, saved.elements)
        val main = open<MainActivity>()
        main.row(0).performClick()
        val screen = main.next<ElementActivity>()
        tapChip(screen.window.decorView, "green")
        // The other category still has only one.
        tapChip(screen.window.decorView, "big")
        assertEquals(listOf("red", "green", "big"), screen.selected())
        views(screen.window.decorView).first { it.contentDescription == "New value for Color" }.performClick()
        dialog().findViewById<EditText>(R.id.value).setText("blue, Red, pink")
        press(AlertDialog.BUTTON_POSITIVE)
        assertEquals(listOf("red", "green", "blue", "pink", "big"), screen.selected())
        tapChip(screen.window.decorView, "green")
        screen.tap(R.id.save)
        assertEquals(mapOf("Color" to setOf("red", "blue", "pink"), "Size" to setOf("big")), saved.element("Cherry")!!.values)

        val again = open<MainActivity>()
        val legend = colored(again.findViewById(R.id.legend))
        val values = again.row(0).findViewById<TextView>(R.id.element_values)
        assertEquals(listOf("red, blue, pink" to legend[0].second, "big" to legend[1].second), colored(values))
        assertEquals("Color: red, blue, pink, Size: big", values.contentDescription)
        again.tap(R.id.filter)
        tapChip(dialog().findViewById(R.id.groups), "blue")
        assertEquals(listOf("Cherry"), again.names())
    }

    @Test
    fun `several values are turned off only when no element has them`() {
        val cherry = fruit.elements[0].copy(values = mapOf("Color" to setOf("red", "green")))
        val stats = fruit.saveCategory("Color", "Color", listOf("red" to "red", "green" to "green"), null, several = true)
            .save("Cherry", cherry)
        Store(app).stats = stats
        val screen = editCategory("Color")
        assertTrue(screen.findViewById<CheckBox>(R.id.several).isChecked)
        screen.allowSeveral(false)
        assertTrue(shadowOf(dialog()).message.endsWith("\n\nCherry"))
        assertFalse(screen.isFinishing)
        assertEquals(stats, saved)
        Store(app).stats = stats.save("Cherry", fruit.elements[0])
        editCategory("Color").allowSeveral(false)
        assertEquals(fruit, saved)
    }

    @Test
    fun `chosen values survive a restart of the element screen`() {
        Store(app).stats = fruit.saveCategory("Color", "Color", listOf("red" to "red", "green" to "green"), null, several = true)
        val intent = Intent(app, ElementActivity::class.java).putExtra(ElementActivity.OLD_NAME, "Cherry")
        val controller = Robolectric.buildActivity(ElementActivity::class.java, intent).setup().visible()
        tapChip(controller.get().window.decorView, "green")
        val state = Bundle()
        controller.pause().stop().saveInstanceState(state).destroy()
        val restored = Robolectric.buildActivity(ElementActivity::class.java, intent).setup(state).visible().get()
        assertEquals(listOf("red", "green", "small"), restored.selected())
    }

    @Test
    fun `going back clears the search and then the filter`() {
        val main = main()
        val closes = if (Build.VERSION.SDK_INT >= 33) main.backCallback() else null
        main.tap(R.id.filter)
        tapChip(dialog().findViewById(R.id.groups), "green")
        press(AlertDialog.BUTTON_POSITIVE)
        main.type(R.id.search, "e")
        assertEquals(listOf("Melon"), main.names())
        main.goBack()
        assertEquals("", main.text(R.id.search))
        assertTrue(main.findViewById<View>(R.id.filter_summary).isShown)
        main.goBack()
        assertFalse(main.findViewById<View>(R.id.filter_summary).isShown)
        assertEquals(3, main.names().size)
        assertFalse(main.isFinishing)
        // Then Android closes the app itself.
        if (Build.VERSION.SDK_INT >= 33) {
            assertEquals(closes, main.backCallback())
        } else {
            main.goBack()
            assertTrue(main.isFinishing)
        }
    }

    @Test
    fun `going back clears the filter in another collection too`() {
        val main = main()
        main.addCollection("Birds")
        main.openMenu("Make “Birds” the default")
        main.openMenu("Stats")
        main.tap(R.id.filter)
        tapChip(dialog().findViewById(R.id.groups), "green")
        press(AlertDialog.BUTTON_POSITIVE)
        main.goBack()
        assertEquals(3, main.names().size)
        assertFalse(main.isFinishing)
        main.goBack()
        assertTrue(main.isFinishing)
    }

    @Test
    fun `the number of elements is shown with the total`() {
        val main = main()
        assertTrue(main.text(R.id.total).startsWith("Elements: 3 ·"))
        main.tap(R.id.filter)
        tapChip(dialog().findViewById(R.id.groups), "green")
        assertTrue(main.text(R.id.total).startsWith("Elements: 1 of 3 ·"))
        press(AlertDialog.BUTTON_NEUTRAL)
        main.type(R.id.search, "Plum")
        assertTrue(main.text(R.id.total).startsWith("Elements: 0 of 3 ·"))
        main.tap(R.id.add)
        main.next<ElementActivity>().tap(R.id.save)
        assertTrue(open<MainActivity>().text(R.id.total).startsWith("Elements: 4 ·"))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // Measures text like a phone does.
    @Config(qualifiers = "w360dp-h740dp")
    fun `numbers and a long collection name fit on one line`() {
        val main = main()
        main.addCollection("Garden birds in spring and summer")
        Store(app, "stats-2.txt").stats = Stats(elements = List(1000) { Element("Element $it", 99) })
        val reopened = Robolectric.buildActivity(MainActivity::class.java)
            .setup(Bundle().apply { putString(Store.COLLECTION, "stats-2.txt") }).visible().get()
        idle()
        reopened.type(R.id.search, "1")
        val total = reopened.findViewById<TextView>(R.id.total)
        val name = reopened.findViewById<TextView>(R.id.collection)
        assertEquals("Elements: 271 of 1,000 · Total: 26,829 of 99,000", total.text.toString())
        assertEquals(1, total.lineCount)
        assertEquals(0, total.layout.getEllipsisCount(0))
        assertEquals(1, name.lineCount)
        assertTrue("${name.width}", name.width > 20)
        assertTrue(name.right <= total.left)
    }

    private fun MainActivity.openValues(): ValuesActivity {
        openMenu(R.string.values_page)
        return next()
    }

    private fun ValuesActivity.valueChips() =
        views(findViewById(R.id.groups)).filterIsInstance<FlowLayout>().map { flow -> views(flow).filterIsInstance<TextView>() }

    /** Taps a value and hands the answer to the list, like Android does. */
    private fun MainActivity.tapValue(text: String) {
        val page = openValues()
        page.valueChips().flatten().first { it.text.toString() == text }.performClick()
        assertTrue(page.isFinishing)
        val request = screenIntent ?: throw AssertionError()
        shadowOf(this).receiveResult(request, shadowOf(page).resultCode, shadowOf(page).resultIntent)
        idle()
    }

    @Test
    fun `the page shows how many elements have each value`() {
        val beak = Category("Beak", listOf("long"), Parent("Color", "red"))
        val stats = fruit.copy(categories = listOf(fruit.categories[0], beak, fruit.categories[1]))
            .saveCategory("Size", "Size", listOf("small" to "small", "big" to "big", null to "huge"), null, several = true)
        val page = main(stats).openValues()
        val chips = page.valueChips()
        assertEquals(
            listOf(listOf("red 1", "green 1", "not set 1"), listOf("long 0", "not set 1"), listOf("small 1", "big 1", "huge 0", "not set 1")),
            chips.map { line -> line.map { it.text.toString() } },
        )
        val titles = views(page.findViewById(R.id.groups)).filterIsInstance<TextView>().filter { it.id == R.id.group_title }
        assertEquals(listOf("Color", "red › Beak", "Size (several)"), titles.map { it.text.toString() })
        assertEquals("Elements: 3", page.text(R.id.subtitle))
        assertEquals(titles.map { it.currentTextColor }, chips.map { colored(it[0]).single().second })
        assertEquals(3, titles.map { it.currentTextColor }.toSet().size)
        val indents = titles.map { (it.parent as View).paddingStart }
        assertTrue(indents[0] == 0 && indents[1] > 0 && indents[2] == 0)
        assertEquals(listOf("long 0", "huge 0"), chips.flatten().filter { !it.isEnabled }.map { it.text.toString() })
        assertEquals("Color, red: 1", chips[0][0].contentDescription)
    }

    @Test
    fun `a tap on a value shows its elements`() {
        val main = main()
        main.tap(R.id.filter)
        tapChip(dialog().findViewById(R.id.groups), "small")
        press(AlertDialog.BUTTON_POSITIVE)
        main.type(R.id.search, "cherry")
        main.tapValue("green 1")
        assertEquals(listOf("Melon"), main.names())
        assertEquals("", main.text(R.id.search))
        assertEquals("Color: green", main.text(R.id.filter_summary))
        main.tapValue("not set 1")
        assertEquals(listOf("Box"), main.names())
        assertEquals("Color: not set", main.text(R.id.filter_summary))
        // Going back from the page changes nothing.
        val page = main.openValues()
        page.finish()
        shadowOf(main).receiveResult(screenIntent, Activity.RESULT_CANCELED, null)
        assertEquals(listOf("Box"), main.names())
    }

    @Test
    fun `the page belongs to the open collection`() {
        val main = main()
        main.addCollection("Birds")
        val page = main.openValues()
        assertEquals("Birds · Elements: 0", page.text(R.id.subtitle))
        assertTrue(page.findViewById<View>(R.id.no_categories).isShown)
    }
}
