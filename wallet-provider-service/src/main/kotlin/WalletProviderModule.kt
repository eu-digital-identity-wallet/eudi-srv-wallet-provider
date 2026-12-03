/*
 * Copyright (c) 2025-2026 European Commission
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package eu.europa.ec.eudi.walletprovider

import eu.europa.ec.eudi.walletprovider.adapter.input.web.challenge.ChallengeRoutes
import eu.europa.ec.eudi.walletprovider.adapter.input.web.keyattestation.KeyAttestationRoutes
import eu.europa.ec.eudi.walletprovider.adapter.input.web.metadata.MetadataRoutes
import eu.europa.ec.eudi.walletprovider.adapter.input.web.walletinstanceattestation.WalletInstanceAttestationRoutes
import eu.europa.ec.eudi.walletprovider.config.SwaggerUiConfiguration
import eu.europa.ec.eudi.walletprovider.config.WalletProviderConfiguration
import eu.europa.ec.eudi.walletprovider.domain.time.Clock
import io.ktor.client.*
import io.ktor.http.CacheControl.*
import io.ktor.http.content.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.cachingheaders.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.forwardedheaders.*
import io.ktor.server.plugins.swagger.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.Json

internal object WalletProviderModule {
    context(application: Application)
    suspend fun configure(
        config: WalletProviderConfiguration,
        clock: Clock,
        httpClient: HttpClient,
    ) {
        val context = WalletProviderContext(config, clock, httpClient)

        configureServerPlugins(config.swaggerUi)
        context {
            ChallengeRoutes.configure()
            WalletInstanceAttestationRoutes.configure()
            KeyAttestationRoutes.configure()
            MetadataRoutes.configure()
        }
    }
}

context(application: Application)
private fun configureServerPlugins(swaggerUiConfiguration: SwaggerUiConfiguration) {
    with(application) {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    prettyPrint = true
                },
            )
        }

        install(CachingHeaders) {
            options { _, _ ->
                CachingOptions(NoStore(Visibility.Private))
            }
        }

        install(XForwardedHeaders)
        install(ForwardedHeaders)

        install(CORS) {
            allowOrigins { true }
            allowNonSimpleContentTypes = true
        }

        routing {
            swaggerUI(
                path = swaggerUiConfiguration.path.value,
                swaggerFile = "openapi/openapi.json",
            )
            get("/") {
                call.respondRedirect(swaggerUiConfiguration.path.value)
            }
        }
    }
}
