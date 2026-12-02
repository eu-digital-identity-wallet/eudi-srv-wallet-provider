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
package eu.europa.ec.eudi.walletprovider.adapter.output.ktor.server

import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

@JvmName("applicationResource")
internal suspend fun <A> Application.resource(
    acquire: suspend () -> A,
    release: suspend (A) -> Unit = {},
): A {
    val resource = acquire()
    monitor.subscribe(ApplicationStopped) {
        runBlocking {
            withContext(NonCancellable) {
                release(resource)
            }
        }
    }
    return resource
}

@JvmName("applicationContextResource")
context(application: Application)
internal suspend fun <A> resource(
    acquire: suspend () -> A,
    release: suspend (A) -> Unit = {},
): A = application.resource(acquire, release)

@JvmName("applicationAutoClosableResource")
internal suspend fun <A : AutoCloseable> Application.resource(acquire: suspend () -> A): A = resource(acquire) { it.close() }

@JvmName("applicationContextAutoClosableResource")
context(application: Application)
internal suspend fun <A : AutoCloseable> resource(acquire: suspend () -> A): A = application.resource(acquire)
