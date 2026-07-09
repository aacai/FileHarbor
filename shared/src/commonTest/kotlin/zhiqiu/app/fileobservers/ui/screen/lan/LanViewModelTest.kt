package zhiqiu.app.fileobservers.ui.screen.lan

import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import zhiqiu.app.fileobservers.core.lan.security.PinAuthenticator
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.domain.model.LanDevice
import zhiqiu.app.fileobservers.domain.model.DeviceType
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanDiscoveryPhase
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEvent
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEffect
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanState

/**
 * LanViewModel 单元测试
 * 使用 Turbine 测试 Event→State→Effect 流程
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LanViewModelTest {

    private lateinit var viewModel: LanViewModel
    private lateinit var settingsRepository: SettingsRepository
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        settingsRepository = SettingsRepository()
        viewModel = LanViewModel(settingsRepository)
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialState() = runTest {
        val state = viewModel.state.value

        assertFalse(state.isDiscovering)
        assertEquals(LanDiscoveryPhase.Idle, state.discoveryPhase)
        assertTrue(state.discoveredDevices.isEmpty())
        assertNull(state.selectedDevice)
        assertTrue(state.activeTransfers.isEmpty())
        assertTrue(state.messages.isEmpty())
        assertTrue(state.pendingReceiveRequests.isEmpty())
    }

    @Test
    fun testStartDiscoveryEvent() = runTest {
        viewModel.state.test {
            // 初始状态
            val initialState = awaitItem()
            assertFalse(initialState.isDiscovering)

            // 发送开始发现事件
            viewModel.onEvent(LanEvent.StartDiscovery)

            val updatedState = awaitItem()
            assertEquals(LanDiscoveryPhase.Preparing, updatedState.discoveryPhase)
            assertFalse(updatedState.isDiscovering)
        }
    }

    @Test
    fun testStopDiscoveryEvent() = runTest {
        viewModel.state.test {
            // 发送开始发现事件
            viewModel.onEvent(LanEvent.StartDiscovery)
            awaitItem() // 跳过初始状态

            val preparingState = awaitItem()
            assertEquals(LanDiscoveryPhase.Preparing, preparingState.discoveryPhase)

            viewModel.onEvent(LanEvent.StopDiscovery)

            val stoppedState = awaitItem()
            assertFalse(stoppedState.isDiscovering)
            assertEquals(LanDiscoveryPhase.Idle, stoppedState.discoveryPhase)
        }
    }

    @Test
    fun testSelectDeviceEvent() = runTest {
        val device = LanDevice(
            deviceId = "device-1",
            deviceName = "Test Device",
            deviceType = DeviceType.DESKTOP,
            ipAddress = "192.168.1.100",
            port = 53318,
            protocolVersion = "1.0",
            lastSeenTime = System.currentTimeMillis()
        )

        viewModel.state.test {
            // 初始状态
            val initialState = awaitItem()
            assertNull(initialState.selectedDevice)

            // 发送选择设备事件
            viewModel.onEvent(LanEvent.SelectDevice(device))

            // 等待状态更新
            val updatedState = awaitItem()
            assertEquals(device, updatedState.selectedDevice)
        }
    }

    @Test
    fun testSetDeviceNameEvent() = runTest {
        val newName = "My Test Device"

        viewModel.state.test {
            // 初始状态
            val initialState = awaitItem()
            assertTrue(initialState.deviceName.isEmpty() || initialState.deviceName != newName)

            // 发送设置设备名称事件
            viewModel.onEvent(LanEvent.SetDeviceName(newName))

            // 等待状态更新
            val updatedState = awaitItem()
            assertEquals(newName, updatedState.deviceName)
        }
    }

    @Test
    fun testSetLanPinEvent() = runTest {
        val pin = "1234"
        val enabled = true

        viewModel.state.test {
            // 发送设置 PIN 事件
            viewModel.onEvent(LanEvent.SetLanPin(pin, enabled))

            // 等待状态更新（跳过初始状态）
            val updatedState = awaitItem()
            assertTrue(updatedState.isPinEnabled)
            assertTrue(updatedState.pinHash.isNotEmpty())
            assertEquals(PinAuthenticator.hashPin(pin), updatedState.pinHash)
        }
    }

    @Test
    fun testSetLanPinDisabledEvent() = runTest {
        val pin = "1234"
        val enabled = false

        viewModel.state.test {
            // 发送设置 PIN 事件（禁用）
            viewModel.onEvent(LanEvent.SetLanPin(pin, enabled))

            // 等待状态更新
            val updatedState = awaitItem()
            assertFalse(updatedState.isPinEnabled)
        }
    }

    @Test
    fun testEffectFlow() = runTest {
        viewModel.effect.test {
            // 发送设置 PIN 事件
            viewModel.onEvent(LanEvent.SetLanPin("1234", true))

            // 应该收到 ShowMessage effect
            val effect = awaitItem()
            assertTrue(effect is LanEffect.ShowMessage)
        }
    }

    @Test
    fun testMultipleEventsInSequence() = runTest {
        viewModel.state.test {
            // 初始状态
            awaitItem()

            // 开始发现
            viewModel.onEvent(LanEvent.StartDiscovery)
            assertEquals(LanDiscoveryPhase.Preparing, awaitItem().discoveryPhase)

            viewModel.onEvent(LanEvent.SetDeviceName("Test Device"))
            val stateWithName = awaitItem()
            assertEquals(LanDiscoveryPhase.Preparing, stateWithName.discoveryPhase)
            assertEquals("Test Device", stateWithName.deviceName)

            viewModel.onEvent(LanEvent.StopDiscovery)
            val finalState = awaitItem()
            assertEquals(LanDiscoveryPhase.Idle, finalState.discoveryPhase)
            assertEquals("Test Device", finalState.deviceName)
        }
    }

    @Test
    fun testAcceptReceiveEvent() = runTest {
        val sessionId = "test-session-id"

        viewModel.state.test {
            // 发送接受接收事件（虽然没有实际的待处理请求）
            viewModel.onEvent(LanEvent.AcceptReceive(sessionId))

            // 状态应该更新（即使找不到请求，也会尝试处理）
            val state = awaitItem()
            assertTrue(state.pendingReceiveRequests.isEmpty())
        }
    }

    @Test
    fun testRejectReceiveEvent() = runTest {
        val sessionId = "test-session-id"

        viewModel.state.test {
            // 发送拒绝接收事件
            viewModel.onEvent(LanEvent.RejectReceive(sessionId))

            val state = awaitItem()
            assertTrue(state.pendingReceiveRequests.isEmpty())
        }
    }

    @Test
    fun testValidatePinForReceiveWithCorrectPin() = runTest {
        val pin = "1234"
        val pinHash = PinAuthenticator.hashPin(pin)
        val sessionId = "test-session-id"

        // 先设置 PIN
        viewModel.onEvent(LanEvent.SetLanPin(pin, true))

        viewModel.state.test {
            awaitItem() // 跳过设置 PIN 的状态更新

            // 发送验证 PIN 事件（正确的 PIN）
            viewModel.onEvent(LanEvent.ValidatePinForReceive(sessionId, pin))

            // 等待状态更新
            val state = awaitItem()
            assertFalse(state.showPinDialog)
            assertNull(state.pendingSessionId)
        }
    }

    @Test
    fun testValidatePinForReceiveWithWrongPin() = runTest {
        val pin = "1234"
        val wrongPin = "5678"
        val sessionId = "test-session-id"

        // 先设置 PIN
        viewModel.onEvent(LanEvent.SetLanPin(pin, true))

        viewModel.effect.test {
            // 发送验证 PIN 事件（错误的 PIN）
            viewModel.onEvent(LanEvent.ValidatePinForReceive(sessionId, wrongPin))

            // 应该收到 ShowError effect
            val effect = awaitItem()
            assertTrue(effect is LanEffect.ShowError)
        }
    }
}