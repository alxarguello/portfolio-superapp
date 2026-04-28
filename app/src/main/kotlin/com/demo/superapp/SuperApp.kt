package com.demo.superapp

import android.app.Application
import com.demo.vertical.shop.cart.CartCheckoutCoordinator
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Inject

@HiltAndroidApp
class SuperApp : Application() {

    @Inject lateinit var cartCheckoutCoordinator: CartCheckoutCoordinator

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        cartCheckoutCoordinator.start(applicationScope)
    }
}
