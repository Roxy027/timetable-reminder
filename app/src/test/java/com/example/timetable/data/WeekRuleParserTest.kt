package com.example.timetable.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WeekRuleParserTest {

    private fun parse(input: String, totalWeeks: Int = 20) =
        WeekRuleParser.parse(input, totalWeeks)

    private fun parsedWeeks(result: WeekRuleParseResult, totalWeeks: Int = 20): List<Int> =
        (1..totalWeeks).filter { weeksMaskContains(result.mask, it) }

    @Test
    fun range1to16() {
        val result = parse("1-16", 20)
        assertNull(result.error)
        assertEquals((1..16).toList(), parsedWeeks(result))
    }

    @Test
    fun listAndMultipleRanges() {
        val result = parse("1,9,14-16", 20)
        assertNull(result.error)
        assertEquals(listOf(1, 9, 14, 15, 16), parsedWeeks(result))
    }

    @Test
    fun multipleSegments() {
        val result = parse("1-4,7,9-12", 20)
        assertNull(result.error)
        assertEquals(listOf(1, 2, 3, 4, 7, 9, 10, 11, 12), parsedWeeks(result))
    }

    @Test
    fun oddWeeks() {
        val result = parse("1-16单周", 20)
        assertNull(result.error)
        assertEquals((1..16).filter { it % 2 == 1 }, parsedWeeks(result))
    }

    @Test
    fun evenWeeks() {
        val result = parse("1-16双周", 20)
        assertNull(result.error)
        assertEquals((1..16).filter { it % 2 == 0 }, parsedWeeks(result))
    }

    @Test
    fun parenthesesParity() {
        val result = parse("1-16(单)", 20)
        assertNull(result.error)
        assertEquals((1..16).filter { it % 2 == 1 }, parsedWeeks(result))
    }

    @Test
    fun fullWidthAndChinesePunctuation() {
        val result = parse("１，９，１４－１６", 20)
        assertNull(result.error)
        assertEquals(listOf(1, 9, 14, 15, 16), parsedWeeks(result))
    }

    @Test
    fun parityOnlyToken() {
        val result = parse("单周", 10)
        assertNull(result.error)
        assertEquals(listOf(1, 3, 5, 7, 9), parsedWeeks(result, 10))
    }

    @Test
    fun bothParityMarkersMeansAllWeeks() {
        val result = parse("1-16单双", 20)
        assertNull(result.error)
        assertEquals((1..16).toList(), parsedWeeks(result))
    }

    @Test
    fun weeksBeyondTotalWeeks_returnsError() {
        val result = parse("1-25", 20)
        assertNotNull(result.error)
    }

    @Test
    fun invalidInputs_returnError() {
        listOf("", "abc", "5-3", "0-4", "1-", "-5").forEach { input ->
            assertNotNull("输入 \"$input\" 应该报错", parse(input).error)
        }
    }
}
