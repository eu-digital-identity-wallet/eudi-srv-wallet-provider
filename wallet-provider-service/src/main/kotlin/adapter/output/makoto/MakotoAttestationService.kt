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
package eu.europa.ec.eudi.walletprovider.adapter.output.makoto

import arrow.core.Ior
import at.asitplus.attestation.IosAttestationConfiguration
import at.asitplus.attestation.Makoto
import at.asitplus.attestation.NoopAttestationService
import at.asitplus.attestation.android.AndroidAttestationConfiguration
import eu.europa.ec.eudi.walletprovider.config.IosKeyAttestationConfiguration.ApplicationConfiguration.IosEnvironment
import eu.europa.ec.eudi.walletprovider.config.PlatformKeyAttestationValidationConfiguration
import eu.europa.ec.eudi.walletprovider.domain.time.Clock
import eu.europa.ec.eudi.walletprovider.domain.time.toKotlinClock
import org.slf4j.LoggerFactory
import at.asitplus.attestation.AttestationService as MakotoAttestationService

internal fun MakotoAttestationService(
    config: PlatformKeyAttestationValidationConfiguration,
    clock: Clock,
): MakotoAttestationService {
    val androidAttestation =
        config.android?.let {
            AndroidAttestationConfiguration(
                applications =
                    it.applications.map { application ->
                        AndroidAttestationConfiguration.AppData
                            .Builder(
                                packageName = application.packageName.value,
                                signerFingerprints = application.signingCertificateDigests,
                            ).build()
                    },
                requireStrongBox = it.strongBoxRequired,
                allowBootloaderUnlock = it.unlockedBootloaderAllowed,
                requireRollbackResistance = it.rollbackResistanceRequired,
                ignoreLeafValidity = it.leafCertificateValidityIgnored,
                verificationSecondsOffset = it.verificationSkew.inWholeSeconds,
                attestationStatementValiditySeconds = it.attestationStatementValiditySkew.value.inWholeSeconds,
                disableHardwareAttestation = !it.hardwareAttestationEnabled,
                enableSoftwareAttestation = it.softwareAttestationEnabled,
                supremeParser = it.supremeParserEnabled,
            )
        }

    val iosAttestation =
        config.ios?.let {
            IosAttestationConfiguration(
                applications =
                    it.applications.map { application ->
                        IosAttestationConfiguration.AppData
                            .Builder(
                                teamIdentifier = application.team.value,
                                bundleIdentifier = application.bundle.value,
                            ).sandbox(IosEnvironment.Sandbox == application.environment)
                            .build()
                    },
                attestationStatementValiditySeconds = it.attestationStatementValiditySkew.value.inWholeSeconds,
            )
        }

    return Ior
        .fromNullables(androidAttestation, iosAttestation)
        ?.fold(
            fa = { Makoto(it, clock.toKotlinClock(), config.verificationTimeSkew) },
            fb = { Makoto(it, clock.toKotlinClock(), config.verificationTimeSkew) },
            fab = { androidAttestation, iosAttestation ->
                Makoto(
                    androidAttestation,
                    iosAttestation,
                    clock.toKotlinClock(),
                    config.verificationTimeSkew,
                )
            },
        ) ?: error("At this point either androidAttestation or iosAttestation must have been configured")
}
