package com.myAllVideoBrowser.ui.main.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.viewModelScope
//import com.allVideoDownloaderXmaster.OpenForTesting
import com.myAllVideoBrowser.ui.main.base.BaseViewModel
import com.myAllVideoBrowser.util.FileUtil
import com.myAllVideoBrowser.util.SharedPrefHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.max

enum class StorageType {
    SD, HIDDEN, HIDDEN_SD
}

data class SettingsUiState(
    val isDrmEnabled: Boolean = false,
    val regularThreadsCount: Int = 1,
    val m3u8ThreadsCount: Int = 4,
    val videoDetectionThreshold: Int = 4 * 1024 * 1024,
    val storageType: StorageType = StorageType.SD,
    val isDesktopMode: Boolean = false,
    val isDarkMode: Boolean = false,
    val isAutoDarkMode: Boolean = true,
    val isLockPortrait: Boolean = false,
    val isCheckIfEveryRequestOnM3u8: Boolean = true,
    val isCheckOnAudio: Boolean = true,
    val isForceStreamDownloading: Boolean = false,
    val isForceStreamDetection: Boolean = false,
    val isAlwaysRemuxRegularDownloads: Boolean = false,
    val isRemuxOnlyLiveRegularDownloads: Boolean = false,
    val isInterruptInterceptedResources: Boolean = false,
    val isUseLegacyM3u8Detection: Boolean = false,
    val isShowVideoActionButton: Boolean = true,
    val isShowVideoAlert: Boolean = true,
    val isCheckEveryRequestOnVideo: Boolean = true,
    val isFindVideoByUrl: Boolean = true,
)

sealed interface SettingsEvent {
    data object ClearCookies : SettingsEvent
    data object OpenVideoFolder : SettingsEvent
}

//@OpenForTesting
class SettingsViewModel @Inject constructor(
    private val sharedPrefHelper: SharedPrefHelper,
) :
    BaseViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    private var isStarted = false

    override fun start() {
        if (isStarted) return
        isStarted = true

        viewModelScope.launch(Dispatchers.IO) {
            val isDark = sharedPrefHelper.isDarkMode()
            val storageType = when {
                sharedPrefHelper.getIsExternalUse() && !sharedPrefHelper.getIsAppDirUse() -> {
                    StorageType.SD
                }

                sharedPrefHelper.getIsAppDirUse() && sharedPrefHelper.getIsExternalUse() -> {
                    StorageType.HIDDEN_SD
                }

                else -> StorageType.HIDDEN
            }

            _uiState.value = SettingsUiState(
                isUseLegacyM3u8Detection = sharedPrefHelper.getIsUseLegacyM3u8Detection(),
                isAlwaysRemuxRegularDownloads = sharedPrefHelper.getIsProcessDownloadFfmpeg(),
                isRemuxOnlyLiveRegularDownloads = sharedPrefHelper.getIsProcessOnlyLiveDownloadFfmpeg(),
                isForceStreamDownloading = sharedPrefHelper.getIsForceStreamDownload(),
                isForceStreamDetection = sharedPrefHelper.getIsForceStreamDetection(),
                isInterruptInterceptedResources = sharedPrefHelper.getIsInterruptInterceptedResources(),
                isCheckIfEveryRequestOnM3u8 = sharedPrefHelper.getIsCheckEveryOnM3u8(),
                isDesktopMode = sharedPrefHelper.getIsDesktop(),
                isShowVideoAlert = sharedPrefHelper.isShowVideoAlert(),
                isShowVideoActionButton = sharedPrefHelper.isShowActionButton(),
                isCheckEveryRequestOnVideo = sharedPrefHelper.isCheckEveryRequestOnVideo(),
                isFindVideoByUrl = sharedPrefHelper.isFindVideoByUrl(),
                isAutoDarkMode = sharedPrefHelper.isAutoTheme(),
                isDarkMode = isDark,
                regularThreadsCount = sharedPrefHelper.getRegularDownloaderThreadCount(),
                m3u8ThreadsCount = sharedPrefHelper.getM3u8DownloaderThreadCount(),
                isCheckOnAudio = sharedPrefHelper.getIsCheckOnAudio(),
                videoDetectionThreshold = sharedPrefHelper.getVideoDetectionTreshold(),
                isLockPortrait = sharedPrefHelper.getIsLockPortrait(),
                isDrmEnabled = sharedPrefHelper.getIsDrmEnabled(),
                storageType = storageType,
            )

            applyDarkMode(isDark)
        }
    }

    override fun stop() {
    }

    fun isDarkModeEnabled(): Boolean = uiState.value.isDarkMode

    fun isAutoDarkModeEnabled(): Boolean = uiState.value.isAutoDarkMode

    fun isDesktopModeEnabled(): Boolean = uiState.value.isDesktopMode

    fun isLockPortraitEnabled(): Boolean = uiState.value.isLockPortrait

    fun isDrmEnabled(): Boolean = uiState.value.isDrmEnabled

    fun isCheckEveryRequestOnM3u8Enabled(): Boolean = uiState.value.isCheckIfEveryRequestOnM3u8

    fun isCheckOnAudioEnabled(): Boolean = uiState.value.isCheckOnAudio

    fun isCheckEveryRequestOnMp4VideoEnabled(): Boolean = uiState.value.isCheckEveryRequestOnVideo

    fun isFindVideoByUrlEnabled(): Boolean = uiState.value.isFindVideoByUrl

    fun shouldShowVideoAlert(): Boolean = uiState.value.isShowVideoAlert

    fun getVideoButtonState(): Boolean = uiState.value.isShowVideoActionButton

    fun getVideoAlertState(): Boolean = uiState.value.isShowVideoAlert

    fun currentState(): SettingsUiState = uiState.value

    fun setIsDrmEnabled(isEnabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isDrmEnabled = isEnabled) }
            sharedPrefHelper.setIsDrmEnabled(isEnabled)
        }
    }

    fun setUseLegacyM3u8Detection(isTurnedOn: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isUseLegacyM3u8Detection = isTurnedOn) }
            sharedPrefHelper.setIsUseLegacyM3u8Detection(isTurnedOn)
        }
    }

    fun setIsRemuxOnlyLiveRegularDownloads(isTurnedOn: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isRemuxOnlyLiveRegularDownloads = isTurnedOn) }
            sharedPrefHelper.setIsProcessOnlyLiveDownloadFfmpeg(isTurnedOn)
        }
    }

    fun setIsRemuxOnlyRegularDownloads(isTurnedOn: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isAlwaysRemuxRegularDownloads = isTurnedOn) }
            sharedPrefHelper.setIsProcessDownloadFfmpeg(isTurnedOn)
        }
    }


    fun setForceStreamDownloading(isTurnedOn: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isForceStreamDownloading = isTurnedOn) }
            sharedPrefHelper.setIsForceStreamDownload(isTurnedOn)
        }
    }

    fun setForceStreamDetection(isTurnedOn: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isForceStreamDetection = isTurnedOn) }
            sharedPrefHelper.setIsForceStreamDetection(isTurnedOn)
        }
    }

    fun setIsLockPortrait(isLock: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isLockPortrait = isLock) }
            sharedPrefHelper.setIsLockPortrait(isLock)
        }
    }

    fun clearCookies() {
        _events.tryEmit(SettingsEvent.ClearCookies)
    }

    fun setIsInterruptInterceptedResources(isTurnedOn: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isInterruptInterceptedResources = isTurnedOn) }
            sharedPrefHelper.setIsInterruptInterceptedResources(isTurnedOn)
        }
    }


    fun openVideoFolder() {
        _events.tryEmit(SettingsEvent.OpenVideoFolder)
    }

    fun setIsFindVideoByUrl(isFind: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isFindVideoByUrl = isFind) }
            sharedPrefHelper.saveIsFindByUrl(isFind)
        }
    }

    fun setIsCheckIfEveryUrlOnM3u8(isCheck: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isCheckIfEveryRequestOnM3u8 = isCheck) }
            sharedPrefHelper.saveIsCheckEveryOnM3u8(isCheck)
        }
    }

    fun setIsCheckOnAudio(isCheck: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isCheckOnAudio = isCheck) }
            sharedPrefHelper.saveIsCheckOnAudio(isCheck)
        }
    }

    fun setIsAutoTheme(isChecked: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isAutoDarkMode = isChecked) }
            sharedPrefHelper.setIsAutoTheme(isChecked)

            val isDark = sharedPrefHelper.isDarkMode()
            setIsDarkMode(isDark)
        }
    }

    fun setIsDarkMode(isDark: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isDarkMode = isDark) }
            delay(300)
            sharedPrefHelper.setIsDarkMode(isDark)
            applyDarkMode(isDark)
        }
    }

    fun setIsCheckEveryRequestOnVideo(isCheck: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isCheckEveryRequestOnVideo = isCheck) }
            sharedPrefHelper.saveIsCheck(isCheck)
        }
    }

    fun setIsDesktopMode(isDesktop: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isDesktopMode = isDesktop) }
            sharedPrefHelper.saveIsDesktop(isDesktop)
        }
    }

    fun setShowVideoAlertOn() {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isShowVideoAlert = true) }
            sharedPrefHelper.setIsShowVideoAlert(true)
        }
    }

    fun setShowVideoAlertOff() {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isShowVideoAlert = false) }
            sharedPrefHelper.setIsShowVideoAlert(false)
        }
    }

    fun setShowVideoActionButtonOn() {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isShowVideoActionButton = true) }
            sharedPrefHelper.setIsShowActionButton(true)
        }
    }

    fun setShowVideoActionButtonOff() {
        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(isShowVideoActionButton = false) }
            sharedPrefHelper.setIsShowActionButton(false)
        }
    }

    fun setIsFirstStart(isFirstStart: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            sharedPrefHelper.setIsFirstStart(isFirstStart)
        }
    }

    fun setM3u8ThreadsCount(progress: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val finalCount = max(1, progress)
            updateState { copy(m3u8ThreadsCount = finalCount) }
            sharedPrefHelper.setM3u8DownloaderThreadCount(finalCount)
        }
    }

    fun setRegularThreadsCount(progress: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val finalCount = max(1, progress)
            updateState { copy(regularThreadsCount = finalCount) }
            sharedPrefHelper.setRegularDownloaderThreadCount(finalCount)
        }
    }

    fun setDownloadsFolderSdCard() {
        FileUtil.IS_APP_DATA_DIR_USE = false
        FileUtil.IS_EXTERNAL_STORAGE_USE = true

        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(storageType = StorageType.SD) }
            sharedPrefHelper.setIsExternalUse(true)
            sharedPrefHelper.setIsAppDirUse(false)
        }
    }

    fun setDownloadsFolderHidden() {
        FileUtil.IS_APP_DATA_DIR_USE = true
        FileUtil.IS_EXTERNAL_STORAGE_USE = false

        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(storageType = StorageType.HIDDEN) }
            sharedPrefHelper.setIsExternalUse(false)
            sharedPrefHelper.setIsAppDirUse(true)
        }
    }

    fun setDownloadsFolderHiddenSdCard() {
        FileUtil.IS_APP_DATA_DIR_USE = true
        FileUtil.IS_EXTERNAL_STORAGE_USE = true

        viewModelScope.launch(Dispatchers.IO) {
            updateState { copy(storageType = StorageType.HIDDEN_SD) }
            sharedPrefHelper.setIsExternalUse(true)
            sharedPrefHelper.setIsAppDirUse(true)
        }
    }

    fun setVideoDetectionTreshold(progress: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val finalResult = max(0, progress)
            updateState { copy(videoDetectionThreshold = finalResult) }
            sharedPrefHelper.setVideoDetectionTreshold(finalResult)
        }
    }

    private fun updateState(transform: SettingsUiState.() -> SettingsUiState) {
        _uiState.update(transform)
    }

    private suspend fun applyDarkMode(isDark: Boolean) {
        withContext(Dispatchers.Main) {
            AppCompatDelegate.setDefaultNightMode(
                if (isDark) {
                    AppCompatDelegate.MODE_NIGHT_YES
                } else {
                    AppCompatDelegate.MODE_NIGHT_NO
                }
            )
        }
    }
}
