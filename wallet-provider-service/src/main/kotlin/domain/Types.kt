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
package eu.europa.ec.eudi.walletprovider.domain

import arrow.core.NonEmptyList
import arrow.core.serialization.NonEmptyListSerializer
import at.asitplus.signum.indispensable.CryptoPublicKey
import at.asitplus.signum.indispensable.io.ByteArrayBase64UrlSerializer
import at.asitplus.signum.indispensable.io.InstantLongSerializer
import at.asitplus.signum.indispensable.josef.JwsAlgorithm
import at.asitplus.signum.indispensable.josef.toJwsAlgorithm
import at.asitplus.signum.indispensable.pki.X509Certificate
import at.asitplus.signum.supreme.sign.Signer
import com.eygraber.uri.Url
import eu.europa.ec.eudi.walletprovider.adapter.output.serialization.DurationSecondsSerializer
import eu.europa.ec.eudi.walletprovider.adapter.output.serialization.ECCryptoPublicKeyJsonWebKeySerializer
import eu.europa.ec.eudi.walletprovider.domain.specification.RFC7517
import eu.europa.ec.eudi.walletprovider.domain.specification.RFC7800
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlin.time.Duration
import kotlin.time.Instant

internal typealias Base64UrlSafeByteArray =
    @Serializable(with = ByteArrayBase64UrlSerializer::class)
    ByteArray

internal typealias EpochSecondsInstant =
    @Serializable(with = InstantLongSerializer::class)
    Instant

@JvmInline
@Serializable
internal value class NonBlankString(
    val value: String,
) {
    init {
        require(value.isNotBlank()) { "value must not be blank" }
    }

    override fun toString(): String = value
}

internal fun String.toNonBlankString() = NonBlankString(this)

internal typealias ClientId = NonBlankString

@JvmInline
@Serializable
internal value class Issuer(
    val value: Url,
) {
    init {
        require(value.toString().substringAfter(delimiter = "#", missingDelimiterValue = "").isEmpty())
    }

    companion object {
        fun create(value: String): Issuer = Issuer(Url.parse(value))
    }
}

internal typealias Name = NonBlankString

internal typealias JwtType = NonBlankString

internal typealias SecondsDuration =
    @Serializable(with = DurationSecondsSerializer::class)
    Duration

@JvmInline
internal value class PositiveDuration(
    val value: Duration,
) {
    init {
        require(value.isPositive()) { "value must be positive" }
    }

    override fun toString(): String = value.toString()
}

internal typealias CertificationInformation = JsonElement

internal typealias JsonWebKeyECCryptoPublicKey =
    @Serializable(with = ECCryptoPublicKeyJsonWebKeySerializer::class)
    CryptoPublicKey.EC

@Serializable
internal data class JsonWebKeySet(
    @Required
    @SerialName(RFC7517.KEYS)
    @Serializable(with = NonEmptyListSerializer::class)
    val keys: NonEmptyList<JsonWebKeyECCryptoPublicKey>,
)

@Serializable
internal data class Confirmation(
    @Required @SerialName(RFC7800.JWK) val jwk: JsonWebKeyECCryptoPublicKey,
)

internal data class JwsSigner(
    val signer: Signer,
    val certificateChain: NonEmptyList<X509Certificate>,
) : Signer by signer {
    init {
        signer.signatureAlgorithm.toJwsAlgorithm().getOrElse {
            throw IllegalArgumentException("signer is not using a JwsAlgorithm", it)
        }

        require(signer.publicKey == certificateChain.head.decodedPublicKey.getOrThrow()) {
            "signer does not correspond to the public key of the provided leaf certificate"
        }
    }

    val signingAlgorithm: JwsAlgorithm
        get() = signer.signatureAlgorithm.toJwsAlgorithm().getOrThrow()
}
