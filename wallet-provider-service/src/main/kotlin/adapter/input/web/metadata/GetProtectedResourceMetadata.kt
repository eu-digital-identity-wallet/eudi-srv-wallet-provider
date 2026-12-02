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
package eu.europa.ec.eudi.walletprovider.adapter.input.web.metadata

import eu.europa.ec.eudi.walletprovider.WalletProviderContext
import eu.europa.ec.eudi.walletprovider.domain.specification.RFC9728
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

context(context: WalletProviderContext)
internal fun Route.getProtectedResourceMetadata() {
    get(RFC9728.WELL_KNOWN_URI_SUFFIX) {
        logger.info("Getting Protected Resource Metadata")
        val metadata = context.getProtectedResourceMetadata()
        call.respond(HttpStatusCode.OK, metadata)
    }
}
