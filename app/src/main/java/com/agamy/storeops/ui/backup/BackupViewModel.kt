package com.agamy.storeops.ui.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agamy.storeops.data.backup.BackupManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class BackupUiState(
    val isWorking: Boolean = false,
    val message: String? = null,
    val restoreCompleted: Boolean = false
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupManager: BackupManager
) : ViewModel() {
    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun exportBackup(destination: Uri) {
        if (_uiState.value.isWorking) return

        viewModelScope.launch {
            _uiState.value = BackupUiState(isWorking = true)

            _uiState.value = try {
                withContext(Dispatchers.IO) {
                    backupManager.exportBackup(destination)
                }
                BackupUiState(message = "تم حفظ النسخة الاحتياطية بنجاح")
            } catch (exception: Exception) {
                BackupUiState(
                    message = exception.message
                        ?: "حصلت مشكلة أثناء حفظ النسخة الاحتياطية"
                )
            }
        }
    }

    fun restoreBackup(source: Uri) {
        if (_uiState.value.isWorking) return

        viewModelScope.launch {
            _uiState.value = BackupUiState(isWorking = true)

            _uiState.value = try {
                withContext(Dispatchers.IO) {
                    backupManager.restoreBackup(source)
                }
                BackupUiState(
                    message = "تمت الاستعادة. لازم نعيد تشغيل التطبيق دلوقتي.",
                    restoreCompleted = true
                )
            } catch (exception: Exception) {
                BackupUiState(
                    message = exception.message
                        ?: "حصلت مشكلة أثناء استعادة النسخة الاحتياطية"
                )
            }
        }
    }

    fun clearMessage() {
        if (!_uiState.value.restoreCompleted) {
            _uiState.value = _uiState.value.copy(message = null)
        }
    }
}
