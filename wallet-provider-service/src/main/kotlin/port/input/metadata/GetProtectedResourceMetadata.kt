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
import com.eygraber.uri.Url
import eu.europa.ec.eudi.walletprovider.domain.Issuer
import eu.europa.ec.eudi.walletprovider.domain.JwsSigner
import eu.europa.ec.eudi.walletprovider.domain.Name
import eu.europa.ec.eudi.walletprovider.domain.metadata.ProtectedResourceMetadata

internal fun interface GetProtectedResourceMetadata {
    operator fun invoke(): ProtectedResourceMetadata
}

internal class GetProtectedResourceMetadataLive(
    private val issuer: Issuer,
    private val name: Name,
    private val signer: JwsSigner,
) : GetProtectedResourceMetadata {
    override fun invoke(): ProtectedResourceMetadata {
        val jwksUri =
            Url.parse(
                issuer.value
                    .buildUpon()
                    .appendPath("jwks")
                    .build()
                    .toString(),
            )
        val signingAlgorithm = signer.signingAlgorithm
        return ProtectedResourceMetadata(
            issuer,
            jwksUri,
            name,
            resourceSigningAlgorithmsSupported = nonEmptyListOf(signingAlgorithm),
            clientAttestationSigningAlgorithmsSupported = nonEmptyListOf(signingAlgorithm),
            proofSigningAlgorithmsSupported = nonEmptyListOf(signingAlgorithm),
        )
    }
}
