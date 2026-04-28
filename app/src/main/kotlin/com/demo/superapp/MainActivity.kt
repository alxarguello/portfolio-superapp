package com.demo.superapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.demo.lib.flags.FeatureFlag
import com.demo.lib.navigation.impl.ShellNavigator
import com.demo.superapp.ui.AppNavHost
import com.demo.superapp.ui.AppTheme
import com.demo.vertical.settings.UpdateNavConfigUseCase
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var featureFlag: FeatureFlag
    @Inject lateinit var navConfigUseCase: UpdateNavConfigUseCase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val config by navConfigUseCase.observe()
                .collectAsStateWithLifecycle(
                    initialValue = com.demo.lib.storage.BottomNavConfig.DEFAULT,
                )

            AppTheme {
                val navController = rememberNavController()
                val navigator = remember(navController) { ShellNavigator(navController) }

                AppNavHost(
                    config = config,
                    featureFlag = featureFlag,
                    navigator = navigator,
                    navController = navController,
                )
            }
        }
    }
}
