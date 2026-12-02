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

import arrow.continuations.SuspendApp
import arrow.fx.coroutines.resourceScope
import eu.europa.ec.eudi.walletprovider.adapter.output.arrow.server
import eu.europa.ec.eudi.walletprovider.adapter.output.ktor.client.HttpClient
import eu.europa.ec.eudi.walletprovider.adapter.output.ktor.server.resource
import eu.europa.ec.eudi.walletprovider.config.WalletProviderConfiguration
import eu.europa.ec.eudi.walletprovider.domain.time.Clock
import kotlinx.coroutines.awaitCancellation

internal object WalletProviderApplication {
    fun run(
        config: WalletProviderConfiguration,
        clock: Clock,
    ): Unit =
        SuspendApp {
            resourceScope {
                server(config.server) {
                    WalletProviderModule.configure(
                        config,
                        clock,
                        resource { HttpClient() },
                    )
                }
                awaitCancellation()
            }
        }
}
