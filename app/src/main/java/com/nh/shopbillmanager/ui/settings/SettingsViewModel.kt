package com.nh.shopbillmanager.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.backup.BackupManager
import com.nh.shopbillmanager.backup.BackupSummary
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.data.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.io.InputStream
import java.io.OutputStream

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    val settings: StateFlow<ShopSettingsEntity> = settingsRepository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettingsEntity())

    suspend fun saveSettings(updated: ShopSettingsEntity): Result<Unit> =
        settingsRepository.updateSettings(updated)

    suspend fun exportBackup(outputStream: OutputStream): Result<BackupSummary> =
        backupManager.exportToStream(outputStream)

    fun readAndValidateBackup(inputStream: InputStream): Pair<String, Result<BackupSummary>> {
        val raw = backupManager.readStreamAsString(inputStream)
        return raw to backupManager.validateBackupJson(raw)
    }

    suspend fun restoreBackup(rawJson: String): Result<BackupSummary> =
        backupManager.restoreFromJson(rawJson)
}
