package me.lazmaid.kraph.test

import com.natpryce.hamkrest.Matcher
import com.natpryce.hamkrest.assertion.assertThat
import com.natpryce.hamkrest.equalTo
import com.natpryce.hamkrest.isA
import com.natpryce.hamkrest.throws
import me.lazmaid.kraph.Kraph
import me.lazmaid.kraph.NoFieldsInSelectionSetException
import me.lazmaid.kraph.NoSuchFragmentException
import me.lazmaid.kraph.lang.OperationType
import me.lazmaid.kraph.lang.relay.CursorConnection
import me.lazmaid.kraph.lang.relay.PageInfo
import org.junit.jupiter.api.Test

class BuilderTest {
    @Test
    fun sampleQueryHasExpectedShapeAndPrints() {
        val query = Kraph {
            query("getAllNotes") {
                fieldObject("notes") {
                    field("id")
                    field("content")
                    fieldObject("author") {
                        field("name")
                        field("email")
                    }
                    field("avatarUrl", args = mapOf("size" to 100))
                }
            }
        }
        assertThat(query.document.operation.type, isA(equalTo(OperationType.QUERY)))
        assertThat(query.document.operation.selectionSet.fields.size, equalTo(1))
        assertThat(query.document.operation.selectionSet.fields[0].name, equalTo("notes"))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields.size, equalTo(4))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[0].name, equalTo("id"))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[1].name, equalTo("content"))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[2].name, equalTo("author"))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[3].name, equalTo("avatarUrl"))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[3].arguments!!.args["size"] as Int, equalTo(100))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[2].selectionSet!!.fields.size, equalTo(2))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[2].selectionSet!!.fields[0].name, equalTo("name"))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[2].selectionSet!!.fields[1].name, equalTo("email"))
        assertThat(query.toRequestString(), equalTo("{\"query\": \"query getAllNotes { notes { id content author { name email } avatarUrl (size: 100) } }\", \"variables\": null, \"operationName\": \"getAllNotes\"}"))
        assertThat(query.toGraphQueryString(), equalTo("query getAllNotes {\n  notes {\n    id\n    content\n    author {\n      name\n      email\n    }\n    avatarUrl (size: 100)\n  }\n}"))
    }

    @Test
    fun sampleQueryWithAliasesPrints() {
        val query = Kraph {
            query("getAllNotes") {
                fieldObject("notes", alias = "aliasedNotes") {
                    field("id", alias = "aliasedId")
                }
            }
        }
        assertThat(
            query.toRequestString(),
            equalTo(
                "{\"query\": \"query getAllNotes { aliasedNotes: notes { aliasedId: id } }\", \"variables\": null, \"operationName\": \"getAllNotes\"}"
            )
        )
    }

    @Test
    fun emptyQuerySelectionSetIsAllowed() {
        val query = Kraph {
            query { }
        }
        assertThat(query.document.operation.selectionSet.fields.size, equalTo(0))
        assertThat(query.requestQueryString(), equalTo("query {  }"))
    }

    @Test
    fun emptyObjectSelectionSetIsAllowed() {
        val query = Kraph {
            query {
                fieldObject("test") { }
            }
        }
        assertThat(query.requestQueryString(), equalTo("query { test {  } }"))
    }

    @Test
    fun sampleMutationHasExpectedShape() {
        val query = Kraph {
            mutation {
                func("registerUser", args = mapOf("email" to "abcd@efgh.com", "password" to "abcd1234", "age" to 30)) {
                    field("id")
                    field("token")
                }
            }
        }
        assertThat(query.document.operation.type, isA(equalTo(OperationType.MUTATION)))
        assertThat(query.document.operation.selectionSet.fields.size, equalTo(1))
        assertThat(query.document.operation.selectionSet.fields[0].name, equalTo("registerUser"))
        assertThat(query.document.operation.selectionSet.fields[0].arguments!!.args.entries.size, equalTo(3))
        assertThat(query.document.operation.selectionSet.fields[0].arguments!!.args["email"] as String, equalTo("abcd@efgh.com"))
        assertThat(query.document.operation.selectionSet.fields[0].arguments!!.args["password"] as String, equalTo("abcd1234"))
        assertThat(query.document.operation.selectionSet.fields[0].arguments!!.args["age"] as Int, equalTo(30))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields.size, equalTo(2))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[0].name, equalTo("id"))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[1].name, equalTo("token"))
    }

    @Test
    fun sampleMutationWithAliasPrints() {
        val query = Kraph {
            mutation {
                func("registerUser", alias = "aliasedRegisterUser", args = mapOf("email" to "abcd@efgh.com")) {
                    field("id")
                }
            }
        }
        assertThat(
            query.toRequestString(),
            equalTo(
                "{\"query\": \"mutation { aliasedRegisterUser: registerUser (input: { email: \\\"abcd@efgh.com\\\" }) { id } }\", \"variables\": null, \"operationName\": null}"
            )
        )
    }

    @Test
    fun emptyMutationSelectionSetIsAllowed() {
        val query = Kraph {
            mutation { }
        }
        assertThat(query.requestQueryString(), equalTo("mutation {  }"))
    }

    @Test
    fun cursorConnectionFirstAfterKeepsCustomField() {
        val query = Kraph {
            query {
                cursorConnection("users", first = 10, after = "a1") {
                    edges {
                        node {
                            field("id")
                        }
                        field("custom")
                    }
                }
            }
        }
        assertThat(query.document.operation.selectionSet.fields[0] is CursorConnection, equalTo(true))
        assertThat(query.document.operation.selectionSet.fields[0].arguments!!.args["first"] as Int, equalTo(10))
        assertThat(query.document.operation.selectionSet.fields[0].arguments!!.args["after"] as String, equalTo("a1"))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[0].selectionSet!!.fields[1].name, equalTo("custom"))
    }

    @Test
    fun cursorConnectionLastBeforeKeepsPageInfo() {
        val query = Kraph {
            query {
                cursorConnection("users", last = 10, before = "a2") {
                    edges {
                        node {
                            field("id")
                        }
                    }
                    pageInfo {
                        field("hasNextPage")
                    }
                    field("custom")
                }
            }
        }
        assertThat(query.document.operation.selectionSet.fields[0] is CursorConnection, equalTo(true))
        assertThat(query.document.operation.selectionSet.fields[0].arguments!!.args["last"] as Int, equalTo(10))
        assertThat(query.document.operation.selectionSet.fields[0].arguments!!.args["before"] as String, equalTo("a2"))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[2].name, equalTo("custom"))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[1] is PageInfo, equalTo(true))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[1].selectionSet!!.fields[0].name, equalTo("hasNextPage"))
    }

    @Test
    fun cursorConnectionWithoutArgumentsThrows() {
        assertThat({
            Kraph {
                query {
                    cursorConnection("users") {
                        edges {
                            node {
                                field("title")
                            }
                        }
                    }
                }
            }
        }, throws<IllegalArgumentException>(cursorEmptyArgumentsMessageMatcher))
    }

    @Test
    fun pageInfoWithoutHasNextOrPreviousThrows() {
        assertThat({
            Kraph {
                query {
                    cursorConnection("users", first = 10) {
                        edges {
                            node {
                                field("title")
                            }
                        }
                        pageInfo {
                            field("nextPage")
                        }
                    }
                }
            }
        }, throws<NoFieldsInSelectionSetException>(pageInfoNoValidFieldMessageMatcher))
    }

    @Test
    fun missingFragmentThrows() {
        assertThat({
            Kraph {
                query {
                    fieldObject("user") {
                        fragment("FakeFragment")
                    }
                }
            }
        }, throws<NoSuchFragmentException>(noSuchFragmentMessageMatcher))
    }

    @Test
    fun definedFragmentExpandsFields() {
        Kraph.defineFragment("UserFragment") {
            field("name")
            field("email")
        }
        val query = Kraph {
            query {
                fieldObject("user") {
                    fragment("UserFragment")
                }
            }
        }
        assertThat(query.document.operation.selectionSet.fields[0].name, equalTo("user"))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[0].name, equalTo("name"))
        assertThat(query.document.operation.selectionSet.fields[0].selectionSet!!.fields[1].name, equalTo("email"))
    }

    @Test
    fun stringArgumentEscapesQuotesAndBackslash() {
        val query = Kraph {
            query {
                field("user", args = mapOf("name" to "say \"hi\"\\"))
            }
        }
        assertThat(query.requestQueryString(), equalTo("query { user (name: \"say \\\"hi\\\"\\\\\") }"))
        assertThat(
            query.toRequestString(),
            equalTo("{\"query\": \"query { user (name: \\\"say \\\\\\\"hi\\\\\\\"\\\\\\\\\\\") }\", \"variables\": null, \"operationName\": null}")
        )
    }
}

val cursorEmptyArgumentsMessageMatcher = Matcher(Exception::checkExceptionMessage, "There must be at least 1 argument for Cursor Connection")
val pageInfoNoValidFieldMessageMatcher = Matcher(Exception::checkExceptionMessage, "Selection Set must contain hasNextPage and/or hasPreviousPage field")
val noSuchFragmentMessageMatcher = Matcher(Exception::checkExceptionMessage, "No fragment named \"FakeFragment\" has been defined.")

fun Exception.checkExceptionMessage(message: String) = this.message == message
