package me.lazmaid.kraph.test

import com.natpryce.hamkrest.assertion.assertThat
import com.natpryce.hamkrest.equalTo
import me.lazmaid.kraph.lang.DataEntry
import me.lazmaid.kraph.lang.PrintFormat
import org.junit.jupiter.api.Test

class DataEntrySpek {
    data class Expectation(val normal: String, val pretty: String, val json: String)

    private enum class Type {
        SHORT
    }

    @Test
    fun printsScalarAndCompositeValues() {
        val tests = listOf(
            Pair(DataEntry.NonDecimalNumberData(5), Expectation("5", "5", "5")),
            Pair(DataEntry.DecimalNumberData(5.0), Expectation("5.0", "5.0", "5.0")),
            Pair(DataEntry.BooleanData(true), Expectation("true", "true", "true")),
            Pair(DataEntry.StringData("Hello world"), Expectation("\"Hello world\"", "\"Hello world\"", "\\\"Hello world\\\"")),
            Pair(DataEntry.ArrayData(listOf(1, 2, 3).map { DataEntry.NonDecimalNumberData(it) }), Expectation("[1, 2, 3]", "[1, 2, 3]", "[1, 2, 3]")),
            Pair(
                DataEntry.ObjectData(
                    listOf(
                        "name" to DataEntry.StringData("John Doe"),
                        "age" to DataEntry.NonDecimalNumberData(18)
                    )
                ),
                Expectation(
                    "{name: \"John Doe\", age: 18}",
                    "{name: \"John Doe\", age: 18}",
                    "{name: \\\"John Doe\\\", age: 18}"
                )
            ),
            Pair(DataEntry.EnumData(Type.SHORT), Expectation("SHORT", "SHORT", "SHORT"))
        )
        for ((node, expectation) in tests) {
            assertThat(node.print(PrintFormat.NORMAL), equalTo(expectation.normal))
            assertThat(node.print(PrintFormat.PRETTY), equalTo(expectation.pretty))
            assertThat(node.print(PrintFormat.JSON), equalTo(expectation.json))
        }
    }

    @Test
    fun escapesGraphQLStringCharacters() {
        val node = DataEntry.StringData("a\"b\\c\nd\te")
        assertThat(node.print(PrintFormat.NORMAL), equalTo("\"a\\\"b\\\\c\\nd\\te\""))
        assertThat(node.print(PrintFormat.JSON), equalTo("\\\"a\\\\\\\"b\\\\\\\\c\\\\nd\\\\te\\\""))
    }

    @Test
    fun escapesRemainingControlCharacters() {
        val node = DataEntry.StringData("\r\b\u000C\u0001\u007F\u0085")
        assertThat(node.print(PrintFormat.NORMAL), equalTo("\"\\r\\b\\f\\u0001\\u007F\\u0085\""))
        assertThat(node.print(PrintFormat.JSON), equalTo("\\\"\\\\r\\\\b\\\\f\\\\u0001\\\\u007F\\\\u0085\\\""))
    }
}
