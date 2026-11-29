package com.artemchep.keyguard.common.service.settings.impl

import com.artemchep.keyguard.common.io.bind
import com.artemchep.keyguard.common.model.PasskeyRelayServer
import com.artemchep.keyguard.common.service.keyvalue.impl.JsonKeyValueStore
import com.artemchep.keyguard.common.service.text.impl.Base64ServiceImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PasskeyRelayServerPreferenceTest {
    @Test
    fun `defaults to null and falls back for unknown stored values`() = runTest {
        val repository = createRepository()
        assertNull(repository.getPasskeyRelayServer().first())
        repository.setPasskeyRelayServer(PasskeyRelayServer.APPLE).bind()
        assertEquals(PasskeyRelayServer.APPLE, repository.getPasskeyRelayServer().first())
        repository.restore(mapOf("passkey_hybrid.relay_server" to "unknown")).bind()
        assertNull(repository.getPasskeyRelayServer().first())
    }

    @Test
    fun `each server persists across repository recreation and backup restore`() = runTest {
        val store = JsonKeyValueStore()
        val repository = createRepository(store)
        for (server in PasskeyRelayServer.entries) {
            repository.setPasskeyRelayServer(server).bind()
            assertEquals(server, createRepository(store).getPasskeyRelayServer().first())

            val backup = repository.backup().bind()
            assertEquals(server.key, backup["passkey_hybrid.relay_server"])
            val restored = createRepository()
            restored.restore(backup).bind()
            assertEquals(server, restored.getPasskeyRelayServer().first())
        }
    }

    private fun createRepository(store: JsonKeyValueStore = JsonKeyValueStore()) = SettingsRepositoryImpl(
        store = store,
        json = Json,
        base64Service = Base64ServiceImpl(),
    )
}
