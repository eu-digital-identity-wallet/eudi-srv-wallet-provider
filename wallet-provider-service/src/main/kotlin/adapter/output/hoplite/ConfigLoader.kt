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
package eu.europa.ec.eudi.walletprovider.adapter.output.hoplite

import com.eygraber.uri.Url
import com.sksamuel.hoplite.*
import com.sksamuel.hoplite.decoder.Decoder
import com.sksamuel.hoplite.fp.invalid
import com.sksamuel.hoplite.fp.valid
import eu.europa.ec.eudi.walletprovider.domain.CertificationInformation
import kotlin.io.encoding.Base64
import kotlin.reflect.KClass
import kotlin.reflect.KType
import kotlinx.serialization.json.JsonPrimitive

internal companion fun <T : Any> ConfigLoader.loadConfigOrThrow(
    klass: KClass<T>,
    prefix: String? = null,
): T =
    ConfigLoader.builder()
        .addDecoder(Base64UrlSafeByteArrayDecoder())
        .addDecoder(CertificationInformationDecoder())
        .addDecoder(UrlDecoder())
        .withExplicitSealedTypes()
        .build()
        .loadConfigOrThrow(klass, emptyList(), prefix)

internal companion inline fun <reified T : Any> ConfigLoader.loadConfigOrThrow(
    prefix: String? = null,
): T = loadConfigOrThrow(T::class, prefix)

private class Base64UrlSafeByteArrayDecoder : Decoder<ByteArray> {
    override fun supports(type: KType): Boolean = type.classifier == ByteArray::class

    override fun decode(
        node: Node,
        type: KType,
        context: DecoderContext,
    ): ConfigResult<ByteArray> =
        when (node) {
            is StringNode -> {
                runCatching {
                        Base64.UrlSafe.decode(node.value)
                    }
                    .fold(
                        { it.valid() },
                        { ConfigFailure.DecodeError(node, type).invalid() },
                    )
            }

            else -> {
                ConfigFailure.DecodeError(node, type).invalid()
            }
        }
}

private class CertificationInformationDecoder : Decoder<CertificationInformation> {
    override fun supports(type: KType): Boolean = type.classifier == CertificationInformation::class

    override fun decode(
        node: Node,
        type: KType,
        context: DecoderContext,
    ): ConfigResult<CertificationInformation> =
        when (node) {
            is StringNode -> {
                runCatching {
                        JsonPrimitive((node.value))
                    }
                    .fold(
                        { it.valid() },
                        { ConfigFailure.DecodeError(node, type).invalid() },
                    )
            }

            else -> {
                ConfigFailure.DecodeError(node, type).invalid()
            }
        }
}

private class UrlDecoder : Decoder<Url> {
    override fun supports(type: KType): Boolean = type.classifier == Url::class

    override fun decode(
        node: Node,
        type: KType,
        context: DecoderContext,
    ): ConfigResult<Url> =
        when (node) {
            is StringNode -> {
                runCatching {
                        Url.parse(node.value)
                    }
                    .fold(
                        { it.valid() },
                        { ConfigFailure.DecodeError(node, type).invalid() },
                    )
            }

            else -> {
                ConfigFailure.DecodeError(node, type).invalid()
            }
        }
}
