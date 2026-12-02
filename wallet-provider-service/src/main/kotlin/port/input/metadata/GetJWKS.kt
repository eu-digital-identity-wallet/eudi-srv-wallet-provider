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
package eu.europa.ec.eudi.walletprovider.port.input.metadata

import arrow.core.nonEmptyListOf
import at.asitplus.signum.indispensable.josef.JsonWebKeySet
import at.asitplus.signum.indispensable.josef.toJsonWebKey
import eu.europa.ec.eudi.walletprovider.domain.JwsSigner

internal fun interface GetJsonWebKeySet {
    operator fun invoke(): JsonWebKeySet
}

internal class GetJsonWebKeySetLive(
    private val signer: JwsSigner,
) : GetJsonWebKeySet {
    override fun invoke(): JsonWebKeySet =
        JsonWebKeySet(
            nonEmptyListOf(
                signer.signer.publicKey
                    .toJsonWebKey()
                    .copy(certificateChain = signer.certificateChain),
            ),
        )
}
