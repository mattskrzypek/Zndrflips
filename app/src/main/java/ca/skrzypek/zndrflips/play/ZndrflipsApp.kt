package ca.skrzypek.zndrflips.play

import android.app.Application
import android.content.Context
import androidx.glance.appwidget.updateAll
import ca.skrzypek.zndrflips.play.data.ZndrflipsRepository
import ca.skrzypek.zndrflips.play.data.zndrflipsDataStore
import ca.skrzypek.zndrflips.play.domain.CoinEngine
import ca.skrzypek.zndrflips.play.domain.SecureCoinRng
import ca.skrzypek.zndrflips.play.widget.CoinWidget

class ZndrflipsApp : Application() {
    val coinEngine: CoinEngine by lazy { CoinEngine(SecureCoinRng()) }

    val repository: ZndrflipsRepository by lazy {
        createRepository(applicationContext)
    }

    companion object {
        @Volatile
        private var sharedRepo: ZndrflipsRepository? = null

        fun getRepository(context: Context): ZndrflipsRepository {
            val app = context.applicationContext as? ZndrflipsApp
            if (app != null) return app.repository
            return sharedRepo ?: synchronized(this) {
                sharedRepo ?: createRepository(context.applicationContext).also { sharedRepo = it }
            }
        }

        private fun createRepository(appContext: Context): ZndrflipsRepository =
            ZndrflipsRepository(
                dataStore = appContext.zndrflipsDataStore,
                onStatePersisted = {
                    runCatching { CoinWidget().updateAll(appContext) }
                },
            )
    }
}
