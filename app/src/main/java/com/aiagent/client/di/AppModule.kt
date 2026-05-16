package com.aiagent.client.di

import android.content.Context
import com.aiagent.client.data.local.ChatDatabase
import com.aiagent.client.data.repository.AiRepositoryImpl
import com.aiagent.client.data.security.SecureStorage
import com.aiagent.client.domain.repository.AiRepository
import com.aiagent.client.domain.service.CommandInterpreter
import com.aiagent.client.domain.service.VirtualFileSystem
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSecureStorage(@ApplicationContext context: Context): SecureStorage {
        return SecureStorage(context)
    }

    @Provides
    @Singleton
    fun provideVirtualFileSystem(): VirtualFileSystem {
        return VirtualFileSystem()
    }

    @Provides
    @Singleton
    fun provideCommandInterpreter(vfs: VirtualFileSystem): CommandInterpreter {
        return CommandInterpreter(vfs)
    }
}
