package me.lazmaid.kraph.test

import com.natpryce.hamkrest.assertion.assertThat
import com.natpryce.hamkrest.equalTo
import me.lazmaid.kraph.lang.Argument
import me.lazmaid.kraph.lang.Document
import me.lazmaid.kraph.lang.Field
import me.lazmaid.kraph.lang.Operation
import me.lazmaid.kraph.lang.OperationType
import me.lazmaid.kraph.lang.PrintFormat
import me.lazmaid.kraph.lang.SelectionSet
import me.lazmaid.kraph.lang.Variables
import me.lazmaid.kraph.lang.relay.InputArgument
import me.lazmaid.kraph.lang.relay.Mutation
import org.junit.jupiter.api.Test

class GraphQLPrintTest {
    data class Expectation(val normal: String, val pretty: String, val json: String)

    @Test
    fun argumentPrintsInAllFormats() {
        val tests = listOf(
            Triple(mapOf("id" to 1), "a single number argument", Expectation("(id: 1)", "(id: 1)", "(id: 1)")),
            Triple(mapOf("money" to 123.45), "a single decimal argument", Expectation("(money: 123.45)", "(money: 123.45)", "(money: 123.45)")),
            Triple(mapOf("isCancel" to false), "a single boolean argument", Expectation("(isCancel: false)", "(isCancel: false)", "(isCancel: false)")),
            Triple(
                mapOf("id" to 1, "title" to "Kraph"),
                "a number and a string argument",
                Expectation("(id: 1, title: \"Kraph\")", "(id: 1, title: \"Kraph\")", "(id: 1, title: \\\"Kraph\\\")")
            ),
            Triple(
                mapOf("user" to mapOf("name" to "John Doe", "email" to "john.doe@test.com")),
                "an object argument",
                Expectation(
                    "(user: {name: \"John Doe\", email: \"john.doe@test.com\"})",
                    "(user: {name: \"John Doe\", email: \"john.doe@test.com\"})",
                    "(user: {name: \\\"John Doe\\\", email: \\\"john.doe@test.com\\\"})"
                )
            ),
            Triple(
                mapOf(
                    "users" to listOf(
                        mapOf("name" to "user1", "email" to "user1@test.com"),
                        mapOf("name" to "user2", "email" to "user2@test.com")
                    )
                ),
                "an array of objects argument",
                Expectation(
                    "(users: [{name: \"user1\", email: \"user1@test.com\"}, {name: \"user2\", email: \"user2@test.com\"}])",
                    "(users: [{name: \"user1\", email: \"user1@test.com\"}, {name: \"user2\", email: \"user2@test.com\"}])",
                    "(users: [{name: \\\"user1\\\", email: \\\"user1@test.com\\\"}, {name: \\\"user2\\\", email: \\\"user2@test.com\\\"}])"
                )
            ),
            Triple(mapOf("type" to Type.EMAIL), "a single enum argument", Expectation("(type: EMAIL)", "(type: EMAIL)", "(type: EMAIL)")),
            Triple(
                mapOf("user" to mapOf("name" to "John Doe", "email" to "john.doe@test.com", "type" to Type.EMAIL)),
                "an object argument with enum",
                Expectation(
                    "(user: {name: \"John Doe\", email: \"john.doe@test.com\", type: EMAIL})",
                    "(user: {name: \"John Doe\", email: \"john.doe@test.com\", type: EMAIL})",
                    "(user: {name: \\\"John Doe\\\", email: \\\"john.doe@test.com\\\", type: EMAIL})"
                )
            )
        )
        for ((args, _, expectation) in tests) {
            val arguments = Argument(args)
            assertThat(arguments.print(PrintFormat.NORMAL, 0), equalTo(expectation.normal))
            assertThat(arguments.print(PrintFormat.PRETTY, 0), equalTo(expectation.pretty))
            assertThat(arguments.print(PrintFormat.JSON, 0), equalTo(expectation.json))
        }
    }

    @Test
    fun selectionSetPrintsInAllFormats() {
        val tests = listOf(
            Triple(
                listOf(Field("id"), Field("title")),
                "two fields; id and title",
                Expectation("{ id title }", "{\n  id\n  title\n}", "{ id title }")
            ),
            Triple(
                listOf(Field("id"), Field("title"), Field("assignee", selectionSet = SelectionSet(listOf(Field("name"), Field("email"))))),
                "three fields; id, title, and assignee which contains name and email",
                Expectation(
                    "{ id title assignee { name email } }",
                    "{\n  id\n  title\n  assignee {\n    name\n    email\n  }\n}",
                    "{ id title assignee { name email } }"
                )
            ),
            Triple(
                emptyList<Field>(),
                "empty selection set",
                Expectation("{  }", "{\n\n}", "{  }")
            )
        )
        for ((fields, _, expectation) in tests) {
            val selectionSet = SelectionSet(fields)
            assertThat(selectionSet.print(PrintFormat.NORMAL, 0), equalTo(expectation.normal))
            assertThat(selectionSet.print(PrintFormat.PRETTY, 0), equalTo(expectation.pretty))
            assertThat(selectionSet.print(PrintFormat.JSON, 0), equalTo(expectation.json))
        }
    }

    @Test
    fun mutationPrintsInAllFormats() {
        val argNode = InputArgument(mapOf("email" to "abcd@efgh.com", "password" to "abcd1234", "type" to Type.EMAIL))
        val setNode = SelectionSet(listOf(Field("id"), Field("token")))
        val node = Mutation("RegisterUser", arguments = argNode, selectionSet = setNode)
        assertThat(node.print(PrintFormat.NORMAL, 0), equalTo("RegisterUser (input: { email: \"abcd@efgh.com\", password: \"abcd1234\", type: EMAIL }) { id token }"))
        assertThat(node.print(PrintFormat.PRETTY, 0), equalTo("RegisterUser (input: { email: \"abcd@efgh.com\", password: \"abcd1234\", type: EMAIL }) {\n  id\n  token\n}"))
        assertThat(node.print(PrintFormat.JSON, 0), equalTo("RegisterUser (input: { email: \\\"abcd@efgh.com\\\", password: \\\"abcd1234\\\", type: EMAIL }) { id token }"))
    }

    @Test
    fun fieldPrintsInAllFormats() {
        val tests = listOf(
            Triple(Field("id"), "name id", Expectation("id", "id", "id")),
            Triple(
                Field("avatarSize", arguments = Argument(mapOf("size" to 20))),
                "name avatarSize and size argument with value as 20",
                Expectation("avatarSize (size: 20)", "avatarSize (size: 20)", "avatarSize (size: 20)")
            ),
            Triple(
                Field("assignee", selectionSet = SelectionSet(listOf(Field("name"), Field("email")))),
                "name assignee and containing name and email",
                Expectation("assignee { name email }", "assignee {\n  name\n  email\n}", "assignee { name email }")
            ),
            Triple(
                Field("user", arguments = Argument(mapOf("id" to 10)), selectionSet = SelectionSet(listOf(Field("name"), Field("email")))),
                "name user and id argument with value as 10 and containing name and email",
                Expectation("user (id: 10) { name email }", "user (id: 10) {\n  name\n  email\n}", "user (id: 10) { name email }")
            )
        )
        for ((field, _, expectation) in tests) {
            assertThat(field.print(PrintFormat.NORMAL, 0), equalTo(expectation.normal))
            assertThat(field.print(PrintFormat.PRETTY, 0), equalTo(expectation.pretty))
            assertThat(field.print(PrintFormat.JSON, 0), equalTo(expectation.json))
        }
    }

    @Test
    fun operationAndDocumentPrint() {
        val tests = listOf(
            Triple(
                Operation(OperationType.QUERY, SelectionSet(listOf(Field("id")))),
                "type query and a field named id",
                Expectation("query { id }", "query {\n  id\n}", "query { id }")
            ),
            Triple(
                Operation(OperationType.QUERY, name = "getTask", selectionSet = SelectionSet(listOf(Field("id")))),
                "type query with name \"getTask\" and field id",
                Expectation("query getTask { id }", "query getTask {\n  id\n}", "query getTask { id }")
            ),
            Triple(
                Operation(OperationType.QUERY, name = "getTask", arguments = Argument(mapOf("id" to 1234)), selectionSet = SelectionSet(listOf(Field("title")))),
                "type query with name \"getTask\" and id(1234) as argument and field title",
                Expectation("query getTask (id: 1234) { title }", "query getTask (id: 1234) {\n  title\n}", "query getTask (id: 1234) { title }")
            ),
            Triple(
                Operation(OperationType.QUERY, name = "getTask", arguments = Argument(mapOf("id" to 1234, "type" to Type.EMAIL)), selectionSet = SelectionSet(listOf(Field("title")))),
                "type query with name \"getTask\" and id(1234), type(EMAIL) as argument and field title",
                Expectation(
                    "query getTask (id: 1234, type: EMAIL) { title }",
                    "query getTask (id: 1234, type: EMAIL) {\n  title\n}",
                    "query getTask (id: 1234, type: EMAIL) { title }"
                )
            )
        )
        for ((operation, _, expectation) in tests) {
            assertThat(operation.print(PrintFormat.NORMAL, 0), equalTo(expectation.normal))
            assertThat(operation.print(PrintFormat.PRETTY, 0), equalTo(expectation.pretty))
            assertThat(operation.print(PrintFormat.JSON, 0), equalTo(expectation.json))
            assertThat(
                Document(operation, Variables()).print(PrintFormat.NORMAL, 0),
                equalTo("{\"query\": \"${expectation.json}\", \"variables\": null, \"operationName\": ${operation.name?.let { "\"$it\"" } ?: "null"}}")
            )
        }
    }

    private enum class Type {
        EMAIL
    }
}
