package com.fernandocorreia.loci

import android.app.Application
import com.fernandocorreia.loci.core.domain.ApplicationScope
import com.fernandocorreia.loci.core.session.Sessions
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class LociApplication : Application() {
    @Inject lateinit var sessions: Sessions
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    /** Here and not in the activity: a push or a background job needs the session with no screen open. */
    override fun onCreate() {
        super.onCreate()
        scope.launch { sessions.start() }
    }
}
