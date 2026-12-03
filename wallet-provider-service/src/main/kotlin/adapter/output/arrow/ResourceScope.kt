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
package eu.europa.ec.eudi.walletprovider.adapter.output.arrow

import arrow.continuations.ktor.server
import arrow.fx.coroutines.ResourceScope
import eu.europa.ec.eudi.walletprovider.config.ServerConfiguration
import io.ktor.server.application.*
import io.ktor.server.cio.*
import io.ktor.server.engine.*
import kotlinx.coroutines.runBlocking

@IgnorableReturnValue
internal suspend fun ResourceScope.server(
    config: ServerConfiguration,
    module: suspend Application.() -> Unit,
): EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration> {
    System.setProperty("io.ktor.server.engine.ShutdownHook", "false")
    return server(
        factory = CIO,
        port = config.port.value.toInt(),
        preWait = config.preWait.value,
        grace = config.grace.value,
        timeout = config.timeout.value,
    ) {
        runBlocking {
            module()
        }
    }
}
