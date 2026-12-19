package com.noctuasilens.notas.data.security

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.media.ImageReader
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import java.util.concurrent.Executor

/**
 * Pure state/hysteresis evaluator for anti-peeping detection based on detected face count.
 *
 * Triggers `isPeeping = true` only after [triggerConsecutiveFrames] consecutive frames report
 * at least 2 faces, and clears back to `false` only after face count stays at `<= 1` for
 * [clearDelayMs] milliseconds continuously.
 */
class AntiPeepingEvaluator(
    private val triggerConsecutiveFrames: Int = 2,
    private val clearDelayMs: Long = 1_500L
) {
    init {
        require(triggerConsecutiveFrames >= 1) {
            "triggerConsecutiveFrames must be >= 1, got $triggerConsecutiveFrames"
        }
        require(clearDelayMs >= 0L) {
            "clearDelayMs must be >= 0, got $clearDelayMs"
        }
    }

    var isPeeping: Boolean = false
        private set

    private var consecutivePeepFrames: Int = 0
    private var clearSinceMs: Long? = null

    fun onFaceCount(faceCount: Int, nowMs: Long): Boolean {
        if (faceCount >= 2) {
            clearSinceMs = null
            consecutivePeepFrames++
            if (!isPeeping && consecutivePeepFrames >= triggerConsecutiveFrames) {
                isPeeping = true
            }
            return isPeeping
        }

        consecutivePeepFrames = 0
        if (!isPeeping) {
            clearSinceMs = null
            return false
        }

        val clearStart = clearSinceMs
        if (clearStart == null) {
            if (clearDelayMs == 0L) {
                isPeeping = false
            } else {
                clearSinceMs = nowMs
            }
        } else if (nowMs < clearStart) {
            // Handle negative clock skew safely by restarting the clear window from nowMs.
            clearSinceMs = nowMs
        } else if (nowMs - clearStart >= clearDelayMs) {
            isPeeping = false
            clearSinceMs = null
        }

        return isPeeping
    }

    fun reset() {
        isPeeping = false
        consecutivePeepFrames = 0
        clearSinceMs = null
    }
}

/**
 * Hardware Camera2 front-camera face-count monitor that detects shoulder-surfing without
 * saving, buffering, or transmitting any image frames.
 */
class AntiPeepingMonitor(
    context: Context,
    private val onPeepingChanged: (Boolean) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val evaluator = AntiPeepingEvaluator()
    private val lock = Any()

    private var isStarted: Boolean = false
    private var generation: Long = 0L
    private var lastDispatchedPeeping: Boolean = false
    private var handlerThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null
    private var imageReader: ImageReader? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.CAMERA
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        val cameraManager = appContext.getSystemService(CameraManager::class.java) ?: return false
        val config = findFrontFaceDetectCamera(cameraManager) ?: return false

        val bgHandler: Handler
        val currentGen: Long
        synchronized(lock) {
            if (isStarted) {
                return true
            }

            val thread = HandlerThread("noctua-anti-peep-cam").apply { start() }
            val handler = Handler(thread.looper)
            val reader = ImageReader.newInstance(
                PREVIEW_WIDTH_PX,
                PREVIEW_HEIGHT_PX,
                ImageFormat.YUV_420_888,
                MAX_IMAGES
            ).apply {
                setOnImageAvailableListener({ r ->
                    // Discard immediately; zero frames are ever retained or written to disk.
                    r.acquireLatestImage()?.close()
                }, handler)
            }

            generation++
            currentGen = generation
            isStarted = true
            lastDispatchedPeeping = false
            evaluator.reset()
            handlerThread = thread
            backgroundHandler = handler
            imageReader = reader
            bgHandler = handler
        }

        val stateCallback = object : CameraDevice.StateCallback() {
            override fun onOpened(camera: CameraDevice) {
                val reader: ImageReader?
                val handler: Handler?
                synchronized(lock) {
                    if (!isStarted || generation != currentGen) {
                        runCatching { camera.close() }
                        return
                    }
                    cameraDevice = camera
                    reader = imageReader
                    handler = backgroundHandler
                }
                if (reader == null || handler == null) {
                    stop()
                    return
                }
                startFaceDetectSession(camera, reader, handler, config.faceDetectMode, currentGen)
            }

            override fun onDisconnected(camera: CameraDevice) {
                runCatching { camera.close() }
                stopIfCurrentGeneration(currentGen)
            }

            override fun onError(camera: CameraDevice, error: Int) {
                runCatching { camera.close() }
                stopIfCurrentGeneration(currentGen)
            }
        }

        return try {
            cameraManager.openCamera(config.cameraId, stateCallback, bgHandler)
            true
        } catch (_: SecurityException) {
            stop()
            false
        } catch (_: CameraAccessException) {
            stop()
            false
        } catch (_: IllegalArgumentException) {
            stop()
            false
        } catch (_: IllegalStateException) {
            stop()
            false
        }
    }

    fun stop() {
        val sessionToClose: CameraCaptureSession?
        val deviceToClose: CameraDevice?
        val readerToClose: ImageReader?
        val threadToStop: HandlerThread?

        synchronized(lock) {
            generation++
            isStarted = false
            lastDispatchedPeeping = false
            evaluator.reset()

            sessionToClose = captureSession
            captureSession = null
            deviceToClose = cameraDevice
            cameraDevice = null
            readerToClose = imageReader
            imageReader = null
            threadToStop = handlerThread
            handlerThread = null
            backgroundHandler = null
        }

        mainHandler.removeCallbacksAndMessages(null)
        runCatching { sessionToClose?.stopRepeating() }
        runCatching { sessionToClose?.close() }
        runCatching { deviceToClose?.close() }
        runCatching { readerToClose?.close() }
        runCatching { threadToStop?.quitSafely() }

        dispatchPeepingOnMain(peeping = false, expectedGeneration = null)
    }

    private fun stopIfCurrentGeneration(expectedGeneration: Long) {
        val shouldStop = synchronized(lock) {
            isStarted && generation == expectedGeneration
        }
        if (shouldStop) {
            stop()
        }
    }

    private fun startFaceDetectSession(
        camera: CameraDevice,
        reader: ImageReader,
        bgHandler: Handler,
        faceDetectMode: Int,
        expectedGen: Long
    ) {
        val captureCallback = object : CameraCaptureSession.CaptureCallback() {
            override fun onCaptureCompleted(
                session: CameraCaptureSession,
                request: CaptureRequest,
                result: TotalCaptureResult
            ) {
                val faceCount = result.get(CaptureResult.STATISTICS_FACES)?.size ?: 0
                val nowMs = SystemClock.elapsedRealtime()
                val newStateToEmit: Boolean? = synchronized(lock) {
                    if (!isStarted || generation != expectedGen) {
                        null
                    } else {
                        val peeping = evaluator.onFaceCount(faceCount, nowMs)
                        if (peeping != lastDispatchedPeeping) {
                            lastDispatchedPeeping = peeping
                            peeping
                        } else {
                            null
                        }
                    }
                }
                if (newStateToEmit != null) {
                    dispatchPeepingOnMain(newStateToEmit, expectedGen)
                }
            }
        }

        val sessionCallback = object : CameraCaptureSession.StateCallback() {
            override fun onConfigured(session: CameraCaptureSession) {
                val canProceed = synchronized(lock) {
                    if (!isStarted || generation != expectedGen || cameraDevice !== camera) {
                        false
                    } else {
                        captureSession = session
                        true
                    }
                }
                if (!canProceed) {
                    runCatching { session.close() }
                    return
                }

                val repeatingStarted = runCatching {
                    val request = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                        addTarget(reader.surface)
                        set(CaptureRequest.STATISTICS_FACE_DETECT_MODE, faceDetectMode)
                    }.build()
                    session.setRepeatingRequest(request, captureCallback, bgHandler)
                }.isSuccess

                if (!repeatingStarted) {
                    stopIfCurrentGeneration(expectedGen)
                }
            }

            override fun onConfigureFailed(session: CameraCaptureSession) {
                runCatching { session.close() }
                stopIfCurrentGeneration(expectedGen)
            }
        }

        val sessionCreated = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val executor = Executor { runnable -> bgHandler.post(runnable) }
                val config = SessionConfiguration(
                    SessionConfiguration.SESSION_REGULAR,
                    listOf(OutputConfiguration(reader.surface)),
                    executor,
                    sessionCallback
                )
                camera.createCaptureSession(config)
            } else {
                @Suppress("DEPRECATION")
                camera.createCaptureSession(listOf(reader.surface), sessionCallback, bgHandler)
            }
        }.isSuccess

        if (!sessionCreated) {
            stopIfCurrentGeneration(expectedGen)
        }
    }

    private fun dispatchPeepingOnMain(peeping: Boolean, expectedGeneration: Long?) {
        val action = Runnable {
            if (expectedGeneration != null) {
                val valid = synchronized(lock) { isStarted && generation == expectedGeneration }
                if (!valid) return@Runnable
            }
            onPeepingChanged(peeping)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run()
        } else {
            mainHandler.post(action)
        }
    }

    private data class FrontCameraConfig(
        val cameraId: String,
        val faceDetectMode: Int
    )

    companion object {
        private const val PREVIEW_WIDTH_PX = 160
        private const val PREVIEW_HEIGHT_PX = 120
        private const val MAX_IMAGES = 2

        fun isSupported(context: Context): Boolean {
            return runCatching {
                val manager = context.applicationContext.getSystemService(CameraManager::class.java)
                    ?: return false
                findFrontFaceDetectCamera(manager) != null
            }.getOrDefault(false)
        }

        private fun findFrontFaceDetectCamera(manager: CameraManager): FrontCameraConfig? {
            return runCatching {
                for (cameraId in manager.cameraIdList) {
                    val characteristics = manager.getCameraCharacteristics(cameraId)
                    val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                    if (facing != CameraCharacteristics.LENS_FACING_FRONT) {
                        continue
                    }
                    val modes = characteristics.get(
                        CameraCharacteristics.STATISTICS_INFO_AVAILABLE_FACE_DETECT_MODES
                    ) ?: continue

                    val preferredMode = when {
                        modes.contains(CameraMetadata.STATISTICS_FACE_DETECT_MODE_SIMPLE) ->
                            CameraMetadata.STATISTICS_FACE_DETECT_MODE_SIMPLE
                        modes.contains(CameraMetadata.STATISTICS_FACE_DETECT_MODE_FULL) ->
                            CameraMetadata.STATISTICS_FACE_DETECT_MODE_FULL
                        else -> null
                    }
                    if (preferredMode != null) {
                        return@runCatching FrontCameraConfig(cameraId, preferredMode)
                    }
                }
                null
            }.getOrNull()
        }
    }
}
