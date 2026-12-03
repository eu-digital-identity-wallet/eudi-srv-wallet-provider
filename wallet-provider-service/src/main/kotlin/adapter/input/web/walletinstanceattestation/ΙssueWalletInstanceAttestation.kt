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
package eu.europa.ec.eudi.walletprovider.adapter.input.web.walletinstanceattestation

import arrow.core.raise.effect
import arrow.core.raise.getOrElse
import eu.europa.ec.eudi.walletprovider.WalletProviderContext
import eu.europa.ec.eudi.walletprovider.domain.walletinstanceattestation.WalletInstanceAttestation
import eu.europa.ec.eudi.walletprovider.port.input.walletinstanceattestation.WalletInstanceAttestationIssuanceFailure
import eu.europa.ec.eudi.walletprovider.port.input.walletinstanceattestation.WalletInstanceAttestationIssuanceRequest
import eu.europa.ec.eudi.walletprovider.port.output.platformkeyattestation.PlatformKeyAttestationValidationFailure
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.slf4j.Logger

context(context: WalletProviderContext)
internal fun Route.issueWalletInstanceAttestation() {
    route("/wallet-instance-attestation") {
        route("/platform-key-attestation") {
            post("/android") {
                issueWalletInstanceAttestation<WalletInstanceAttestationIssuanceRequest.PlatformKeyAttestation.Android>()
            }
            post("/ios") {
                issueWalletInstanceAttestation<WalletInstanceAttestationIssuanceRequest.PlatformKeyAttestation.Ios>()
            }
        }
        post("/jwk") {
            issueWalletInstanceAttestation<WalletInstanceAttestationIssuanceRequest.Jwk>()
        }
    }
}

context(context: WalletProviderContext)
private suspend inline fun <reified T : WalletInstanceAttestationIssuanceRequest> RoutingContext.issueWalletInstanceAttestation() {
    val request = call.receive<T>()
    WalletInstanceAttestationRoutes.logger.info("Received WalletInstanceAttestationIssuanceRequest: {}", request)

    effect {
        val walletInstanceAttestation = context.issueWalletInstanceAttestation(request)
        WalletInstanceAttestationRoutes.logger.info("Successfully issued WalletInstanceAttestation: {}", walletInstanceAttestation)
        call.respond(HttpStatusCode.OK, walletInstanceAttestation.toWalletInstanceAttestationResponse())
    }.getOrElse { failure ->
        WalletInstanceAttestationRoutes.logger.warn(failure)
        call.respond(HttpStatusCode.BadRequest, failure.toWalletInstanceAttestationErrorResponse())
    }
}

private fun Logger.warn(failure: WalletInstanceAttestationIssuanceFailure) {
    class ErrorAndCause(
        val error: String,
        val cause: Throwable?,
    )

    val (error, cause) =
        when (failure) {
            is WalletInstanceAttestationIssuanceFailure.UnsupportedSigningAlgorithms -> {
                ErrorAndCause(
                    "WalletInstanceAttestationIssuanceRequest validation failed, " +
                        "Unsupported signing algorithms. Supported: ${failure.supportedSigningAlgorithm.identifier}, " +
                        "requested: ${failure.requestedSigningAlgorithms.joinToString { it.identifier } }",
                    null,
                )
            }

            is WalletInstanceAttestationIssuanceFailure.InvalidChallenge -> {
                ErrorAndCause(
                    "WalletInstanceAttestationIssuanceRequest validation failed, " +
                        "Challenge is not valid: ${failure.error}",
                    failure.cause,
                )
            }

            is WalletInstanceAttestationIssuanceFailure.InvalidPlatformKeyAttestation -> {
                when (val platformKeyAttestationFailure = failure.error) {
                    is PlatformKeyAttestationValidationFailure.InvalidPlatformKeyAttestation -> {
                        ErrorAndCause(
                            "WalletInstanceAttestationIssuanceRequest validation failed, " +
                                "Platform Key Attestation is not valid: ${platformKeyAttestationFailure.error}",
                            platformKeyAttestationFailure.cause,
                        )
                    }

                    is PlatformKeyAttestationValidationFailure.UnsupportedPlatformAttestedKey -> {
                        ErrorAndCause(
                            "WalletInstanceAttestationIssuanceRequest validation failed, " +
                                "Platform Key Attestation contains an unsupported PublicKey: ${platformKeyAttestationFailure.error}",
                            platformKeyAttestationFailure.cause,
                        )
                    }
                }
            }

            is WalletInstanceAttestationIssuanceFailure.UnsupportedPlatformAttestedKeyCurve -> {
                ErrorAndCause(
                    "WalletInstanceAttestationIssuanceRequest validation failed, " +
                        "Platform Attested Key Curve is not supported: ${failure.curve.name}",
                    null,
                )
            }
        }

    warn(error, cause)
}

@Serializable
private data class WalletInstanceAttestationResponse(
    @Required val walletInstanceAttestation: String,
) {
    constructor(walletInstanceAttestation: WalletInstanceAttestation) : this(walletInstanceAttestation.toString())
}

private fun WalletInstanceAttestation.toWalletInstanceAttestationResponse(): WalletInstanceAttestationResponse =
    WalletInstanceAttestationResponse(this)

@Serializable
private enum class WalletInstanceAttestationError {
    @SerialName("unsupported_signing_algorithms")
    UnsupportedSigningAlgorithms,

    @SerialName("invalid_challenge")
    InvalidChallenge,

    @SerialName("invalid_platform_key_attestation")
    InvalidPlatformKeyAttestation,

    @SerialName("unsupported_platform_attested_key")
    UnsupportedPlatformAttestedKey,

    @SerialName("unsupported_platform_attested_key_curve")
    UnsupportedPlatformAttestedKeyCurve,
}

@Serializable
private data class WalletInstanceAttestationErrorResponse(
    @Required val error: WalletInstanceAttestationError,
)

private fun WalletInstanceAttestationIssuanceFailure.toWalletInstanceAttestationErrorResponse(): WalletInstanceAttestationErrorResponse =
    when (this) {
        is WalletInstanceAttestationIssuanceFailure.UnsupportedSigningAlgorithms -> {
            WalletInstanceAttestationError.UnsupportedSigningAlgorithms
        }

        is WalletInstanceAttestationIssuanceFailure.InvalidChallenge -> {
            WalletInstanceAttestationError.InvalidChallenge
        }

        is WalletInstanceAttestationIssuanceFailure.InvalidPlatformKeyAttestation -> {
            when (error) {
                is PlatformKeyAttestationValidationFailure.InvalidPlatformKeyAttestation -> {
                    WalletInstanceAttestationError.InvalidPlatformKeyAttestation
                }

                is PlatformKeyAttestationValidationFailure.UnsupportedPlatformAttestedKey -> {
                    WalletInstanceAttestationError.UnsupportedPlatformAttestedKey
                }
            }
        }

        is WalletInstanceAttestationIssuanceFailure.UnsupportedPlatformAttestedKeyCurve -> {
            WalletInstanceAttestationError.UnsupportedPlatformAttestedKeyCurve
        }
    }.let { WalletInstanceAttestationErrorResponse(it) }
