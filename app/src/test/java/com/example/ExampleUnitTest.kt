package com.example

import com.example.data.model.CustomThemeConfig
import com.example.data.model.FreeformDesignConfig
import com.example.data.model.FreeformElement
import com.example.data.model.FreeformElementKind
import com.example.data.model.WeekStartDay
import com.example.data.model.fromStudioJsonOrNull
import com.example.data.model.toStudioJson
import com.example.ui.screens.buildMonthCalendarGrid
import com.example.ui.screens.weekdayHeaders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {
    @Test
    fun `freeform and custom theme roundtrip serialization`() {
        val freeform = FreeformDesignConfig(
            canvasWidthRatio = 9f,
            canvasHeightRatio = 16f,
            elements = listOf(
                FreeformElement(kind = FreeformElementKind.TEXT, text = "Hello Studio")
            )
        )
        val decoded = freeform.toStudioJson().fromStudioJsonOrNull<FreeformDesignConfig>()
        assertNotNull(decoded)
        assertEquals(9f, decoded?.canvasWidthRatio)
        assertEquals("Hello Studio", decoded?.elements?.firstOrNull()?.text)

        val theme = CustomThemeConfig(fontKey = "playfair", accentHex = "#123456")
        val decodedTheme = theme.toStudioJson().fromStudioJsonOrNull<CustomThemeConfig>()
        assertEquals("playfair", decodedTheme?.fontKey)
        assertEquals("#123456", decodedTheme?.accentHex)
    }

    @Test
    fun `calendar grid aligns with week start day`() {
        val headersMon = weekdayHeaders(WeekStartDay.MONDAY)
        assertEquals(listOf("M", "T", "W", "T", "F", "S", "S"), headersMon)

        val cal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 1) }
        val grid = buildMonthCalendarGrid(cal, WeekStartDay.MONDAY)
        assertEquals(0, grid.size % 7)
        assertEquals(31, grid.filterNotNull().size)
    }
}
