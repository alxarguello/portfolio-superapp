package com.demo.superapp.di

import android.content.Context
import com.demo.lib.rnbridge.SignatureVerifier
import com.demo.lib.rnbridge.ota.BundleDownloader
import com.demo.lib.rnbridge.ota.BundleUpdateService
import com.demo.lib.rnbridge.ota.BundleVersionStore
import com.demo.lib.rnbridge.ota.LocalAssetsBundleDownloader
import com.demo.lib.rnbridge.ota.SharedPreferencesBundleVersionStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

/**
 * Dependency wiring for the OTA bundle pipeline.
 *
 * The default downloader binding is asset-based for self-contained operation
 * (no network dependency, no MockWebServer). Production swaps in an
 * HTTP-backed [BundleDownloader].
 *
 * Pipeline runs synchronously via [BundleUpdateService] — invoked from the
 * Settings VM on user "Check for updates". No WorkManager / background
 * scheduler in the demo; that's an explicit production-hardening item.
 */
@Module
@InstallIn(SingletonComponent::class)
object OtaModule {

    @Provides
    @Singleton
    fun provideSignatureVerifier(): SignatureVerifier = SignatureVerifier()

    @Provides
    @Singleton
    fun provideBundleVersionStore(
        @ApplicationContext context: Context,
    ): BundleVersionStore = SharedPreferencesBundleVersionStore(context)

    @Provides
    @Singleton
    fun provideBundleDownloader(
        @ApplicationContext context: Context,
    ): BundleDownloader = LocalAssetsBundleDownloader(context)

    @Provides
    @Singleton
    fun provideBundleUpdateService(
        downloader: BundleDownloader,
        verifier: SignatureVerifier,
        versionStore: BundleVersionStore,
        @ApplicationContext context: Context,
    ): BundleUpdateService = BundleUpdateService(
        downloader = downloader,
        verifier = verifier,
        versionStore = versionStore,
        otaDir = File(context.filesDir, "bundles"),
    )
}
