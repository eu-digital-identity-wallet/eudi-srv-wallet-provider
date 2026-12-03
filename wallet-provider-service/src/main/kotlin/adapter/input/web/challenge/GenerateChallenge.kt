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
package eu.europa.ec.eudi.walletprovider.adapter.input.web.challenge

import eu.europa.ec.eudi.walletprovider.WalletProviderContext
import eu.europa.ec.eudi.walletprovider.domain.Base64UrlSafeByteArray
import eu.europa.ec.eudi.walletprovider.domain.challenge.Challenge
import io.ktor.http.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Required
import kotlinx.serialization.Serializable

context(context: WalletProviderContext)
internal fun Route.generateChallenge() {
    post("/challenge") {
        val challenge = context.generateChallenge()
        ChallengeRoutes.logger.info("Generated new Challenge: {}", challenge)

        call.respond(HttpStatusCode.OK, ChallengeResponse(challenge))
    }
}

@Serializable
private value class ChallengeResponse(
    @Required val challenge: Base64UrlSafeByteArray,
) {
    constructor(challenge: Challenge) : this(challenge.value)

    override fun equals(other: Any?): Boolean =
        other is ChallengeResponse && other.challenge.contentEquals(challenge)

    override fun hashCode(): Int = challenge.contentHashCode()
}
