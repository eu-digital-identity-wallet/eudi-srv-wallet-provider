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
package eu.europa.ec.eudi.walletprovider.domain.specification

/**
 * [Proof-of-Possession Key Semantics for JSON Web Tokens
 * (JWTs)](https://www.rfc-editor.org/info/rfc7800/)
 */
internal object RFC7800 {
    const val CONFIRMATION: String = "cnf"
    const val JWK = "jwk"
}
