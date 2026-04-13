package com.myAllVideoBrowser.ui.main.player

import android.net.Uri
import com.myAllVideoBrowser.ui.main.base.BaseViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject

class VideoPlayerViewModel @Inject constructor() : BaseViewModel() {

    var videoName: String = ""
        private set

    var videoUrl: Uri = Uri.EMPTY
        private set

    var videoHeaders: Map<String, String> = emptyMap()
        private set

    private val _stopPlayerEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val stopPlayerEvent = _stopPlayerEvent.asSharedFlow()

    fun setVideoName(value: String) {
        videoName = value
    }

    fun setVideoUrl(value: Uri) {
        videoUrl = value
    }

    fun setVideoHeaders(value: Map<String, String>) {
        videoHeaders = value
    }

    override fun start() {
    }

    override fun stop() {
        _stopPlayerEvent.tryEmit(Unit)
    }
}
