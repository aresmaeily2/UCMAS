package ir.abacus.kids

import android.app.Application
import ir.abacus.kids.data.repository.AppContainer

class UcmasApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
