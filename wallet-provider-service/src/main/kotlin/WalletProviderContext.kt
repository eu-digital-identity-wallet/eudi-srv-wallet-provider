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

import at.asitplus.attestation.NoopAttestationService
import com.eygraber.uri.Url
import eu.europa.ec.eudi.walletprovider.adapter.output.challenge.ValidateChallenge
import eu.europa.ec.eudi.walletprovider.adapter.output.exposed.R2dbcDatabase
import eu.europa.ec.eudi.walletprovider.adapter.output.exposed.forUpdateOption
import eu.europa.ec.eudi.walletprovider.adapter.output.jose.JwsSigner
import eu.europa.ec.eudi.walletprovider.adapter.output.jose.SignJwt
import eu.europa.ec.eudi.walletprovider.adapter.output.ktor.server.resource
import eu.europa.ec.eudi.walletprovider.adapter.output.makoto.MakotoAttestationService
import eu.europa.ec.eudi.walletprovider.adapter.output.persistence.RunInTransaction
import eu.europa.ec.eudi.walletprovider.adapter.output.persistence.challenge.ChallengeRepository
import eu.europa.ec.eudi.walletprovider.adapter.output.persistence.challenge.Challenges
import eu.europa.ec.eudi.walletprovider.adapter.output.platformkeyattestation.ValidatePlatformKeyAttestation
import eu.europa.ec.eudi.walletprovider.adapter.output.tokenstatuslist.AllocateStatusListToken
import eu.europa.ec.eudi.walletprovider.adapter.output.tokenstatuslist.ApiKey
import eu.europa.ec.eudi.walletprovider.config.WalletProviderConfiguration
import eu.europa.ec.eudi.walletprovider.domain.JwtType
import eu.europa.ec.eudi.walletprovider.domain.specification.AttestationBasedClientAuthentication
import eu.europa.ec.eudi.walletprovider.domain.specification.OpenId4VCI
import eu.europa.ec.eudi.walletprovider.domain.time.Clock
import eu.europa.ec.eudi.walletprovider.port.input.challenge.GenerateChallenge
import eu.europa.ec.eudi.walletprovider.port.input.challenge.GenerateChallengeLive
import eu.europa.ec.eudi.walletprovider.port.input.keyattestation.IssueKeyAttestation
import eu.europa.ec.eudi.walletprovider.port.input.metadata.GetJsonWebKeySet
import eu.europa.ec.eudi.walletprovider.port.input.metadata.GetJsonWebKeySetLive
import eu.europa.ec.eudi.walletprovider.port.input.metadata.GetProtectedResourceMetadata
import eu.europa.ec.eudi.walletprovider.port.input.metadata.GetProtectedResourceMetadataLive
import eu.europa.ec.eudi.walletprovider.port.input.walletinstanceattestation.IssueWalletInstanceAttestation
import eu.europa.ec.eudi.walletprovider.port.output.challenge.ValidateChallenge
import io.ktor.client.*
import io.ktor.server.application.*
import org.jetbrains.exposed.v1.migration.r2dbc.MigrationUtils
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase
import org.jetbrains.exposed.v1.r2dbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.r2dbc.transactions.suspendTransaction
import org.slf4j.LoggerFactory

internal class WalletProviderContext
private constructor(
    val clock: Clock,
    val generateChallenge: GenerateChallenge,
    val issueWalletInstanceAttestation: IssueWalletInstanceAttestation,
    val issueKeyAttestation: IssueKeyAttestation,
    val getProtectedResourceMetadata: GetProtectedResourceMetadata,
    val getJsonWebKeySet: GetJsonWebKeySet,
) {
    companion object {
        private val logger = LoggerFactory.getLogger(WalletProviderContext::class.java)

        context(application: Application)
        suspend operator fun invoke(
            config: WalletProviderConfiguration,
            clock: Clock,
            httpClient: HttpClient,
        ): WalletProviderContext {
            val database =
                resource({ R2dbcDatabase(config.database) }) {
                        TransactionManager.closeAndUnregister(it)
                    }
                    .also {
                        it.ensureSchemaIsUpToDate()
                    }
            val runInTransaction = RunInTransaction(database)
            val challengeRepository = ChallengeRepository(database.forUpdateOption)

            val signer = JwsSigner(config.signingKey)

            val generateChallenge =
                GenerateChallengeLive(
                    clock,
                    config.challenge.length,
                    config.challenge.validity,
                    runInTransaction,
                    challengeRepository,
                )

            val validateChallenge =
                if (null != config.platformKeyAttestationValidation) {
                    ValidateChallenge(runInTransaction, challengeRepository)
                } else {
                    logger.warn("Challenge Validation is currently disabled")
                    ValidateChallenge { _, _ -> }
                }

            val makotoAttestationService =
                if (null == config.platformKeyAttestationValidation) {
                    logger.warn("Platform Key Attestation Validation is currently disabled")
                    NoopAttestationService
                } else {
                    MakotoAttestationService(config.platformKeyAttestationValidation, clock)
                }

            val validatePlatformKeyAttestation =
                ValidatePlatformKeyAttestation(makotoAttestationService)

            val allocateStatusListToken =
                AllocateStatusListToken(
                    clock,
                    httpClient,
                    config.tokenStatusListService.serviceUrl,
                    ApiKey(config.tokenStatusListService.apiKey.value),
                    country = config.tokenStatusListService.country,
                    walletInstantAttestationStatusList =
                        config.tokenStatusListService.walletInstanceAttestationStatusList,
                    keyAttestationStatusList =
                        config.tokenStatusListService.keyAttestationStatusList,
                )

            val issueWalletInstanceAttestation =
                IssueWalletInstanceAttestation(
                    clock,
                    validateChallenge,
                    validatePlatformKeyAttestation,
                    config.walletInstanceAttestation.validity,
                    issuer = config.issuer.publicUrl,
                    clientId = config.clientId,
                    walletName = config.walletInstanceAttestation.walletName,
                    config.walletInstanceAttestation.walletLink,
                    walletVersion = config.walletInstanceAttestation.walletVersion,
                    config.walletInstanceAttestation.walletSolutionCertificationInformation,
                    config.walletInstanceAttestation.clientStatusValidity,
                    allocateStatusListToken,
                    SignJwt(
                        signer,
                        JwtType(AttestationBasedClientAuthentication.CLIENT_ATTESTATION_JWT_TYPE),
                    ),
                )

            val issueKeyAttestation =
                IssueKeyAttestation(
                    clock,
                    validateChallenge,
                    validatePlatformKeyAttestation,
                    config.keyAttestation.validity,
                    allocateStatusListToken,
                    config.keyAttestation.certification,
                    SignJwt(
                        signer,
                        JwtType(OpenId4VCI.KEY_ATTESTATION_JWT_TYPE),
                    ),
                    config.keyAttestation.keyStorageStatusValidity,
                )

            val getProtectedResourceMetadata =
                GetProtectedResourceMetadataLive(
                    config.issuer.publicUrl,
                    config.issuer.name,
                    signer.signingAlgorithm,
                    Url.parse(
                        config.issuer.publicUrl.value
                            .buildUpon()
                            .appendPath("jwks")
                            .build()
                            .toString(),
                    ),
                )
            val getJsonWebKeySet = GetJsonWebKeySetLive(signer)

            return WalletProviderContext(
                clock,
                generateChallenge,
                issueWalletInstanceAttestation,
                issueKeyAttestation,
                getProtectedResourceMetadata,
                getJsonWebKeySet,
            )
        }
    }
}

private suspend fun R2dbcDatabase.ensureSchemaIsUpToDate() {
    val migrations =
        suspendTransaction(db = this, readOnly = true) {
            MigrationUtils.statementsRequiredForDatabaseMigration(
                Challenges,
                withLogs = false,
            )
        }
    check(migrations.isEmpty()) {
        "Database is not up to date. The following migration are required: \n\t${migrations.joinToString(separator = "\n\t") { "'$it'" }}"
    }
}

internal operator fun <T> WalletProviderContext.invoke(
    block: context(WalletProviderContext) () -> T,
): T = block(this)
