package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.ServerBridgeClient
import com.example.domain.model.EngineStatus
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState
import com.example.ui.viewmodel.ConsoleViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Saiful Glory Pro`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Saiful Glory Pro", appName)
    }

    @Test
    fun `server bridge validates urls properly`() {
        val client = ServerBridgeClient()
        assertTrue(client.normalizeAndValidateUrl("").isFailure)
        assertEquals(
            "http://10.0.2.2:20000",
            client.normalizeAndValidateUrl("10.0.2.2:20000/").getOrThrow()
        )
        assertEquals(
            "http://127.0.0.1:20000",
            client.normalizeAndValidateUrl("http://127.0.0.1:20000/").getOrThrow()
        )
    }

    @Test
    fun `console viewmodel keeps offline status honestly when backend is down`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = ConsoleViewModel(app)

        var attempts = 0
        while (vm.uiState.value.showSplash && attempts < 40) {
            delay(100)
            attempts++
        }
        assertFalse(vm.uiState.value.showSplash)
        assertFalse(vm.uiState.value.serverConnectionState is ServerConnectionState.Connected)

        vm.selectRegion(Region.INDIA)
        delay(100)
        assertEquals(Region.INDIA, vm.uiState.value.selectedRegion)

        vm.setGuildUid("3045129876")
        delay(100)
        assertEquals("3045129876", vm.uiState.value.guildUid)

        vm.stopEngine()
        assertEquals(EngineStatus.STOPPED, vm.uiState.value.engineStatus)
    }
}
