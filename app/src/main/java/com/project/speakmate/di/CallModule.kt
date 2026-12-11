package com.project.speakmate.di

import android.os.SystemClock
import com.project.speakmate.data.local.ActiveCallLocalDataSource
import com.project.speakmate.data.remote.firebase.FirebaseAuthDataSource
import com.project.speakmate.data.repository.CallRepositoryImpl
import com.project.speakmate.data.session.CallSessionManager
import com.project.speakmate.data.session.CallSessionMedia
import com.project.speakmate.data.session.CallSessionMediaAdapter
import com.project.speakmate.domain.repository.CallRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import javax.inject.Provider
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(ViewModelComponent::class)
abstract class CallModule {
    companion object {
        @Provides
        @ViewModelScoped
        fun provideCallSessionManager(
            media: Provider<CallSessionMedia>,
            markers: ActiveCallLocalDataSource,
            authDataSource: FirebaseAuthDataSource
        ): CallSessionManager {
            val userId = authDataSource.getCurrentUserId()
            return CallSessionManager(
                media::get,
                Dispatchers.IO.limitedParallelism(1),
                SystemClock::elapsedRealtime,
                saveActiveMarker = { owner -> userId?.let { markers.saveActiveCall(it, owner) } },
                removeActiveMarker = { owner -> userId?.let { markers.removeActiveCall(it, owner) } }
            )
        }
    }

    @Binds
    abstract fun bindCallRepository(implementation: CallRepositoryImpl): CallRepository

    @Binds
    abstract fun bindCallSessionMedia(implementation: CallSessionMediaAdapter): CallSessionMedia
}
