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
package eu.europa.ec.eudi.walletprovider.adapter.output.serialization

import at.asitplus.signum.indispensable.CryptoPublicKey
import at.asitplus.signum.indispensable.josef.JsonWebKey
import at.asitplus.signum.indispensable.josef.toJsonWebKey
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal object DurationSecondsSerializer : KSerializer<Duration> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("DurationSecondsSerializer", PrimitiveKind.LONG)

    override fun serialize(
        encoder: Encoder,
        value: Duration,
    ) {
        encoder.encodeLong(value.inWholeSeconds)
    }

    override fun deserialize(decoder: Decoder): Duration = decoder.decodeLong().seconds
}

internal object ECCryptoPublicKeyJsonWebKeySerializer : KSerializer<CryptoPublicKey.EC> {
    private val serializer = JsonWebKey.serializer()

    override val descriptor: SerialDescriptor = SerialDescriptor("ECCryptoPublicKeyJsonWebKey", serializer.descriptor)

    override fun serialize(
        encoder: Encoder,
        value: CryptoPublicKey.EC,
    ) {
        encoder.encodeSerializableValue(serializer, value.toJsonWebKey())
    }

    override fun deserialize(decoder: Decoder): CryptoPublicKey.EC =
        decoder
            .decodeSerializableValue(serializer)
            .toCryptoPublicKey()
            .getOrThrow() as CryptoPublicKey.EC
}
