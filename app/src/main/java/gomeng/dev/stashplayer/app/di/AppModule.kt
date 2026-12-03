package gomeng.dev.stashplayer.app.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.network.StashHttp
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import javax.inject.Singleton
import okhttp3.OkHttpClient

/**
 * App-wide objects, created once. Screens get them through their ViewModels (`@HiltViewModel` + `@Inject`)
 * instead of building new ones in every composable.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun httpClient(): OkHttpClient = StashHttp.shared

    @Provides
    @Singleton
    fun settingsRepository(@ApplicationContext context: Context): StashSettingsRepository = StashSettingsRepository(context)

    @Provides
    @Singleton
    fun localLibraryRepository(@ApplicationContext context: Context): StashLocalLibraryRepository = StashLocalLibraryRepository(context)
}
