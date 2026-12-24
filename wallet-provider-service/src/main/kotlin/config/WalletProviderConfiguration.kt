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
package eu.europa.ec.eudi.walletprovider.config

import arrow.core.NonEmptyList
import com.eygraber.uri.Url
import com.sksamuel.hoplite.Secret
import eu.europa.ec.eudi.walletprovider.adapter.output.tokenstatuslist.CountryCode
import eu.europa.ec.eudi.walletprovider.adapter.output.tokenstatuslist.StatusListName
import eu.europa.ec.eudi.walletprovider.domain.*
import eu.europa.ec.eudi.walletprovider.domain.specification.AttestationBasedClientAuthentication
import eu.europa.ec.eudi.walletprovider.domain.specification.OpenId4VCI
import eu.europa.ec.eudi.walletprovider.domain.walletinstanceattestation.WalletLink
import eu.europa.ec.eudi.walletprovider.domain.walletinstanceattestation.WalletName
import eu.europa.ec.eudi.walletprovider.domain.walletinstanceattestation.WalletVersion
import eu.europa.ec.eudi.walletprovider.port.input.challenge.Length
import eu.europa.ec.eudi.walletprovider.port.input.keyattestation.KeyAttestationValidity
import eu.europa.ec.eudi.walletprovider.port.input.walletinstanceattestation.WalletInstanceAttestationValidity
import java.nio.file.Path
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

//
// Hoplite can only use data classes and @JvmInline value classes.
//

internal data class WalletProviderConfiguration(
    val server: ServerConfiguration = ServerConfiguration(),
    val database: DatabaseConfiguration,
    val signingKey: SigningKeyConfiguration,
    val platformKeyAttestationValidation: PlatformKeyAttestationValidationConfiguration? = null,
    val challenge: ChallengeConfiguration = ChallengeConfiguration(),
    val issuer: IssuerConfiguration = IssuerConfiguration(),
    val clientId: ClientId = ClientId("wallet-dev"),
    val walletInstanceAttestation: WalletInstanceAttestationConfiguration,
    val keyAttestation: KeyAttestationConfiguration,
    val tokenStatusListService: TokenStatusListServiceConfiguration,
    val swaggerUi: SwaggerUiConfiguration = SwaggerUiConfiguration(),
)

internal data class ServerConfiguration(
    val port: Port = Port(8080u),
    val preWait: ZeroOrPositiveDuration = ZeroOrPositiveDuration(30.seconds),
    val grace: ZeroOrPositiveDuration = ZeroOrPositiveDuration(5.seconds),
    val timeout: ZeroOrPositiveDuration = ZeroOrPositiveDuration(5.seconds),
)

internal data class DatabaseConfiguration(
    val url: NonBlankString,
    val username: String? = null,
    val password: Secret? = null,
)

@JvmInline
internal value class Port(
    val value: UInt,
) {
    init {
        require(value > 0u) { "value must be greater than 0" }
    }

    override fun toString(): String = value.toString()
}

@JvmInline
internal value class ZeroOrPositiveDuration(
    val value: Duration,
) {
    init {
        require(!value.isNegative()) { "value must be positive or 0" }
    }

    override fun toString(): String = value.toString()
}

internal data class SigningKeyConfiguration(
    val keystoreFile: Path,
    val keystorePassword: Secret? = null,
    val keystoreType: NonBlankString = NonBlankString("JKS"),
    val keyAlias: NonBlankString,
    val keyPassword: Secret? = null,
    val algorithm: SigningAlgorithm,
)

internal data class PlatformKeyAttestationValidationConfiguration(
    val android: AndroidKeyAttestationConfiguration? = null,
    val ios: IosKeyAttestationConfiguration? = null,
    val verificationTimeSkew: Duration = 0.seconds,
) {
    init {
        require(null != android || null != ios) {
            "At least one type of platform Key Attestation must be enabled"
        }
    }
}

internal data class AndroidKeyAttestationConfiguration(
    val applications: NonEmptyList<ApplicationConfiguration>,
    val strongBoxRequired: Boolean = false,
    val unlockedBootloaderAllowed: Boolean = false,
    val rollbackResistanceRequired: Boolean = false,
    val leafCertificateValidityIgnored: Boolean = false,
    val verificationSkew: Duration = 0.seconds,
    val attestationStatementValiditySkew: ZeroOrPositiveDuration =
        ZeroOrPositiveDuration(5.minutes),
    val hardwareAttestationEnabled: Boolean = true,
    val softwareAttestationEnabled: Boolean = false,
    val supremeParserEnabled: Boolean = false,
) {
    data class ApplicationConfiguration(
        val packageName: PackageName,
        val signingCertificateDigests: NonEmptyList<ByteArray>,
    ) {
        typealias PackageName = NonBlankString
    }
}

internal data class IosKeyAttestationConfiguration(
    val applications: NonEmptyList<ApplicationConfiguration>,
    val attestationStatementValiditySkew: ZeroOrPositiveDuration =
        ZeroOrPositiveDuration(5.minutes),
) {
    data class ApplicationConfiguration(
        val team: TeamIdentifier,
        val bundle: BundleIdentifier,
        val environment: IosEnvironment = IosEnvironment.Production,
    ) {
        typealias TeamIdentifier = NonBlankString

        typealias BundleIdentifier = NonBlankString

        enum class IosEnvironment {
            Production,
            Sandbox,
        }
    }
}

internal data class ChallengeConfiguration(
    val length: Length = Length(128u),
    val validity: PositiveDuration = PositiveDuration(5.minutes),
)

internal data class WalletInstanceAttestationConfiguration(
    val validity: WalletInstanceAttestationValidity = WalletInstanceAttestationValidity.Default,
    val walletName: WalletName,
    val walletLink: WalletLink? = null,
    val walletVersion: WalletVersion,
    val walletSolutionCertificationInformation: CertificationInformation,
    val clientStatusValidity: PositiveDuration = PositiveDuration(90.days),
)

internal data class KeyAttestationConfiguration(
    val validity: KeyAttestationValidity = KeyAttestationValidity.Default,
    val certification: Url,
    val keyStorageStatusValidity: PositiveDuration = PositiveDuration(90.days),
)

internal data class TokenStatusListServiceConfiguration(
    val serviceUrl: Url,
    val apiKey: Secret,
    val country: CountryCode = "FC".toNonBlankString(),
    val walletInstanceAttestationStatusList: StatusListName =
        AttestationBasedClientAuthentication.CLIENT_ATTESTATION_JWT_TYPE.toNonBlankString(),
    val keyAttestationStatusList: StatusListName =
        OpenId4VCI.KEY_ATTESTATION_JWT_TYPE.toNonBlankString(),
)

internal data class IssuerConfiguration(
    val publicUrl: Issuer = Issuer.create("http://localhost:8080"),
    val name: Name = Name("Wallet Provider"),
)

internal data class SwaggerUiConfiguration(
    val path: NonBlankString = "/swagger".toNonBlankString(),
)

internal enum class SigningAlgorithm {
    ES256,
    ES384,
    ES512,
}
