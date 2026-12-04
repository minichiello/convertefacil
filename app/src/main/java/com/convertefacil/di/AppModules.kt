package com.convertefacil.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.convertefacil.core.network.AndroidNetworkMonitor
import com.convertefacil.core.network.NetworkClientFactory
import com.convertefacil.core.network.NetworkMonitor
import com.convertefacil.data.local.CurrencyPreferencesDataSource
import com.convertefacil.data.local.LocalStorageDataSource
import com.convertefacil.data.remote.AwesomeApiDataSource
import com.convertefacil.data.remote.AwesomeApiRemoteDataSource
import com.convertefacil.data.repository.CurrencyRepositoryImpl
import com.convertefacil.data.repository.SystemTimeProvider
import com.convertefacil.data.repository.TimeProvider
import com.convertefacil.domain.repository.CurrencyRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.serialization.json.Json
import javax.inject.Singleton

private val Context.converteFacilDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "converte_facil_prefs"
)

@Module
@InstallIn(SingletonComponent::class)
object AppProvidesModule {

    @Provides
    @Singleton
    fun provideJson(): Json = NetworkClientFactory.defaultJson

    @Provides
    @Singleton
    fun provideHttpClient(): HttpClient = NetworkClientFactory.create(OkHttp.create())

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> {
        return context.converteFacilDataStore
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindsModule {

    @Binds
    @Singleton
    abstract fun bindNetworkMonitor(impl: AndroidNetworkMonitor): NetworkMonitor

    @Binds
    @Singleton
    abstract fun bindRemoteDataSource(impl: AwesomeApiDataSource): AwesomeApiRemoteDataSource

    @Binds
    @Singleton
    abstract fun bindLocalStorage(impl: CurrencyPreferencesDataSource): LocalStorageDataSource

    @Binds
    @Singleton
    abstract fun bindTimeProvider(impl: SystemTimeProvider): TimeProvider

    @Binds
    @Singleton
    abstract fun bindCurrencyRepository(impl: CurrencyRepositoryImpl): CurrencyRepository
}
