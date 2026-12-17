package dev.daika.davy.core.common.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ViewsTest {

    @Test
    fun `formatViews clamps negative values to 0`() {
        assertEquals("0", formatViews(-1L))
        assertEquals("0", formatViews(-50_000L))
    }

    @Test
    fun `formatViews formats numbers below 1000 verbatim`() {
        assertEquals("0", formatViews(0L))
        assertEquals("1", formatViews(1L))
        assertEquals("850", formatViews(850L))
        assertEquals("999", formatViews(999L))
    }

    @Test
    fun `formatViews formats thousands with one decimal below 10K and drops trailing zero`() {
        assertEquals("1K", formatViews(1_000L))
        assertEquals("1K", formatViews(1_049L))
        assertEquals("1.1K", formatViews(1_050L))
        assertEquals("1.2K", formatViews(1_200L))
        assertEquals("1.3K", formatViews(1_250L))
        assertEquals("9.9K", formatViews(9_949L))
        assertEquals("10K", formatViews(9_950L))
    }

    @Test
    fun `formatViews formats tens and hundreds of thousands as whole integers`() {
        assertEquals("10K", formatViews(10_000L))
        assertEquals("12K", formatViews(12_400L))
        assertEquals("13K", formatViews(12_500L))
        assertEquals("999K", formatViews(999_499L))
        assertEquals("1M", formatViews(999_500L))
    }

    @Test
    fun `formatViews formats millions and billions with boundary carry`() {
        assertEquals("1M", formatViews(1_000_000L))
        assertEquals("1.2M", formatViews(1_200_000L))
        assertEquals("1.3M", formatViews(1_250_000L))
        assertEquals("10M", formatViews(9_950_000L))
        assertEquals("12M", formatViews(12_000_000L))
        assertEquals("999M", formatViews(999_499_999L))
        assertEquals("1B", formatViews(999_500_000L))
        assertEquals("1.5B", formatViews(1_500_000_000L))
        assertEquals("12B", formatViews(12_400_000_000L))
    }
}
