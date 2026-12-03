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
package eu.europa.ec.eudi.walletprovider.adapter.output.jose

import arrow.core.toNonEmptyListOrThrow
import arrow.fx.coroutines.resourceScope
import at.asitplus.signum.indispensable.CryptoPublicKey
import at.asitplus.signum.indispensable.Digest
import at.asitplus.signum.indispensable.ECCurve
import at.asitplus.signum.indispensable.pki.X509Certificate
import at.asitplus.signum.supreme.os.JKSProvider
import eu.europa.ec.eudi.walletprovider.config.SigningAlgorithm
import eu.europa.ec.eudi.walletprovider.config.SigningKeyConfiguration
import eu.europa.ec.eudi.walletprovider.domain.JwsSigner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import java.security.KeyStore

internal suspend fun JwsSigner(config: SigningKeyConfiguration): JwsSigner {
    val keystore =
        resourceScope {
            withContext(Dispatchers.IO) {
                val inputStream = install(Files.newInputStream(config.keystoreFile, StandardOpenOption.READ))
                KeyStore
                    .getInstance(config.keystoreType.value)
                    .apply {
                        load(
                            inputStream,
                            config.keystorePassword
                                ?.value
                                .orEmpty()
                                .toCharArray(),
                        )
                    }
            }
        }

    val keystoreProvider =
        JKSProvider {
            withBackingObject {
                store = keystore
            }
        }.getOrThrow()

    data class DigestAndCurve(
        val digest: Digest,
        val curve: ECCurve,
    )

    val (digest, curve) =
        when (config.algorithm) {
            SigningAlgorithm.ES256 -> DigestAndCurve(Digest.SHA256, ECCurve.SECP_256_R_1)
            SigningAlgorithm.ES384 -> DigestAndCurve(Digest.SHA384, ECCurve.SECP_384_R_1)
            SigningAlgorithm.ES512 -> DigestAndCurve(Digest.SHA512, ECCurve.SECP_521_R_1)
        }

    val signer =
        keystoreProvider
            .getSignerForKey(config.keyAlias.value) {
                ec {
                    this.digest = digest
                }
                privateKeyPassword =
                    config.keyPassword
                        ?.value
                        .orEmpty()
                        .toCharArray()
            }.getOrThrow()

    val publicKey = signer.publicKey
    require(publicKey is CryptoPublicKey.EC) {
        "Signing key must be an EC key"
    }
    require(curve == publicKey.curve) {
        "Signing key must be on curve: ${curve.name}"
    }

    val certificateChain =
        keystore
            .getCertificateChain(config.keyAlias.value)
            .map {
                X509Certificate.decodeFromDer(it.encoded)
            }.dropRootCaIfNeeded()
            .toNonEmptyListOrThrow()

    return JwsSigner(signer, certificateChain)
}

private fun List<X509Certificate>.dropRootCaIfNeeded(): List<X509Certificate> =
    if (size > 1 && last().isSelfSigned())
        dropLast(1)
    else
        this

private fun X509Certificate.isSelfSigned(): Boolean = tbsCertificate.issuerName == tbsCertificate.subjectName
