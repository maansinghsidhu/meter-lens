package io.appfactory.meterlens.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.meterlens.AppContainer
import io.appfactory.meterlens.R
import io.appfactory.meterlens.data.media.BitmapLumaExtractor
import io.appfactory.meterlens.domain.engine.SevenSegmentAndDrumClassifier
import io.appfactory.meterlens.domain.model.MeterDisplayStyle
import io.appfactory.meterlens.domain.model.NormalizedRect
import io.appfactory.meterlens.domain.model.OcrCaptureResult
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.platform.AppLocaleManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface OcrDigitAction {
    data class Select(val index: Int) : OcrDigitAction

    data class Cycle(val index: Int, val decimalPlaces: Int) : OcrDigitAction

    data class Step(val index: Int, val delta: Int, val decimalPlaces: Int) : OcrDigitAction
}

data class OcrScannerUiState(
    val torchEnabled: Boolean = false,
    val isFrozen: Boolean = false,
    val cameraUnavailable: Boolean = false,
    val displayStyle: MeterDisplayStyle = MeterDisplayStyle.SEVEN_SEGMENT_LCD,
    val roiBand: NormalizedRect = NormalizedRect(0.10f, 0.36f, 0.90f, 0.64f),
    val capturedBitmap: Bitmap? = null,
    val ocrResult: OcrCaptureResult? = null,
    val selectedDigitIndex: Int = 0,
    val statusNote: String = "Align meter digits inside the reticle band",
)

private fun Context.locStr(@StringRes resId: Int, vararg args: Any): String =
    AppLocaleManager.wrapContext(this).getString(resId, *args)

class OcrScannerViewModel(private val appContext: Context, private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(OcrScannerUiState(statusNote = appContext.locStr(R.string.ocr_status_align)))
    val state: StateFlow<OcrScannerUiState> = _state.asStateFlow()

    fun setDisplayStyle(style: MeterDisplayStyle) {
        _state.value = _state.value.copy(displayStyle = style)
    }

    fun toggleTorch() {
        _state.value = _state.value.copy(torchEnabled = !_state.value.torchEnabled)
    }

    fun toggleFreeze() {
        _state.value = _state.value.copy(isFrozen = !_state.value.isFrozen)
    }

    fun markCameraUnavailable() {
        _state.value =
            _state.value.copy(
                cameraUnavailable = true,
                statusNote = appContext.locStr(R.string.ocr_status_camera_unavailable),
            )
    }

    fun handleDigitAction(action: OcrDigitAction) {
        val current = _state.value.ocrResult
        when (action) {
            is OcrDigitAction.Select -> _state.value = _state.value.copy(selectedDigitIndex = action.index)
            is OcrDigitAction.Cycle -> {
                if (current != null && action.index in current.digits.indices) {
                    val d = current.digits[action.index]
                    val candidates = (listOf(d.digit) + d.alternatives).distinct()
                    val curIdx = candidates.indexOf(d.digit)
                    val nextChar =
                        if (candidates.size > 1 && curIdx >= 0 && curIdx + 1 < candidates.size) {
                            candidates[curIdx + 1]
                        } else {
                            ('0' + ((d.digit - '0' + 1) % 10))
                        }
                    updateDigitAt(action.index, nextChar, action.decimalPlaces)
                }
            }
            is OcrDigitAction.Step -> {
                if (current != null && action.index in current.digits.indices) {
                    val curVal = current.digits[action.index].digit - '0'
                    val nextVal = ((curVal + action.delta) % 10 + 10) % 10
                    updateDigitAt(action.index, ('0' + nextVal), action.decimalPlaces)
                }
            }
        }
    }

    private fun updateDigitAt(index: Int, newChar: Char, decimalPlaces: Int) {
        val current = _state.value.ocrResult ?: return
        val updated =
            current.digits.mapIndexed { idx, rec ->
                if (idx == index) rec.copy(digit = newChar, confidence = 1.0f) else rec
            }
        val rebuilt =
            SevenSegmentAndDrumClassifier.assembleResult(
                digits = updated,
                decimalPlaces = decimalPlaces,
                glareRiskScore = current.glareRiskScore,
                engineLabel = appContext.locStr(R.string.ocr_status_verified_suffix_format, current.engineLabel),
                displayStyle = current.displayStyle,
            )
        _state.value = _state.value.copy(ocrResult = rebuilt)
    }

    suspend fun processLiveFrame(bitmap: Bitmap, meter: UtilityMeter?) {
        val dialDigits = meter?.dialDigits ?: 6
        val decimals = meter?.decimalPlaces ?: 1
        val style = _state.value.displayStyle
        val res = container.meterOcrEngine.recognizeBitmap(bitmap, _state.value.roiBand, dialDigits, decimals, style)
        val note =
            when {
                res.glareRiskScore > 0.22f -> appContext.locStr(R.string.ocr_status_glare)
                res.overallConfidence >= 0.85f ->
                    appContext.locStr(R.string.ocr_status_strong_lock_format, (res.overallConfidence * 100).toInt())
                else -> appContext.locStr(R.string.ocr_status_reading_format, res.formattedValue)
            }
        _state.value = _state.value.copy(capturedBitmap = bitmap, ocrResult = res, statusNote = note)
    }

    fun analyzeImageUri(uri: Uri, meter: UtilityMeter?) {
        viewModelScope.launch {
            val decodeResult =
                withContext(Dispatchers.IO) {
                    BitmapLumaExtractor.decodeScaledBitmapFromUri(appContext, uri, maxDim = 1600)
                }
            val bmp = decodeResult.getOrNull()
            if (bmp == null) {
                val errMsg = decodeResult.exceptionOrNull()?.message
                    ?: appContext.locStr(R.string.ocr_status_decode_error)
                _state.value = _state.value.copy(statusNote = errMsg)
                return@launch
            }
            val style = _state.value.displayStyle
            runCatching {
                container.meterOcrEngine.recognizeBitmap(
                    bitmap = bmp,
                    roiNormalized = NormalizedRect(0.05f, 0.25f, 0.95f, 0.75f),
                    dialDigits = meter?.dialDigits ?: 6,
                    decimalPlaces = meter?.decimalPlaces ?: 1,
                    displayStyle = style,
                )
            }.onFailure { err ->
                if (err is CancellationException) throw err
                val reason = err.message ?: appContext.locStr(R.string.ocr_status_unexpected_error)
                _state.value =
                    _state.value.copy(
                        isFrozen = true,
                        capturedBitmap = bmp,
                        statusNote = appContext.locStr(R.string.ocr_status_failed_format, reason),
                    )
            }.onSuccess { res ->
                _state.value =
                    _state.value.copy(
                        isFrozen = true,
                        displayStyle = style,
                        capturedBitmap = bmp,
                        ocrResult = res,
                        statusNote = appContext.locStr(R.string.ocr_status_analyzed_format, res.engineLabel),
                    )
            }
        }
    }

    fun runSampleDialDemo(
        sampleDigits: String,
        meter: UtilityMeter?,
        addGlare: Boolean = false,
        forcedDisplayStyle: MeterDisplayStyle? = null,
    ) {
        viewModelScope.launch {
            val dialDigits = meter?.dialDigits ?: 6
            val decimals = meter?.decimalPlaces ?: 1
            val style = forcedDisplayStyle ?: _state.value.displayStyle
            val padded = sampleDigits.filter { it.isDigit() }.padStart(dialDigits, '0').take(dialDigits)
            val bmp = BitmapLumaExtractor.createSampleDialBitmap(padded, style, addGlare)
            val res =
                container.meterOcrEngine.recognizeBitmap(
                    bitmap = bmp,
                    roiNormalized = NormalizedRect(0f, 0f, 1f, 1f),
                    dialDigits = dialDigits,
                    decimalPlaces = decimals,
                    displayStyle = style,
                )
            _state.value =
                _state.value.copy(
                    isFrozen = true,
                    displayStyle = style,
                    capturedBitmap = bmp,
                    ocrResult = res,
                    statusNote =
                    if (addGlare) {
                        appContext.locStr(R.string.ocr_status_sample_glare_format, res.formattedValue)
                    } else {
                        appContext.locStr(
                            R.string.ocr_status_sample_decoded_format,
                            res.formattedValue,
                            res.engineLabel,
                        )
                    },
                )
        }
    }

    fun resetScan() {
        _state.value =
            _state.value.copy(
                isFrozen = false,
                capturedBitmap = null,
                ocrResult = null,
                selectedDigitIndex = 0,
                statusNote = appContext.locStr(R.string.ocr_status_align),
            )
    }

    class Factory(private val appContext: Context, private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = OcrScannerViewModel(appContext, container) as T
    }
}
