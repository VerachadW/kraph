package me.lazmaid.kraph.test

import com.natpryce.hamkrest.assertion.assertThat
import com.natpryce.hamkrest.equalTo
import me.lazmaid.kraph.Kraph
import org.junit.jupiter.api.Test

class RequestTest {
    private val query = Kraph {
        query("GetUserId") {
            field("user", args = mapOf("name" to variable("name", "User", "{\"name\": \"UserName\"}"))) {
                field("id")
            }
        }
    }

    @Test
    fun toRequestStringPrintsTheEntireDocument() {
        assertThat(query.toRequestString(), equalTo("{\"query\": \"query GetUserId (\$name: User) { user (name: \$name) { id } }\", \"variables\": {\"name\": {\"name\": \"UserName\"}}, \"operationName\": \"GetUserId\"}"))
    }

    @Test
    fun requestQueryStringPrintsJustTheQuery() {
        assertThat(query.requestQueryString(), equalTo("query GetUserId (\$name: User) { user (name: \$name) { id } }"))
    }

    @Test
    fun requestVariableStringPrintsVariables() {
        assertThat(query.requestVariableString(), equalTo("{\"name\": {\"name\": \"UserName\"}}"))
    }

    @Test
    fun requestOperationNamePrintsTheQueryName() {
        assertThat(query.requestOperationName(), equalTo("GetUserId"))
    }
}
