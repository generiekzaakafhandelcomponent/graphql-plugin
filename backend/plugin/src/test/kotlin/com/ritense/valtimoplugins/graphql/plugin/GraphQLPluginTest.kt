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

import com.ritense.valtimoplugins.graphql.auth.AuthType
import com.ritense.valtimoplugins.graphql.auth.ClientSecretAuthentication
import com.ritense.valtimoplugins.graphql.auth.InvalidPluginPropertyException
import com.ritense.valtimoplugins.graphql.auth.NoAuthentication
import com.ritense.valtimoplugins.graphql.client.GraphQLClient
import com.ritense.valueresolver.ValueResolverService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.operaton.bpm.engine.delegate.DelegateExecution
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.HttpServerErrorException

internal class GraphQLPluginTest {
    private lateinit var graphqlClient: GraphQLClient
    private lateinit var valueResolver: ValueResolverService
    private lateinit var execution: DelegateExecution
    private lateinit var plugin: GraphQLPlugin

    @BeforeEach
    fun setUp() {
        graphqlClient = mock()
        valueResolver = mock()
        execution = mock()
        whenever(execution.processInstanceId).thenReturn(PROCESS_INSTANCE_ID)

        plugin = GraphQLPlugin(graphqlClient, valueResolver)
        plugin.graphqlUrl = "http://graphql.example.com/graphql"
    }

    @Test
    fun `should replace supported string values with resolved values`() {
        whenever(valueResolver.supportsValue("pv:caseId")).thenReturn(true)
        whenever(valueResolver.resolveValues(PROCESS_INSTANCE_ID, execution, listOf("pv:caseId")))
            .thenReturn(mapOf("pv:caseId" to "123"))

        val variables = executeAndCaptureVariables("""{"id": "pv:caseId"}""")

        assertEquals(mapOf("id" to "123"), variables)
    }

    @Test
    fun `should keep unsupported and non-string values unchanged`() {
        whenever(valueResolver.supportsValue("pv:caseId")).thenReturn(true)
        whenever(valueResolver.supportsValue("https://example.com")).thenReturn(false)
        whenever(valueResolver.resolveValues(PROCESS_INSTANCE_ID, execution, listOf("pv:caseId")))
            .thenReturn(mapOf("pv:caseId" to "123"))

        val variables =
            executeAndCaptureVariables(
                """{"id": "pv:caseId", "url": "https://example.com", "limit": 10, "filter": {"name": "pv:caseId"}}""",
            )

        assertEquals(
            mapOf(
                "id" to "123",
                "url" to "https://example.com",
                "limit" to 10,
                "filter" to mapOf("name" to "pv:caseId"),
            ),
            variables,
        )
    }

    @Test
    fun `should keep supported value unchanged when it is not resolved`() {
        whenever(valueResolver.supportsValue("pv:unknown")).thenReturn(true)
        whenever(valueResolver.resolveValues(PROCESS_INSTANCE_ID, execution, listOf("pv:unknown")))
            .thenReturn(emptyMap())

        val variables = executeAndCaptureVariables("""{"id": "pv:unknown"}""")

        assertEquals(mapOf("id" to "pv:unknown"), variables)
    }

    @Test
    fun `should pass null when value resolves to null`() {
        whenever(valueResolver.supportsValue("pv:empty")).thenReturn(true)
        whenever(valueResolver.resolveValues(PROCESS_INSTANCE_ID, execution, listOf("pv:empty")))
            .thenReturn(mapOf("pv:empty" to null))

        val variables = executeAndCaptureVariables("""{"id": "pv:empty"}""")

        assertEquals(mapOf("id" to null), variables)
    }

    @Test
    fun `should pass empty variables without resolving when variables are blank`() {
        val variables = executeAndCaptureVariables(" ")

        assertEquals(emptyMap<String, Any?>(), variables)
        verify(valueResolver, never()).resolveValues(any<String>(), any(), any())
    }

    @Test
    fun `should pass OAuth2 client credentials when they are configured`() {
        plugin.tokenUrl = "http://auth.example.com/token"
        plugin.clientId = "client-id"
        plugin.clientSecret = "client-secret"

        plugin.graphQlByInput(execution, QUERY, null, "result")

        verify(graphqlClient).executeGraphQlQuery(
            "http://graphql.example.com/graphql",
            QUERY,
            emptyMap(),
            ClientSecretAuthentication("http://auth.example.com/token", "client-id", "client-secret"),
        )
    }

    @Test
    fun `should not pass OAuth2 client credentials when they are not configured`() {
        plugin.graphQlByInput(execution, QUERY, null, "result")

        verify(
            graphqlClient,
        ).executeGraphQlQuery("http://graphql.example.com/graphql", QUERY, emptyMap(), NoAuthentication)
    }

    @Test
    fun `should ignore client secret when token url and client id are not configured`() {
        plugin.clientSecret = "client-secret"

        plugin.graphQlByInput(execution, QUERY, null, "result")

        verify(
            graphqlClient,
        ).executeGraphQlQuery("http://graphql.example.com/graphql", QUERY, emptyMap(), NoAuthentication)
    }

    @Test
    fun `should fail when OAuth2 client credentials are incomplete`() {
        plugin.tokenUrl = "http://auth.example.com/token"
        plugin.clientId = "client-id"

        assertThrows<InvalidPluginPropertyException> { plugin.graphQlByInput(execution, QUERY, null, "result") }
        verify(graphqlClient, never()).executeGraphQlQuery(any(), any(), any(), any())
    }

    @Test
    fun `should validate authentication properties on save`() {
        plugin.authType = AuthType.PRIVATE_KEY_JWT
        plugin.tenantId = "not-a-guid"

        val e = assertThrows<InvalidPluginPropertyException> { plugin.validateAuthentication() }

        assertEquals("privateKey", e.property)
    }

    @Test
    fun `rest-post should resolve nested placeholders and post to the path under the base url`() {
        configureOAuth2()
        plugin.restBaseUrl = "https://api.example.com/"
        whenever(valueResolver.supportsValue(any())).thenAnswer { (it.arguments[0] as String).startsWith("pv:") }
        whenever(valueResolver.resolveValues(PROCESS_INSTANCE_ID, execution, listOf("pv:caseId", "pv:tag")))
            .thenReturn(mapOf("pv:caseId" to "123", "pv:tag" to "urgent"))
        whenever(graphqlClient.post(any(), any(), any())).thenReturn(mapOf("ok" to true))

        plugin.restPost(
            execution,
            "/cases",
            """{"case": {"id": "pv:caseId", "tags": ["pv:tag", "fixed"], "count": 2}, "ref": "pv:caseId"}""",
            "result",
        )

        verify(graphqlClient).post(
            "https://api.example.com/cases",
            mapOf("case" to mapOf("id" to "123", "tags" to listOf("urgent", "fixed"), "count" to 2), "ref" to "123"),
            OAUTH2,
        )
        verify(execution).setVariable("result", mapOf("ok" to true))
    }

    @Test
    fun `rest-post should store status and parsed body of a handled error status`() {
        configureOAuth2()
        plugin.restBaseUrl = "https://api.example.com"
        whenever(graphqlClient.post(any(), anyOrNull(), any())).thenThrow(
            HttpClientErrorException.create(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "",
                HttpHeaders.EMPTY,
                """{"error": "invalid"}""".toByteArray(),
                null,
            ),
        )

        plugin.restPost(execution, "/cases", null, "result", " 409, 422 ")

        verify(execution).setVariable("result", mapOf("status" to 422, "body" to mapOf("error" to "invalid")))
    }

    @Test
    fun `rest-post should store a non-json error body as text`() {
        configureOAuth2()
        plugin.restBaseUrl = "https://api.example.com"
        whenever(graphqlClient.post(any(), anyOrNull(), any())).thenThrow(
            HttpServerErrorException.create(
                HttpStatus.SERVICE_UNAVAILABLE,
                "",
                HttpHeaders.EMPTY,
                "down".toByteArray(),
                null,
            ),
        )

        plugin.restPost(execution, "/cases", null, "result", "503")

        verify(execution).setVariable("result", mapOf("status" to 503, "body" to "down"))
    }

    @Test
    fun `rest-post should rethrow an error status that is not handled`() {
        configureOAuth2()
        plugin.restBaseUrl = "https://api.example.com"
        whenever(
            graphqlClient.post(any(), anyOrNull(), any()),
        ).thenThrow(HttpClientErrorException(HttpStatus.BAD_REQUEST))

        val e = assertThrows<HttpClientErrorException> { plugin.restPost(execution, "/cases", null, "result", "422") }

        assertEquals(HttpStatus.BAD_REQUEST, e.statusCode)
        verify(execution, never()).setVariable(any(), any())
    }

    @Test
    fun `rest-post should refuse invalid handled status codes before posting`() {
        configureOAuth2()
        plugin.restBaseUrl = "https://api.example.com"

        val e =
            assertThrows<IllegalArgumentException> { plugin.restPost(execution, "/cases", null, "result", "422,abc") }

        assertEquals("handledStatusCodes must be comma-separated HTTP error codes (400-599), got 'abc'", e.message)
        verify(graphqlClient, never()).post(any(), any(), any())
    }

    @Test
    fun `rest-post should post null body when body is blank`() {
        configureOAuth2()
        plugin.restBaseUrl = "https://api.example.com"

        plugin.restPost(execution, "cases", " ", "result")

        verify(graphqlClient).post("https://api.example.com/cases", null, OAUTH2)
    }

    @Test
    fun `rest-post should fail without OAuth2 authentication`() {
        plugin.restBaseUrl = "https://api.example.com"

        val e = assertThrows<InvalidPluginPropertyException> { plugin.restPost(execution, "/cases", null, "result") }

        assertEquals("authType", e.property)
        verify(graphqlClient, never()).post(any(), any(), any())
    }

    @Test
    fun `rest-post should fail without base url`() {
        configureOAuth2()

        val e = assertThrows<InvalidPluginPropertyException> { plugin.restPost(execution, "/cases", null, "result") }

        assertEquals("restBaseUrl", e.property)
    }

    @Test
    fun `rest-post should refuse an absolute url as path so the token stays on the base url host`() {
        configureOAuth2()
        plugin.restBaseUrl = "https://api.example.com"

        assertThrows<IllegalArgumentException> {
            plugin.restPost(
                execution,
                "https://evil.example.com/x",
                null,
                "result",
            )
        }
        verify(graphqlClient, never()).post(any(), any(), any())
    }

    private fun configureOAuth2() {
        plugin.tokenUrl = OAUTH2.tokenUrl
        plugin.clientId = OAUTH2.clientId
        plugin.clientSecret = OAUTH2.clientSecret
    }

    private fun executeAndCaptureVariables(variables: String?): Map<String, Any?> {
        plugin.graphQlByInput(execution, QUERY, variables, "result")

        val captor = argumentCaptor<Map<String, Any?>>()
        verify(
            graphqlClient,
        ).executeGraphQlQuery(
            eq("http://graphql.example.com/graphql"),
            eq(QUERY),
            captor.capture(),
            eq(NoAuthentication),
        )
        return captor.firstValue
    }

    companion object {
        private const val PROCESS_INSTANCE_ID = "process-instance-id"
        private const val QUERY = "query { cases { id } }"
        private val OAUTH2 = ClientSecretAuthentication("http://auth.example.com/token", "client-id", "client-secret")
    }
}
