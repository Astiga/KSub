package fm.ksub.util

import kotlin.test.Test
import kotlin.test.assertEquals

class DurationFormatterTest {

    @Test
    fun `zero seconds formats as 0 min`() {
        assertEquals("0 min", formatDuration(0))
    }

    @Test
    fun `2700 seconds formats as 45 min`() {
        assertEquals("45 min", formatDuration(2700))
    }

    @Test
    fun `4980 seconds formats as 1h 23min`() {
        assertEquals("1h 23min", formatDuration(4980))
    }

    @Test
    fun `7200 seconds formats as 2h`() {
        assertEquals("2h", formatDuration(7200))
    }

    @Test
    fun `59 seconds formats as 0 min`() {
        assertEquals("0 min", formatDuration(59))
    }

    @Test
    fun `3600 seconds formats as 1h`() {
        assertEquals("1h", formatDuration(3600))
    }
}
