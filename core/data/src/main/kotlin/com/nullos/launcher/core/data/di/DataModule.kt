package com.nullos.launcher.core.data.di

import android.content.Context
import androidx.room.Room
import com.nullos.launcher.core.data.db.AppCustomizationDao
import com.nullos.launcher.core.data.db.NullDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideNullDatabase(@ApplicationContext context: Context): NullDatabase =
        Room.databaseBuilder(context, NullDatabase::class.java, "null_launcher.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideAppCustomizationDao(db: NullDatabase): AppCustomizationDao =
        db.appCustomizationDao()
}
