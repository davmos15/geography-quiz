package com.geoquiz.app.ui.settings

import com.geoquiz.app.data.local.preferences.SettingsRepository
import com.geoquiz.app.domain.usecase.ResetAllDataUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val settingsRepository = mockk<SettingsRepository>(relaxed = true)
    private val resetAllData = mockk<ResetAllDataUseCase>()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = SettingsViewModel(
        settingsRepository = settingsRepository,
        resetAllData = resetAllData
    )

    @Test
    fun `successful reset reports DONE then returns to IDLE once shown`() = runTest(dispatcher) {
        coEvery { resetAllData() } just runs
        val viewModel = viewModel()

        viewModel.onResetAllData()
        assertEquals(ResetStatus.IN_PROGRESS, viewModel.resetStatus.value)
        advanceUntilIdle()

        coVerify(exactly = 1) { resetAllData() }
        assertEquals(ResetStatus.DONE, viewModel.resetStatus.value)

        viewModel.onResetMessageShown()
        assertEquals(ResetStatus.IDLE, viewModel.resetStatus.value)
    }

    @Test
    fun `failed reset reports FAILED`() = runTest(dispatcher) {
        coEvery { resetAllData() } throws IllegalStateException("disk full")
        val viewModel = viewModel()

        viewModel.onResetAllData()
        advanceUntilIdle()

        assertEquals(ResetStatus.FAILED, viewModel.resetStatus.value)
    }

    @Test
    fun `a second reset request while one is running is ignored`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        coEvery { resetAllData() } coAnswers { gate.await() }
        val viewModel = viewModel()

        viewModel.onResetAllData()
        advanceUntilIdle()
        viewModel.onResetAllData()
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        coVerify(exactly = 1) { resetAllData() }
        assertEquals(ResetStatus.DONE, viewModel.resetStatus.value)
    }
}
