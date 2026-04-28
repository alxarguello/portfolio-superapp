package com.demo.vertical.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import app.cash.turbine.test
import com.demo.lib.flags.StubFeatureFlag
import com.demo.lib.storage.BottomNavConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @TempDir
    lateinit var tempDir: File

    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var featureFlag: StubFeatureFlag
    private lateinit var useCase: UpdateNavConfigUseCase
    private lateinit var viewModel: SettingsViewModel

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        dataStore = PreferenceDataStoreFactory.create {
            File(tempDir, "test_prefs.preferences_pb")
        }
        featureFlag = StubFeatureFlag()
        useCase = UpdateNavConfigUseCase(dataStore)
        viewModel = SettingsViewModel(useCase, featureFlag)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `navConfig emits default initially`() = runTest(testDispatcher) {
        viewModel.navConfig.test {
            assertEquals(BottomNavConfig.DEFAULT, awaitItem())
        }
    }

    @Test
    fun `updateNavConfig persists and re-emits`() = runTest(testDispatcher) {
        val newConfig = BottomNavConfig(
            mainVertical = "vertical/payment",
            quickLeftVertical = "vertical/shop",
            quickRightVertical = "vertical/contacts",
        )

        viewModel.navConfig.test {
            assertEquals(BottomNavConfig.DEFAULT, awaitItem())

            viewModel.updateNavConfig(newConfig)
            assertEquals(newConfig, awaitItem())
        }
    }

    @Test
    fun `updateNavConfig rejects duplicate slots with validation error`() = runTest(testDispatcher) {
        val badConfig = BottomNavConfig(
            mainVertical = "vertical/shop",
            quickLeftVertical = "vertical/shop",
            quickRightVertical = "vertical/contacts",
        )

        viewModel.updateNavConfig(badConfig)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.validationError.value)
        assertTrue(viewModel.validationError.value!!.contains("different vertical"))
    }

    @Test
    fun `resetNavConfigToDefaults restores default config`() = runTest(testDispatcher) {
        val newConfig = BottomNavConfig(
            mainVertical = "vertical/payment",
            quickLeftVertical = "vertical/shop",
            quickRightVertical = "vertical/contacts",
        )

        viewModel.navConfig.test {
            assertEquals(BottomNavConfig.DEFAULT, awaitItem())

            viewModel.updateNavConfig(newConfig)
            assertEquals(newConfig, awaitItem())

            viewModel.resetNavConfigToDefaults()
            assertEquals(BottomNavConfig.DEFAULT, awaitItem())
        }
    }

    @Test
    fun `toggleFeatureFlag propagates to StubFeatureFlag`() = runTest(testDispatcher) {
        // All flags default to true
        assertTrue(featureFlag.isEnabled("vertical.shop", default = true))

        viewModel.toggleFeatureFlag("vertical.shop", false)

        assertEquals(false, featureFlag.isEnabled("vertical.shop", default = true))
        assertEquals(false, viewModel.featureFlags.value["vertical.shop"])
    }

    @Test
    fun `clearValidationError resets error state`() = runTest(testDispatcher) {
        val badConfig = BottomNavConfig(
            mainVertical = "vertical/shop",
            quickLeftVertical = "vertical/shop",
            quickRightVertical = "vertical/contacts",
        )
        viewModel.updateNavConfig(badConfig)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.validationError.value)

        viewModel.clearValidationError()
        assertNull(viewModel.validationError.value)
    }
}
