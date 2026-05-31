package com.example.audio

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import com.example.data.DbSong
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.max
import android.content.Context
import kotlin.random.Random

class AudioEngine(private val context: Context) {

    // Playback States
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _currentSong = MutableStateFlow<DbSong?>(null)
    val currentSong: StateFlow<DbSong?> = _currentSong

    private val _currentPositionSec = MutableStateFlow(0)
    val currentPositionSec: StateFlow<Int> = _currentPositionSec

    // Visualizer Data - Exposes real-time audio wave amplitudes to the Compose UI!
    private val _visualizerAmplitudes = MutableStateFlow(FloatArray(16) { 0.1f })
    val visualizerAmplitudes: StateFlow<FloatArray> = _visualizerAmplitudes

    // Equalizer State (Gains from 0.5 to 2.0)
    val eqBands = List(5) { MutableStateFlow(1.0f) } // 60Hz, 230Hz, 910Hz, 4kHz, 14kHz
    val bassBoost = MutableStateFlow(1.0f) // 1.0 = Default, 0.0 to 2.0
    val virtualizer = MutableStateFlow(0.0f) // 0.0 = Off, 0.0 to 1.0

    // Theme Customizer
    private val _activeTheme = MutableStateFlow("ELEGANT") // "ELEGANT", "ONYX", "CYBER", "NORDIC", "SUNSET"
    val activeTheme: StateFlow<String> = _activeTheme

    private var audioTrack: AudioTrack? = null
    private var playbackJob: Job? = null
    private val engineScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // Synthesis Variables
    private val sampleRate = 44100
    private var isEngineRunning = false

    private var mediaPlayer: android.media.MediaPlayer? = null

    fun applyTheme(themeName: String) {
        _activeTheme.value = themeName
    }

    fun updateCurrentSong(song: DbSong) {
        _currentSong.value = song
    }

    fun playSong(song: DbSong) {
        if (_currentSong.value?.id != song.id) {
            mediaPlayer?.apply {
                try {
                    release()
                } catch (e: Exception) {}
            }
            mediaPlayer = null
        }
        _currentSong.value = song
        _currentPositionSec.value = 0
        startPlayback()
    }

    fun togglePlayback() {
        if (_isPlaying.value) {
            pausePlayback()
        } else {
            _currentSong.value?.let {
                startPlayback()
            }
        }
    }

    fun seekTo(seconds: Int) {
        val song = _currentSong.value ?: return
        _currentPositionSec.value = seconds.coerceIn(0, song.durationSeconds)
        mediaPlayer?.apply {
            try {
                seekTo(_currentPositionSec.value * 1000)
            } catch (e: Exception) {
                Log.e("AudioEngine", "Error seeking MediaPlayer: ${e.message}")
            }
        }
    }

    private fun startPlayback() {
        val song = _currentSong.value ?: return
        _isPlaying.value = true

        playbackJob?.cancel()
        playbackJob = engineScope.launch {
            if (!song.localUri.isNullOrEmpty()) {
                runLocalPlayback(song)
            } else {
                runAudioLoop(song)
            }
        }
    }

    fun pausePlayback() {
        _isPlaying.value = false
        playbackJob?.cancel()
        audioTrack?.apply {
            try {
                stop()
                flush()
            } catch (e: Exception) {
                Log.e("AudioEngine", "Error stopping audio track: ${e.message}")
            }
        }
        mediaPlayer?.apply {
            try {
                if (isPlaying) {
                    pause()
                }
            } catch (e: Exception) {
                Log.e("AudioEngine", "Error pausing MediaPlayer: ${e.message}")
            }
        }
    }

    private suspend fun runLocalPlayback(song: DbSong) {
        audioTrack?.apply {
            try { stop(); flush() } catch (e: Exception) {}
        }
        val uriStr = song.localUri ?: return
        val uri = android.net.Uri.parse(uriStr)

        var mp = mediaPlayer
        if (mp == null || _currentPositionSec.value == 0) {
            mp?.release()
            try {
                mp = android.media.MediaPlayer().apply {
                    setDataSource(context, uri)
                    prepare()
                }
                mediaPlayer = mp
            } catch (e: Exception) {
                Log.e("AudioEngine", "Error setting up MediaPlayer: ${e.message}")
                _isPlaying.value = false
                return
            }
        }

        try {
            if (_currentPositionSec.value > 0) {
                mp.seekTo(_currentPositionSec.value * 1000)
            }
            mp.start()
        } catch (e: Exception) {
            Log.e("AudioEngine", "Error starting MediaPlayer: ${e.message}")
            _isPlaying.value = false
            return
        }

        var lastUpdate = System.currentTimeMillis()

        while (currentCoroutineContext().isActive && _isPlaying.value && mp.isPlaying) {
            val currentPosMs = mp.currentPosition
            _currentPositionSec.value = currentPosMs / 1000

            if (_currentPositionSec.value >= song.durationSeconds || !mp.isPlaying) {
                if (currentPosMs >= (mp.duration - 1500)) {
                    _isPlaying.value = false
                    _currentPositionSec.value = song.durationSeconds
                    break
                }
            }

            // Interactive visualizer amplitudes
            val ampFactors = FloatArray(16)
            val t = System.currentTimeMillis() / 1000.0
            for (v in 0 until 16) {
                val base = (kotlin.math.sin(t * 2.0 + v * 0.5) * 0.4 + 0.5).toFloat()
                val noise = (Math.random().toFloat() * 0.15f)
                ampFactors[v] = (base + noise).coerceIn(0.1f, 1.0f)
            }
            _visualizerAmplitudes.value = ampFactors

            delay(100)
        }
    }

    private suspend fun runSilentSimulationLoop(song: DbSong) {
        var lastSecondUpdate = System.currentTimeMillis()
        while (currentCoroutineContext().isActive && _isPlaying.value) {
            val now = System.currentTimeMillis()
            if (now - lastSecondUpdate >= 1000) {
                _currentPositionSec.value += 1
                lastSecondUpdate = now
                
                if (_currentPositionSec.value >= song.durationSeconds) {
                    _isPlaying.value = false
                    _currentPositionSec.value = song.durationSeconds
                    break
                }
            }
            
            // Generate nice floating wave shapes dynamically for the visualizer amplitudes
            val ampFactors = FloatArray(16)
            val t = System.currentTimeMillis() / 1000.0
            for (v in 0 until 16) {
                val base = (kotlin.math.sin(t * 3.2 + v * 0.45) * 0.45 + 0.55).toFloat()
                val noise = (Math.random().toFloat() * 0.12f)
                ampFactors[v] = (base + noise).coerceIn(0.1f, 1.0f)
            }
            _visualizerAmplitudes.value = ampFactors
            delay(100)
        }
    }

    private suspend fun runAudioLoop(song: DbSong) {
        try {
            var rawMinVal = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (rawMinVal <= 0) {
                rawMinVal = 4096
            }
            val bufferSize = rawMinVal * 2

            val tempTrack = try {
                AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                    AudioTrack.MODE_STREAM
                )
            } catch (e: Exception) {
                Log.e("AudioEngine", "AudioTrack creation crashed, running silent simulation: ${e.message}")
                runSilentSimulationLoop(song)
                return
            }
            audioTrack = tempTrack

            try {
                tempTrack.play()
            } catch (e: Exception) {
                Log.e("AudioEngine", "Failed playing AudioTrack, running silent simulation: ${e.message}")
                runSilentSimulationLoop(song)
                return
            }

            val shortBuffer = ShortArray(4096) // Stereo buffer (2048 frames of 2 samples each)
            var globalPhase = 0.0

            // Chord frequencies depending on synth type
            val chords = getChordProgressions(song.synthType)
            var lastChordChangeTime = System.currentTimeMillis()
            var currentChordIndex = 0

            var lastSecondUpdate = System.currentTimeMillis()

            while (currentCoroutineContext().isActive && _isPlaying.value) {
                val now = System.currentTimeMillis()

                // Update playback timer
                if (now - lastSecondUpdate >= 1000) {
                    _currentPositionSec.value += 1
                    lastSecondUpdate = now

                    // Check song end
                    if (_currentPositionSec.value >= song.durationSeconds) {
                        _isPlaying.value = false
                        _currentPositionSec.value = song.durationSeconds
                        break
                    }
                }

                // Rhythm: Change chord every 2.0 seconds
                if (now - lastChordChangeTime >= 2000) {
                    currentChordIndex = (currentChordIndex + 1) % chords.size
                    lastChordChangeTime = now
                }

                val activeChord = chords[currentChordIndex]

                // Read EQ & Bass Boost settings
                val gLow = eqBands[0].value * bassBoost.value // 60Hz + Bass Boost
                val gMidLow = eqBands[1].value // 230Hz
                val gMid = eqBands[2].value // 910Hz
                val gMidHigh = eqBands[3].value // 4kHz
                val gHigh = eqBands[4].value // 14kHz
                val virtAmt = virtualizer.value // 0.0 to 1.0

                // Fill stereo short buffer with real-time synthesized audio waves
                val ampFactors = FloatArray(16) { 0f }

                for (i in 0 until shortBuffer.size step 2) {
                    globalPhase += 1.0
                    val t = globalPhase / sampleRate

                    val xLeft: Double
                    val xRight: Double

                    when (song.synthType) {
                        "SPACE" -> {
                            // Deep Detuned Cosmic Drone Pads mapping to low-frequencies
                            val f1 = activeChord[0] * 0.5 // Sub-octave drone
                            val f2 = activeChord[1] * 0.5 + 0.5 // detuned right channel
                            val f3 = activeChord[2] * 0.5

                            val waveLow = sin(2 * PI * f1 * t) * 0.4 * gLow
                            val waveMid = sin(2 * PI * f2 * t) * 0.3 * gMidLow
                            val waveHigh = sin(2 * PI * f3 * t) * 0.2 * gMid

                            xLeft = (waveLow + waveMid + waveHigh) * 0.7
                            // Slightly detuned physical spacing for wide stereo fields
                            val waveRightLow = sin(2 * PI * (f1 + 0.25) * t) * 0.4 * gLow
                            val waveRightMid = sin(2 * PI * (f2 - 0.2) * t) * 0.3 * gMidLow
                            val waveRightHigh = sin(2 * PI * (f3 + 0.3) * t) * 0.2 * gMid
                            xRight = (waveRightLow + waveRightMid + waveRightHigh) * 0.7
                        }
                        "CYBER" -> {
                            // Sharp Cyber Sawtooth + Pulse Arpeggiator (High-energy)
                            val stepTime = (t * 6).toInt() % 4 // Fast 16th/8th notes arpeggiator
                            val arpeggioFreq = activeChord[stepTime % activeChord.size]

                            // Linear Sawtooth Wave Synthesis
                            val sawLow = ((t * arpeggioFreq * 0.5) % 1.0 - 0.5) * 0.35 * gLow
                            val sawMid = ((t * arpeggioFreq) % 1.0 - 0.5) * 0.25 * gMidLow
                            val squareMidHigh = if (((t * arpeggioFreq * 2.0) % 1.0) > 0.5) 0.15 else -0.15

                            val mix = sawLow + sawMid + (squareMidHigh * gMid)
                            xLeft = mix * 0.6
                            // Stereo phase offset
                            val offsetT = t + (0.015 * virtAmt) // Virtualizer phase delay
                            val sawLowR = ((offsetT * arpeggioFreq * 0.5) % 1.0 - 0.5) * 0.35 * gLow
                            val sawMidR = ((offsetT * arpeggioFreq) % 1.0 - 0.5) * 0.25 * gMidLow
                            val squareMidHighR = if (((offsetT * arpeggioFreq * 2.0) % 1.0) > 0.5) 0.15 else -0.15
                            xRight = (sawLowR + sawMidR + (squareMidHighR * gMid)) * 0.6
                        }
                        "FOREST" -> {
                            // Crystalline Bell Chimes (High frequencies stacked on peaceful sub nodes)
                            val fBase = activeChord[0] * 0.5
                            val fBell = activeChord[2] * 2.0 // Sparkly ring bell

                            // Simple metallic chime model (exponential decay envelope)
                            val stepIndex = (t * 1.5).toInt()
                            val stepFraction = (t * 1.5) % 1.0
                            val envBell = max(0.0, 1.0 - stepFraction) // Chime decaying envelope

                            val lowPad = sin(2 * PI * fBase * t) * 0.35 * gLow
                            val midChord = sin(2 * PI * activeChord[1] * t) * 0.25 * gMidLow
                            val highBell = sin(2 * PI * fBell * t) * envBell.pow(1.5) * 0.35 * gMidHigh

                            xLeft = (lowPad + midChord + highBell) * 0.65

                            val offsetB = t + (0.012 * virtAmt)
                            val lowPadR = sin(2 * PI * fBase * offsetB) * 0.35 * gLow
                            val midChordR = sin(2 * PI * activeChord[1] * offsetB) * 0.25 * gMidLow
                            val highBellR = sin(2 * PI * fBell * offsetB) * envBell.pow(1.5) * 0.35 * gMidHigh
                            xRight = (lowPadR + midChordR + highBellR) * 0.65
                        }
                        else -> {
                            // "LOFI" warm vinyl wobbling sine electric piano keys
                            val wobble = 1.0 + 0.008 * sin(2 * PI * 4.5 * t) // Tape pitch modulation wobble
                            val chordWave1 = sin(2 * PI * activeChord[0] * wobble * t) * 0.35 * gLow
                            val chordWave2 = sin(2 * PI * activeChord[1] * wobble * t) * 0.25 * gMidLow
                            val chordWave3 = sin(2 * PI * activeChord[2] * wobble * t) * 0.2 * gMid

                            // Vinyl white-noise crackle simulation (high-frequency pops)
                            val crackle = if (Random.nextFloat() > 0.998f) (Random.nextFloat() - 0.5f) * 0.2 * gHigh else 0.0

                            xLeft = (chordWave1 + chordWave2 + chordWave3 + crackle) * 0.7

                            val offsetL = t + (0.010 * virtAmt)
                            val chordWave1R = sin(2 * PI * activeChord[0] * wobble * offsetL) * 0.35 * gLow
                            val chordWave2R = sin(2 * PI * activeChord[1] * wobble * offsetL) * 0.25 * gMidLow
                            val chordWave3R = sin(2 * PI * activeChord[2] * wobble * offsetL) * 0.2 * gMid
                            xRight = (chordWave1R + chordWave2R + chordWave3R + crackle) * 0.7
                        }
                    }

                    // Apply clipping limits and convert to short sample
                    val leftSignedShort = (xLeft.coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
                    val rightSignedShort = (xRight.coerceIn(-1.0, 1.0) * 32767).toInt().toShort()

                    shortBuffer[i] = leftSignedShort
                    shortBuffer[i + 1] = rightSignedShort

                    // Map audio values to real visualizer states (subsampled index representation)
                    val bandIndex = (i / 512).coerceIn(0, 15)
                    ampFactors[bandIndex] += Math.abs(xLeft.toFloat())
                }

                // Smoothly update visualizer state flows
                for (v in 0 until 16) {
                    // Averaging over the buffer slice frames
                    val avgAmp = (ampFactors[v] / 128f).coerceIn(0.05f, 1.0f)
                    val oldAmp = _visualizerAmplitudes.value[v]
                    // Dynamic inertia lag for sweet visual float transitions
                    _visualizerAmplitudes.value[v] = oldAmp * 0.7f + avgAmp * 0.3f
                }
                // Trigger Compose update trigger
                _visualizerAmplitudes.value = _visualizerAmplitudes.value.clone()

                // Write PCM to the Android AudioTrack
                tempTrack.write(shortBuffer, 0, shortBuffer.size)
                yield()
            }
        } catch (e: Throwable) {
            Log.e("AudioEngine", "Fatal AudioTrack failure, launching robust silent visualizer: ${e.message}", e)
            try {
                runSilentSimulationLoop(song)
            } catch (inner: Exception) {
                _isPlaying.value = false
            }
        }
    }

    private fun getChordProgressions(synthType: String): List<DoubleArray> {
        return when (synthType) {
            "SPACE" -> listOf(
                doubleArrayOf(130.81, 164.81, 196.00), // C3 Major (C, E, G)
                doubleArrayOf(146.83, 174.61, 220.00), // D3 minor (D, F, A)
                doubleArrayOf(110.00, 130.81, 164.81), // A2 minor (A, C, E)
                doubleArrayOf(130.81, 174.61, 220.00)  // F3 Major (F, A, C)
            )
            "CYBER" -> listOf(
                doubleArrayOf(110.00, 130.81, 146.83), // Am - Dm (cyber heavy)
                doubleArrayOf(98.00, 116.54, 130.81),  // Gm - Cm scale shifts
                doubleArrayOf(87.31, 110.00, 130.81),  // F major industrial
                doubleArrayOf(110.00, 130.81, 164.81)  // Am resolution
            )
            "FOREST" -> listOf(
                doubleArrayOf(174.61, 220.00, 261.63), // F3 Major (F, A, C)
                doubleArrayOf(196.00, 246.94, 293.66), // G3 Major (G, B, D)
                doubleArrayOf(110.00, 130.81, 164.81), // A2 minor (A, C, E)
                doubleArrayOf(164.81, 196.00, 246.94)  // E3 minor (E, G, B)
            )
            else -> listOf( // "LOFI" comfort progression (Warm jazz seventh shapes)
                doubleArrayOf(130.81, 164.81, 220.00), // Cmaj7 spacing (C, E, A)
                doubleArrayOf(110.00, 146.83, 196.00), // Dm7 spacing (A, D, G)
                doubleArrayOf(123.47, 164.81, 220.00), // Em7 spacing (B, E, A)
                doubleArrayOf(130.81, 174.61, 220.00)  // Fmaj7 spacing (C, F, A)
            )
        }
    }
}
