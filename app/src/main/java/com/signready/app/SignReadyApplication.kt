package com.signready.app

import android.app.Application
import com.signready.app.data.local.SignReadyDatabase
import com.signready.app.data.repository.PracticeRepository
import com.signready.app.data.repository.ProgressRepository
import com.signready.app.data.repository.SettingsRepository
import com.signready.app.data.repository.SignCatalogRepository

class SignReadyApplication : Application() {

    val database: SignReadyDatabase by lazy { SignReadyDatabase.getInstance(this) }
    val signCatalogRepository: SignCatalogRepository by lazy { SignCatalogRepository(this) }
    val practiceRepository: PracticeRepository by lazy { PracticeRepository(database.signReadyDao()) }
    val progressRepository: ProgressRepository by lazy {
        ProgressRepository(database.signReadyDao(), practiceRepository)
    }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
}
