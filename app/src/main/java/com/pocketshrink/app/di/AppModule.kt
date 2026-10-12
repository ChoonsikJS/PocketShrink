package com.pocketshrink.app.di

import android.content.Context
import androidx.room.Room
import com.pocketshrink.app.core.zip.ZipArchiveEngine
import com.pocketshrink.app.core.zip.ZipArchiveEngineImpl
import com.pocketshrink.app.data.local.AppDatabase
import com.pocketshrink.app.data.local.dao.ArchiveDao
import com.pocketshrink.app.data.local.dao.FolderDao
import com.pocketshrink.app.data.local.dao.PhotoDao
import com.pocketshrink.app.data.repository.ArchiveRepositoryImpl
import com.pocketshrink.app.data.repository.PhotoRepositoryImpl
import com.pocketshrink.app.domain.repository.ArchiveRepository
import com.pocketshrink.app.domain.repository.PhotoRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "pocketshrink_db"
        ).addMigrations(AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5)
         .fallbackToDestructiveMigration()
         .build()
    }

    @Provides
    fun providePhotoDao(database: AppDatabase): PhotoDao = database.photoDao()

    @Provides
    fun provideArchiveDao(database: AppDatabase): ArchiveDao = database.archiveDao()

    @Provides
    fun provideFolderDao(database: AppDatabase): FolderDao = database.folderDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class EngineModule {

    @Binds
    @Singleton
    abstract fun bindZipArchiveEngine(
        impl: ZipArchiveEngineImpl
    ): ZipArchiveEngine

    @Binds
    @Singleton
    abstract fun bindPhotoRepository(
        impl: PhotoRepositoryImpl
    ): PhotoRepository

    @Binds
    @Singleton
    abstract fun bindArchiveRepository(
        impl: ArchiveRepositoryImpl
    ): ArchiveRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        impl: com.pocketshrink.app.data.repository.SettingsRepositoryImpl
    ): com.pocketshrink.app.domain.repository.SettingsRepository
}

@javax.inject.Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object CoroutineScopeModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): kotlinx.coroutines.CoroutineScope {
        return kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default
        )
    }
}
