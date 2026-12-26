package me.lazmaid.kraph.lang

/**
 * Created by VerachadW on 10/2/2016 AD.
 */

internal class Document(internal val operation: Operation, internal val variables: Variables) : GraphQLNode() {
    override fun print(
        format: PrintFormat,
        previousLevel: Int
    ): String {
        val operationNamePart = operation.name?.let { "\"${it.jsonEscaped()}\"" }
        val variablesPart = variables.takeUnless { it.isEmpty() }?.run { print(PrintFormat.JSON, previousLevel) }
        val queryPart = operation.print(PrintFormat.NORMAL, previousLevel).jsonEscaped()
        return "{\"query\": \"$queryPart\", \"variables\": $variablesPart, \"operationName\": $operationNamePart}"
    }
}
