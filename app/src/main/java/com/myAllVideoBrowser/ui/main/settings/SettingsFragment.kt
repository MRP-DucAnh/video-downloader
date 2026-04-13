package com.myAllVideoBrowser.ui.main.settings

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.activity.addCallback
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.myAllVideoBrowser.R
import com.myAllVideoBrowser.databinding.FragmentSettingsBinding
import com.myAllVideoBrowser.ui.main.base.BaseFragment
import com.myAllVideoBrowser.ui.main.home.MainActivity
import com.myAllVideoBrowser.util.FileUtil
import com.myAllVideoBrowser.util.IntentUtil
import com.myAllVideoBrowser.util.SystemUtil
import javax.inject.Inject
import kotlinx.coroutines.launch

class SettingsFragment : BaseFragment() {

    companion object {
        fun newInstance() = SettingsFragment()
    }

    @Inject
    lateinit var fileUtil: FileUtil

    @Inject
    lateinit var intentUtil: IntentUtil

    @Inject
    lateinit var systemUtil: SystemUtil

    private lateinit var dataBinding: FragmentSettingsBinding
    private val settingsViewModel: SettingsViewModel by activityViewModels {
        (requireActivity() as MainActivity).viewModelFactory
    }

    private var lastSavedRegularThreadsCount = -1
    private var isRenderingState = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        dataBinding = FragmentSettingsBinding.inflate(inflater, container, false)

        return dataBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupSeekBarListeners()
        setupRadioGroupListener()
        handleUIEvents()
        bindClicks()
        collectUiState()

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            parentFragmentManager.popBackStack()
        }

        settingsViewModel.start()
    }

    override fun onDestroyView() {
        settingsViewModel.stop()
        super.onDestroyView()
    }

    private fun setupSeekBarListeners() {
        dataBinding.seekBarRegular.setOnSeekBarChangeListener(object :
            SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser && !isRenderingState) {
                    settingsViewModel.setRegularThreadsCount(progress)

                    if (lastSavedRegularThreadsCount == 1 && progress > 1) {
                        context?.let { showDownloadWarningDialog(it) }
                    }
                    lastSavedRegularThreadsCount = progress
                }
            }

            override fun onStartTrackingTouch(p0: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                seekBar?.let { settingsViewModel.setRegularThreadsCount(it.progress) }
            }
        })

        dataBinding.seekBarM3u8.setOnSeekBarChangeListener(object :
            SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser && !isRenderingState) {
                    settingsViewModel.setM3u8ThreadsCount(progress)
                }
            }

            override fun onStartTrackingTouch(p0: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                seekBar?.let { settingsViewModel.setM3u8ThreadsCount(it.progress) }
            }
        })

        dataBinding.seekBarAdsTreshold.setOnSeekBarChangeListener(object :
            SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser && !isRenderingState) {
                    settingsViewModel.setVideoDetectionTreshold(progress)
                }
            }

            override fun onStartTrackingTouch(p0: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                seekBar?.let { settingsViewModel.setVideoDetectionTreshold(it.progress) }
            }
        })
    }

    private fun setupRadioGroupListener() {
        dataBinding.storageOptions.setOnCheckedChangeListener { _, checkedId ->
            if (isRenderingState) return@setOnCheckedChangeListener
            when (checkedId) {
                R.id.option_sd_card -> settingsViewModel.setDownloadsFolderSdCard()
                R.id.option_hidden_folder -> settingsViewModel.setDownloadsFolderHidden()
                R.id.option_sd_app_folder -> settingsViewModel.setDownloadsFolderHiddenSdCard()
            }
        }
    }

    private fun handleUIEvents() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                settingsViewModel.events.collect { event ->
                    when (event) {
                        SettingsEvent.ClearCookies -> systemUtil.clearCookies(context)
                        SettingsEvent.OpenVideoFolder -> {
                            intentUtil.openVideoFolder(context, fileUtil.folderDir.path)
                        }
                    }
                }
            }
        }
    }

    private fun bindClicks() = with(dataBinding) {
        layoutClearCookie.setOnClickListener { settingsViewModel.clearCookies() }

        isAutoThemeCheckBox.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setIsAutoTheme(isChecked)
        }
        lockOrientationCheckBox.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setIsLockPortrait(isChecked)
        }
        drmEnabledCheckBox.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setIsDrmEnabled(isChecked)
        }
        showVideoAlertCheckBox.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) {
                if (isChecked) settingsViewModel.setShowVideoAlertOn()
                else settingsViewModel.setShowVideoAlertOff()
            }
        }
        showVideoActionButtonCheckBox.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) {
                if (isChecked) settingsViewModel.setShowVideoActionButtonOn()
                else settingsViewModel.setShowVideoActionButtonOff()
            }
        }
        findVideosByUrl.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setIsFindVideoByUrl(isChecked)
        }
        isCheckEveryRequestOnMp4.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setIsCheckEveryRequestOnVideo(isChecked)
        }
        isCheckEveryRequestOnM3u8.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setIsCheckIfEveryUrlOnM3u8(isChecked)
        }
        isCheckEveryRequestOnAudio.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setIsCheckOnAudio(isChecked)
        }
        isForceStreamDetection.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setForceStreamDetection(isChecked)
        }
        isUseLegacyM3u8Detection.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setUseLegacyM3u8Detection(isChecked)
        }
        isForceStreamDownloading.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setForceStreamDownloading(isChecked)
        }
        isAlwaysRemuxRegularDownloads.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setIsRemuxOnlyRegularDownloads(isChecked)
        }
        isRemuxOnlyLiveRegularDownloads.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setIsRemuxOnlyLiveRegularDownloads(isChecked)
        }
        isInterruptIntreceptedResources.setOnCheckedChangeListener { _, isChecked ->
            if (!isRenderingState) settingsViewModel.setIsInterruptInterceptedResources(isChecked)
        }
    }

    private fun collectUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                settingsViewModel.uiState.collect(::renderState)
            }
        }
    }

    private fun renderState(state: SettingsUiState) = with(dataBinding) {
        isRenderingState = true

        isAutoThemeCheckBox.isChecked = state.isAutoDarkMode
        lockOrientationCheckBox.isChecked = state.isLockPortrait
        drmEnabledCheckBox.isChecked = state.isDrmEnabled
        showVideoAlertCheckBox.isChecked = state.isShowVideoAlert
        showVideoActionButtonCheckBox.isChecked = state.isShowVideoActionButton
        findVideosByUrl.isChecked = state.isFindVideoByUrl
        isCheckEveryRequestOnMp4.isChecked = state.isCheckEveryRequestOnVideo
        isCheckEveryRequestOnM3u8.isChecked = state.isCheckIfEveryRequestOnM3u8
        isCheckEveryRequestOnAudio.isChecked = state.isCheckOnAudio
        isForceStreamDetection.isChecked = state.isForceStreamDetection
        isUseLegacyM3u8Detection.isChecked = state.isUseLegacyM3u8Detection
        isForceStreamDownloading.isChecked = state.isForceStreamDownloading
        isAlwaysRemuxRegularDownloads.isChecked = state.isAlwaysRemuxRegularDownloads
        isRemuxOnlyLiveRegularDownloads.isChecked = state.isRemuxOnlyLiveRegularDownloads
        isInterruptIntreceptedResources.isChecked = state.isInterruptInterceptedResources

        seekBarRegular.progress = state.regularThreadsCount
        seekBarM3u8.progress = state.m3u8ThreadsCount
        seekBarAdsTreshold.progress = state.videoDetectionThreshold

        regularThreadsCountText.text =
            getString(R.string.regular_threads_count) + state.regularThreadsCount
        m3u8ThreadsCountText.text =
            getString(R.string.m3u8_threads_count) + state.m3u8ThreadsCount

        val readableSize = FileUtil.getFileSizeReadable(state.videoDetectionThreshold.toDouble())
        adsTresholdText.text = getString(R.string.ads_detection_treshold) + " $readableSize"

        val checkedId = when (state.storageType) {
            StorageType.SD -> R.id.option_sd_card
            StorageType.HIDDEN -> R.id.option_hidden_folder
            StorageType.HIDDEN_SD -> R.id.option_sd_app_folder
        }
        if (storageOptions.checkedRadioButtonId != checkedId) {
            storageOptions.check(checkedId)
        }

        isRenderingState = false
    }

    private fun showDownloadWarningDialog(context: Context) {
        AlertDialog.Builder(context)
            .setTitle("Download Warning")
            .setMessage("Some downloads may be corrupted in multi-thread downloading, if you experience some issues, switch back to single thread download!")
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }
}
