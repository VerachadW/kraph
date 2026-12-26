package me.lazmaid.kraph.test

import com.natpryce.hamkrest.assertion.assertThat
import com.natpryce.hamkrest.equalTo
import me.lazmaid.kraph.Kraph
import org.junit.jupiter.api.Test

class RequestSpek {
    private val query = Kraph {
        query("GetUserId") {
            field("user", args = mapOf("name" to variable("name", "User", "{\"name\": \"UserName\"}"))) {
                field("id")
            }
        }
    }

    @Test
    fun printsTheEntireDocument() {
        assertThat(query.toRequestString(), equalTo("{\"query\": \"query GetUserId (\$name: User) { user (name: \$name) { id } }\", \"variables\": {\"name\": {\"name\": \"UserName\"}}, \"operationName\": \"GetUserId\"}"))
    }

    @Test
    fun printsJustTheQueryPortion() {
        assertThat(query.requestQueryString(), equalTo("query GetUserId (\$name: User) { user (name: \$name) { id } }"))
    }

    @Test
    fun printsTheVariableMap() {
        assertThat(query.requestVariableString(), equalTo("{\"name\": {\"name\": \"UserName\"}}"))
    }

    @Test
    fun printsTheOperationName() {
        assertThat(query.requestOperationName(), equalTo("GetUserId"))
    }

    @Test
    fun jsonEscapesQuotesInTheRequestQuery() {
        val withString = Kraph {
            query {
                field("user", args = mapOf("name" to "A \"quoted\" value")) {
                    field("id")
                }
            }
        }
        assertThat(
            withString.toRequestString(),
            equalTo("{\"query\": \"query { user (name: \\\"A \\\\\\\"quoted\\\\\\\" value\\\") { id } }\", \"variables\": null, \"operationName\": null}")
        )
    }

    @Test
    fun jsonEscapesOperationName() {
        val named = Kraph {
            query("op\"\n") {
                field("id")
            }
        }
        assertThat(
            named.toRequestString(),
            equalTo("{\"query\": \"query op\\\"\\n { id }\", \"variables\": null, \"operationName\": \"op\\\"\\n\"}")
        )
    }
}
