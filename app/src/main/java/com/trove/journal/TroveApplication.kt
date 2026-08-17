package com.trove.journal

import android.app.Application
import com.trove.journal.backup.BackupService
import com.trove.journal.backup.ExportService
import com.trove.journal.backup.GoogleDriveManager
import com.trove.journal.backup.RestoreService
import com.trove.journal.data.local.DiscoverRepository
import com.trove.journal.data.local.FileStorageService
import com.trove.journal.data.local.JournalRepository
import com.trove.journal.data.local.MoodRepository
import com.trove.journal.data.local.PreferencesRepository
import com.trove.journal.data.local.SearchRepository
import com.trove.journal.data.local.WordOfTheDayRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TroveApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var fileStorageService: FileStorageService
        private set
    lateinit var searchRepository: SearchRepository
        private set
    lateinit var journalRepository: JournalRepository
        private set
    lateinit var moodRepository: MoodRepository
        private set
    lateinit var wordOfTheDayRepository: WordOfTheDayRepository
        private set
    lateinit var discoverRepository: DiscoverRepository
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var backupService: BackupService
        private set
    lateinit var googleDriveManager: GoogleDriveManager
        private set
    lateinit var restoreService: RestoreService
        private set
    lateinit var exportService: ExportService
        private set

    override fun onCreate() {
        super.onCreate()

        fileStorageService = FileStorageService(this)
        searchRepository = SearchRepository(fileStorageService)
        journalRepository = JournalRepository(fileStorageService, searchRepository, applicationScope)
        moodRepository = MoodRepository(fileStorageService, applicationScope)
        wordOfTheDayRepository = WordOfTheDayRepository(this, fileStorageService)
        discoverRepository = DiscoverRepository()
        preferencesRepository = PreferencesRepository(this)

        backupService = BackupService(this, fileStorageService)
        googleDriveManager = GoogleDriveManager(this)
        restoreService = RestoreService(
            this,
            fileStorageService,
            backupService,
            journalRepository,
            moodRepository,
            searchRepository
        )
        exportService = ExportService(this, backupService, journalRepository)
    }
}
