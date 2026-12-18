/*
 * Copyright 2026 Ritense BV, the Netherlands.
 *
 * Licensed under EUPL, Version 1.2 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.ritense.valtimoplugins.graphql.plugin

import com.ritense.plugin.annotation.Plugin
import com.ritense.plugin.annotation.PluginAction
import com.ritense.plugin.annotation.PluginActionProperty
import com.ritense.plugin.annotation.PluginEvent
import com.ritense.plugin.annotation.PluginProperty
import com.ritense.plugin.domain.EventType
import com.ritense.processlink.domain.ActivityTypeWithEventName.SERVICE_TASK_START
import com.ritense.valtimo.contract.json.LegacyJsonNodes
import com.ritense.valtimoplugins.graphql.auth.AuthType
import com.ritense.valtimoplugins.graphql.auth.GraphQLAuthentication
import com.ritense.valtimoplugins.graphql.auth.InvalidPluginPropertyException
import com.ritense.valtimoplugins.graphql.auth.OAuth2Authentication
import com.ritense.valtimoplugins.graphql.client.GraphQLClient
import com.ritense.valueresolver.ValueResolverService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.operaton.bpm.engine.delegate.DelegateExecution
import org.springframework.web.client.HttpStatusCodeException
import tools.jackson.core.type.TypeReference
import tools.jackson.module.kotlin.jacksonObjectMapper

private val logger = KotlinLogging.logger {}

/**
 * GraphQL plugin for executing GraphQL queries on a configured GraphQL endpoint.
 * Note that the key in the @Plugin annotation must be unique, and
 * should be equal to the pluginId in the plugin's frontend configuration.
 */
@Plugin(
    key = "graphql-plugin",
    title = "GraphQL Plugin",
    description = "Execute GraphQL queries on a configured GraphQL endpoint.",
)
open class GraphQLPlugin(
    private val graphqlClient: GraphQLClient,
    private val valueResolver: ValueResolverService,
) {
    private val objectMapper = jacksonObjectMapper()

    @PluginProperty(key = "graphqlUrl", secret = false)
    lateinit var graphqlUrl: String

    /** Null for configurations created before 1.3.0, see [GraphQLAuthentication.of]. */
    @PluginProperty(key = "authType", required = false, secret = false)
    var authType: AuthType? = null

    @PluginProperty(key = "tokenUrl", required = false, secret = false)
    var tokenUrl: String? = null

    @PluginProperty(key = "clientId", required = false, secret = false)
    var clientId: String? = null

    @PluginProperty(key = "clientSecret", required = false, secret = true)
    var clientSecret: String? = null

    @PluginProperty(key = "tenantId", required = false, secret = false)
    var tenantId: String? = null

    @PluginProperty(key = "resourceUri", required = false, secret = false)
    var resourceUri: String? = null

    @PluginProperty(key = "privateKey", required = false, secret = true)
    var privateKey: String? = null

    @PluginProperty(key = "certificate", required = false, secret = false)
    var certificate: String? = null

    /** Base URL for the rest-post action; the action only adds a path, so the access token never leaves this host. */
    @PluginProperty(key = "restBaseUrl", required = false, secret = false)
    var restBaseUrl: String? = null

    @PluginEvent(invokedOn = [EventType.CREATE, EventType.UPDATE])
    open fun validateAuthentication() {
        authentication()
    }

    @PluginAction(
        key = "graphql-by-input",
        title = "GraphQL by Input",
        description = "Executes a GraphQL query and stores the result in given named process variable",
        activityTypes = [SERVICE_TASK_START],
    )
    open fun graphQlByInput(
        execution: DelegateExecution,
        @PluginActionProperty query: String,
        @PluginActionProperty variables: String?,
        @PluginActionProperty resultProcessVariableName: String,
    ) {
        logger.info { "Executing GraphQL query at $graphqlUrl" }
        val data =
            graphqlClient.executeGraphQlQuery(
                graphqlUrl,
                query,
                parseVariables(execution, variables),
                authentication(),
            )
        execution.setVariable(resultProcessVariableName, data)
    }

    @PluginAction(
        key = "rest-post",
        title = "REST POST",
        description =
            "POSTs a JSON body to a path of the REST base URL and stores the response in given named process variable",
        activityTypes = [SERVICE_TASK_START],
    )
    open fun restPost(
        execution: DelegateExecution,
        @PluginActionProperty path: String,
        @PluginActionProperty body: String?,
        @PluginActionProperty resultProcessVariableName: String,
        @PluginActionProperty handledStatusCodes: String? = null,
    ) {
        val handled = parseStatusCodes(handledStatusCodes)
        val authentication =
            authentication() as? OAuth2Authentication
                ?: throw InvalidPluginPropertyException(
                    "authType",
                    "rest-post requires CLIENT_SECRET or PRIVATE_KEY_JWT",
                )
        val baseUrl =
            restBaseUrl?.takeIf { it.isNotBlank() }?.trimEnd('/')
                ?: throw InvalidPluginPropertyException("restBaseUrl", "is required for rest-post")
        require(!path.contains("://")) { "path must be relative to restBaseUrl, got $path" }
        val url = "$baseUrl/${path.trimStart('/')}"
        logger.info { "Executing REST POST at $url" }
        val result =
            try {
                graphqlClient.post(url, resolveBody(execution, body), authentication)
            } catch (e: HttpStatusCodeException) {
                if (e.statusCode.value() !in handled) throw e
                // Stored instead of thrown: a BpmnError from this start listener would not reach a boundary event.
                logger.info { "REST POST at $url returned handled status ${e.statusCode.value()}" }
                mapOf("status" to e.statusCode.value(), "body" to parseErrorBody(e.responseBodyAsString))
            }
        execution.setVariable(resultProcessVariableName, result)
    }

    private fun parseStatusCodes(value: String?): Set<Int> =
        value
            .orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map {
                it.toIntOrNull()?.takeIf { code -> code in 400..599 }
                    ?: throw IllegalArgumentException(
                        "handledStatusCodes must be comma-separated HTTP error codes (400-599), got '$it'",
                    )
            }.toSet()

    private fun parseErrorBody(body: String): Any? =
        if (body.isBlank()) null else runCatching { objectMapper.readValue(body, Any::class.java) }.getOrDefault(body)

    /** Properties of other auth types are ignored, because Valtimo keeps stored secrets when the UI clears them. */
    private fun authentication() =
        GraphQLAuthentication.of(
            authType,
            tokenUrl,
            tenantId,
            clientId,
            clientSecret,
            privateKey,
            certificate,
            resourceUri,
        )

    private fun parseVariables(
        execution: DelegateExecution,
        variables: String?,
    ): Map<String, Any?> =
        if (!variables.isNullOrBlank()) {
            val variableMap: Map<String, Any> =
                objectMapper.readValue(
                    variables,
                    object : TypeReference<Map<String, Any>>() {},
                )
            val requestedValues =
                variableMap.values.filterIsInstance<String>().filter {
                    valueResolver.supportsValue(
                        it,
                    )
                }
            val resolvedValues = valueResolver.resolveValues(execution.processInstanceId, execution, requestedValues)
            // Process variables hold Jackson 2 nodes
            variableMap.mapValues { (_, value) ->
                if (value in resolvedValues) LegacyJsonNodes.toJackson3(resolvedValues[value]) else value
            }
        } else {
            emptyMap()
        }

    /** Like [parseVariables], but resolves placeholders at any depth, because REST bodies are usually nested. */
    private fun resolveBody(
        execution: DelegateExecution,
        body: String?,
    ): Any? {
        if (body.isNullOrBlank()) return null
        val tree: Any = objectMapper.readValue(body, Any::class.java)
        val placeholders = mutableListOf<String>()

        fun collect(value: Any?): Unit =
            when (value) {
                is Map<*, *> -> value.values.forEach(::collect)
                is List<*> -> value.forEach(::collect)
                is String -> if (valueResolver.supportsValue(value)) placeholders += value else Unit
                else -> Unit
            }
        collect(tree)
        if (placeholders.isEmpty()) return tree
        val resolved = valueResolver.resolveValues(execution.processInstanceId, execution, placeholders.distinct())

        fun replace(value: Any?): Any? =
            when (value) {
                is Map<*, *> -> value.mapValues { replace(it.value) }
                is List<*> -> value.map(::replace)
                else -> if (value in resolved) resolved[value] else value
            }
        return replace(tree)
    }
}
