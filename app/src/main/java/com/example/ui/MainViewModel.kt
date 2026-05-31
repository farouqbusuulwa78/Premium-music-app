package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioEngine
import com.example.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)
    val audioEngine = AudioEngine(application)

    // Database flow inputs
    val songsList: StateFlow<List<DbSong>> = repository.allSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteSongs: StateFlow<List<DbSong>> = repository.favoriteSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistsList: StateFlow<List<DbPlaylist>> = repository.allPlaylists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Simulated Network & Download state
    val isOnline = MutableStateFlow(true)
    val offlinePlayError = MutableStateFlow<String?>(null)
    val downloadProgress = MutableStateFlow<Map<Long, Float>>(emptyMap()) // songId -> progress (0f to 1f)

    // Currently playing info
    val isPlaying: StateFlow<Boolean> = audioEngine.isPlaying
    val currentSong: StateFlow<DbSong?> = audioEngine.currentSong
    val currentPositionSec: StateFlow<Int> = audioEngine.currentPositionSec
    val visualizerAmplitudes: StateFlow<FloatArray> = audioEngine.visualizerAmplitudes
    val activeTheme: StateFlow<String> = audioEngine.activeTheme

    // Playback Queue management
    private val _currentQueue = MutableStateFlow<List<DbSong>>(emptyList())
    val currentQueue: StateFlow<List<DbSong>> = _currentQueue

    val isShuffle = MutableStateFlow(false)
    val repeatMode = MutableStateFlow("OFF") // "OFF", "ALL", "ONE"

    // Equalizer Preset selection
    private val _selectedEqPreset = MutableStateFlow("Flat")
    val selectedEqPreset: StateFlow<String> = _selectedEqPreset

    // Sleep Timer
    private val _sleepMinutesLeft = MutableStateFlow(0)
    val sleepMinutesLeft: StateFlow<Int> = _sleepMinutesLeft
    private var sleepTimerJob: Job? = null

    // Lyric synchronizer: Returns the currently active line of lyrics
    val currentLyricLine = combine(currentSong, currentPositionSec) { song, pos ->
        if (song == null) return@combine ""
        parseCurrentLyricLine(song.lyricData, pos)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    // --- MUSIC RECOMMENDER ENGINE ---
    private val recentHistory = repository.getRecentHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recommendedSongs: StateFlow<List<DbSong>> = combine(
        songsList,
        favoriteSongs,
        recentHistory
    ) { all, favorites, history ->
        if (all.isEmpty()) return@combine emptyList<DbSong>()

        val synthTypeAffinities = mutableMapOf<String, Float>()
        val artistAffinities = mutableMapOf<String, Float>()

        favorites.forEach { fav ->
            synthTypeAffinities[fav.synthType] = (synthTypeAffinities[fav.synthType] ?: 0f) + 4.0f
            artistAffinities[fav.artist] = (artistAffinities[fav.artist] ?: 0f) + 3.0f
        }

        history.forEachIndexed { index, hist ->
            val song = all.find { it.id == hist.songId }
            if (song != null) {
                val recencyWeight = (20 - index).coerceAtLeast(1) * 0.25f
                synthTypeAffinities[song.synthType] = (synthTypeAffinities[song.synthType] ?: 0f) + 1.0f * recencyWeight
                artistAffinities[song.artist] = (artistAffinities[song.artist] ?: 0f) + 2.0f * recencyWeight
            }
        }

        if (synthTypeAffinities.isEmpty()) {
            synthTypeAffinities["LOFI"] = 1.0f
            synthTypeAffinities["CYBER"] = 1.0f
        }

        val favoriteIds = favorites.map { it.id }.toSet()
        val historyIds = history.map { it.songId }.toSet()

        val candidates = all.filter { song ->
            song.id !in favoriteIds
        }

        val scoredSongs = candidates.map { song ->
            var score = 0f
            score += synthTypeAffinities[song.synthType] ?: 0f
            score += (artistAffinities[song.artist] ?: 0f) * 1.5f
            if (song.id in historyIds) {
                score -= 1.5f // decay slightly to explore *brand new* content
            }
            score += (Math.random().toFloat() * 1.0f) // tiny flavor noise
            song to score
        }

        val sorted = scoredSongs.sortedByDescending { it.second }.map { it.first }
        if (sorted.size > 5) sorted.take(5) else sorted
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recommendedArtists: StateFlow<List<String>> = combine(
        songsList,
        favoriteSongs,
        recentHistory
    ) { all, favorites, history ->
        if (all.isEmpty()) return@combine listOf("Synthesizer Club", "Outrun Records", "Cosmo Pad Project")

        val genreScores = mutableMapOf<String, Float>()
        favorites.forEach { genreScores[it.synthType] = (genreScores[it.synthType] ?: 0f) + 2f }
        history.forEach { hist ->
            val song = all.find { it.id == hist.songId }
            if (song != null) {
                genreScores[song.synthType] = (genreScores[song.synthType] ?: 0f) + 1f
            }
        }

        val topSynthTypes = genreScores.entries.sortedByDescending { it.value }.map { it.key }
        val likedArtists = favorites.map { it.artist }.toSet()

        val newArtists = all.filter { song ->
            song.synthType in topSynthTypes && song.artist !in likedArtists
        }.map { it.artist }.distinct()

        if (newArtists.isNotEmpty()) {
            newArtists.take(4)
        } else {
            all.map { it.artist }.distinct().filter { it !in likedArtists }.take(4)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("Outrun Records", "Cosmo Pad Project"))

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.checkAndSeedDatabase()
            }
            // Set queue initially to seeded songs once loaded
            songsList.filter { it.isNotEmpty() }.first().let {
                _currentQueue.value = it
                if (audioEngine.currentSong.value == null && it.isNotEmpty()) {
                    audioEngine.updateCurrentSong(it.first())
                }
            }
        }
    }

    // --- SIMULATED CONNECTIVITY & OFFLINE ACTIONS ---

    fun toggleOnlineStatus() {
        isOnline.value = !isOnline.value
    }

    fun clearOfflinePlayError() {
        offlinePlayError.value = null
    }

    fun downloadSong(songId: Long) {
        viewModelScope.launch {
            if (downloadProgress.value.containsKey(songId)) return@launch
            
            var progress = 0.0f
            while (progress < 1.0f) {
                delay(300)
                progress += 0.25f
                _updateDownloadProgress(songId, progress)
            }
            
            repository.setSongDownloaded(songId, true)
            // Sync with active UI
            if (currentSong.value?.id == songId) {
                audioEngine.updateCurrentSong(currentSong.value!!.copy(isDownloaded = true))
            }
            _updateDownloadProgress(songId, null)
        }
    }

    fun removeDownloadedSong(songId: Long) {
        viewModelScope.launch {
            repository.setSongDownloaded(songId, false)
            if (currentSong.value?.id == songId) {
                audioEngine.updateCurrentSong(currentSong.value!!.copy(isDownloaded = false))
            }
            _updateDownloadProgress(songId, null)
        }
    }

    fun importLocalSong(uriStr: String, fileName: String) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val uri = android.net.Uri.parse(uriStr)
            
            var title = fileName.substringBeforeLast(".")
            var artist = "Local Device File"
            var album = "Device Storage"
            var duration = 180 // Default 3 minutes
            
            try {
                // Try to take persistable URI permission if possible, to read offline files across reboots
                try {
                    app.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: Exception) {
                    // Ignore if not supported (e.g. non-file picker uri, like standard resource picker)
                }

                val retriever = android.media.MediaMetadataRetriever()
                retriever.setDataSource(app, uri)
                
                val metaTitle = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE)
                val metaArtist = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST)
                val metaAlbum = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ALBUM)
                val metaDuration = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                
                if (!metaTitle.isNullOrEmpty()) title = metaTitle
                if (!metaArtist.isNullOrEmpty()) artist = metaArtist
                if (!metaAlbum.isNullOrEmpty()) album = metaAlbum
                if (!metaDuration.isNullOrEmpty()) {
                    val ms = metaDuration.toIntOrNull() ?: 180000
                    duration = ms / 1000
                }
                
                retriever.release()
            } catch (e: Exception) {
                android.util.Log.e("MainViewModel", "Error extracting local track metadata: ${e.message}")
            }
            
            val newLocalSong = DbSong(
                title = title,
                artist = artist,
                album = album,
                genre = "Offline Local",
                durationSeconds = duration,
                synthType = "LOCAL",
                lyricData = "[0] • Device storage audio file playback •|[5] Synchronizing local file stream|[12] System running dynamic digital analysis|[20] Streaming direct from device storage offline|[40] High fidelity hardware decoding|[60] Interactive waveforms flowing",
                artworkColor1 = "#FF2D124D",
                artworkColor2 = "#FF7209B7",
                isFavorite = false,
                isPremiumOnly = false,
                isDownloaded = true, // Local files are always ready for offline use!
                localUri = uriStr
            )
            
            val insertedId = repository.insertSong(newLocalSong)
            
            // Append loaded song to the queue so the user can see/play it immediately
            val updatedQueue = _currentQueue.value.toMutableList()
            val savedSong = newLocalSong.copy(id = insertedId)
            updatedQueue.add(savedSong)
            _currentQueue.value = updatedQueue
            
            // Auto play the imported song
            playSong(savedSong)
        }
    }

    fun downloadPlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.getPlaylistWithSongs(playlistId).first()?.songs?.forEach { song ->
                if (!song.isDownloaded) {
                    downloadSong(song.id)
                }
            }
        }
    }

    private fun _updateDownloadProgress(songId: Long, progress: Float?) {
        val currentMap = downloadProgress.value.toMutableMap()
        if (progress == null) {
            currentMap.remove(songId)
        } else {
            currentMap[songId] = progress
        }
        downloadProgress.value = currentMap
    }

    // --- PERSISTED ORDERED PLAYLISTS MGR ---

    fun getSongsForPlaylistSorted(playlistId: Long): Flow<List<DbSong>> {
        return repository.getSongsForPlaylistSorted(playlistId)
    }

    fun reorderPlaylistSongs(playlistId: Long, songIds: List<Long>) {
        viewModelScope.launch {
            repository.reorderPlaylistSongs(playlistId, songIds)
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            repository.removeSongFromPlaylist(playlistId, songId)
        }
    }

    // --- PLAYBACK CONTROLS ---

    fun playSong(song: DbSong) {
        if (!isOnline.value && !song.isDownloaded) {
            offlinePlayError.value = "Cannot play '${song.title}' in offline mode! File is not downloaded."
            return
        }
        audioEngine.playSong(song)
        viewModelScope.launch {
            repository.addPlayHistory(song.id)
        }
    }

    fun togglePlayback() {
        if (currentSong.value == null && songsList.value.isNotEmpty()) {
            playSong(songsList.value.first())
        } else {
            audioEngine.togglePlayback()
        }
    }

    fun nextSong() {
        val queue = _currentQueue.value
        val current = currentSong.value ?: return
        if (queue.isEmpty()) return

        if (repeatMode.value == "ONE") {
            audioEngine.seekTo(0)
            return
        }

        val idx = queue.indexOfFirst { it.id == current.id }
        if (idx == -1) {
            playSong(queue.first())
        } else {
            val nextIdx = if (isShuffle.value) {
                (0 until queue.size).random()
            } else {
                (idx + 1) % queue.size
            }
            // Check if wrapping around but repeat is off
            if (nextIdx == 0 && repeatMode.value == "OFF" && !isShuffle.value) {
                audioEngine.pausePlayback()
                audioEngine.seekTo(0)
            } else {
                playSong(queue[nextIdx])
            }
        }
    }

    fun previousSong() {
        val queue = _currentQueue.value
        val current = currentSong.value ?: return
        if (queue.isEmpty()) return

        if (currentPositionSec.value > 3) {
            audioEngine.seekTo(0)
            return
        }

        val idx = queue.indexOfFirst { it.id == current.id }
        if (idx == -1) {
            playSong(queue.first())
        } else {
            var prevIdx = idx - 1
            if (prevIdx < 0) {
                prevIdx = queue.size - 1
            }
            playSong(queue[prevIdx])
        }
    }

    fun toggleShuffle() {
        isShuffle.value = !isShuffle.value
    }

    fun toggleRepeat() {
        repeatMode.value = when (repeatMode.value) {
            "OFF" -> "ALL"
            "ALL" -> "ONE"
            else -> "OFF"
        }
    }

    fun seekTo(progressSec: Int) {
        audioEngine.seekTo(progressSec)
    }

    // --- SYSTEM & PLAYLIST ACTIONS ---

    fun toggleFavorite(song: DbSong) {
        viewModelScope.launch {
            repository.toggleFavorite(song)
            // Synchronize currently playing reference if matches
            if (currentSong.value?.id == song.id) {
                audioEngine.updateCurrentSong(song.copy(isFavorite = !song.isFavorite))
            }
        }
    }

    fun createPlaylist(name: String, description: String) {
        viewModelScope.launch {
            repository.createPlaylist(name, description)
        }
    }

    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            repository.addSongToPlaylist(playlistId, songId)
        }
    }

    fun removePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
        }
    }

    fun getPlaylistWithSongs(playlistId: Long): Flow<PlaylistWithSongs?> {
        return repository.getPlaylistWithSongs(playlistId)
    }

    // --- SOUND GRAPH EQUALIZER & PRESETS ---

    fun setEqBand(bandIndex: Int, value: Float) {
        _selectedEqPreset.value = "Custom"
        audioEngine.eqBands[bandIndex].value = value
    }

    fun setBassBoost(value: Float) {
        _selectedEqPreset.value = "Custom"
        audioEngine.bassBoost.value = value
    }

    fun setVirtualizer(value: Float) {
        _selectedEqPreset.value = "Custom"
        audioEngine.virtualizer.value = value
    }

    fun applyEqPreset(presetName: String) {
        _selectedEqPreset.value = presetName
        when (presetName) {
            "Sunset Lofi" -> {
                audioEngine.eqBands[0].value = 1.4f
                audioEngine.eqBands[1].value = 1.2f
                audioEngine.eqBands[2].value = 0.9f
                audioEngine.eqBands[3].value = 0.8f
                audioEngine.eqBands[4].value = 0.7f
                audioEngine.bassBoost.value = 1.3f
                audioEngine.virtualizer.value = 0.4f
            }
            "Deep Bass" -> {
                audioEngine.eqBands[0].value = 1.8f
                audioEngine.eqBands[1].value = 1.3f
                audioEngine.eqBands[2].value = 0.8f
                audioEngine.eqBands[3].value = 0.6f
                audioEngine.eqBands[4].value = 0.6f
                audioEngine.bassBoost.value = 1.8f
                audioEngine.virtualizer.value = 0.2f
            }
            "Electronic Cyber" -> {
                audioEngine.eqBands[0].value = 1.2f
                audioEngine.eqBands[1].value = 1.0f
                audioEngine.eqBands[2].value = 1.2f
                audioEngine.eqBands[3].value = 1.6f
                audioEngine.eqBands[4].value = 1.4f
                audioEngine.bassBoost.value = 1.1f
                audioEngine.virtualizer.value = 0.8f
            }
            "Vocal Booster" -> {
                audioEngine.eqBands[0].value = 0.8f
                audioEngine.eqBands[1].value = 1.1f
                audioEngine.eqBands[2].value = 1.6f
                audioEngine.eqBands[3].value = 1.4f
                audioEngine.eqBands[4].value = 1.1f
                audioEngine.bassBoost.value = 0.8f
                audioEngine.virtualizer.value = 0.3f
            }
            "Flat" -> {
                audioEngine.eqBands[0].value = 1.0f
                audioEngine.eqBands[1].value = 1.0f
                audioEngine.eqBands[2].value = 1.0f
                audioEngine.eqBands[3].value = 1.0f
                audioEngine.eqBands[4].value = 1.0f
                audioEngine.bassBoost.value = 1.0f
                audioEngine.virtualizer.value = 0.0f
            }
        }
    }

    // --- SLEEP COUNTDOWN TIMER ---

    fun setSleepTimer(minutes: Int) {
        _sleepMinutesLeft.value = minutes
        sleepTimerJob?.cancel()
        if (minutes > 0) {
            sleepTimerJob = viewModelScope.launch {
                while (_sleepMinutesLeft.value > 0) {
                    delay(60000)
                    _sleepMinutesLeft.value -= 1
                    if (_sleepMinutesLeft.value == 0) {
                        audioEngine.pausePlayback()
                    }
                }
            }
        }
    }

    // --- PREMIUM CUSTOM SONG CREATOR ---

    fun createPremiumSong(title: String, artist: String, album: String, synthType: String, durationSec: Int, lyrics: String) {
        viewModelScope.launch {
            val formattedLyrics = lyrics.replace("\n", "|")
            val newSong = DbSong(
                title = title,
                artist = artist,
                album = album,
                genre = "Custom Synthetic",
                durationSeconds = durationSec,
                synthType = synthType,
                lyricData = formattedLyrics,
                artworkColor1 = when (synthType) {
                    "SPACE" -> "#FF203A43"
                    "CYBER" -> "#FFFF007F"
                    "FOREST" -> "#FF11998E"
                    else -> "#FFFF5F6D"
                },
                artworkColor2 = when (synthType) {
                    "SPACE" -> "#FF0F2027"
                    "CYBER" -> "#FF7F00FF"
                    "FOREST" -> "#FF38EF7D"
                    else -> "#FFFFC371"
                },
                isFavorite = false,
                isPremiumOnly = true // Custom creator content flagged premium
            )
            repository.insertSong(newSong)
        }
    }

    // Helper: Parse what line of lyrics matches the current playing playback seconds timestamp
    private fun parseCurrentLyricLine(lyricData: String, currentSec: Int): String {
        if (lyricData.isEmpty()) return ""
        val lines = lyricData.split("|")
        var bestMatchLine = ""
        var highestMatchTime = -1

        for (line in lines) {
            val trimLine = line.trim()
            if (trimLine.startsWith("[")) {
                val closeBracketIdx = trimLine.indexOf("]")
                if (closeBracketIdx != -1) {
                    val timeStr = trimLine.substring(1, closeBracketIdx)
                    val lineTime = timeStr.toIntOrNull() ?: 0
                    if (lineTime <= currentSec && lineTime > highestMatchTime) {
                        highestMatchTime = lineTime
                        bestMatchLine = trimLine.substring(closeBracketIdx + 1).trim()
                    }
                }
            }
        }
        return bestMatchLine
    }

    // --- GLOBAL ORACLE DISCOVER & SEARCH ENGINE ---
    val searchQuery = MutableStateFlow("")
    val isSearchingGlobal = MutableStateFlow(false)
    val searchProgressMessage = MutableStateFlow("")
    val searchResult = MutableStateFlow<DbSong?>(null)
    val searchError = MutableStateFlow<String?>(null)
    val isAiEngineUsed = MutableStateFlow(false)

    fun executeGlobalSearch(query: String) {
        if (query.isBlank()) return
        
        viewModelScope.launch {
            isSearchingGlobal.value = true
            searchError.value = null
            searchResult.value = null
            isAiEngineUsed.value = false
            
            val steps = listOf(
                "Initializing Neural Sound Decoder...",
                "Scanning global satellite network...",
                "Discovering matching frequency spectra...",
                "Analyzing structural harmony coefficients..."
            )
            
            // Progressive visual status updates
            for (step in steps) {
                searchProgressMessage.value = step
                delay(300)
            }
            
            val trimmedQuery = query.trim()
            val apiKey = com.example.BuildConfig.GEMINI_API_KEY
            
            if (apiKey.isNotEmpty() && apiKey != "MY_GEMINI_API_KEY" && apiKey != "null") {
                try {
                    searchProgressMessage.value = "Consulting Gemini AI Music Oracle..."
                    val oracleResult = GeminiNetwork.queryGlobalMusic(trimmedQuery, apiKey)
                    
                    searchProgressMessage.value = "Synthesizing audio wave matrices..."
                    delay(300)
                    
                    val song = DbSong(
                        title = oracleResult.title,
                        artist = oracleResult.artist,
                        album = oracleResult.album,
                        genre = oracleResult.genre,
                        durationSeconds = oracleResult.durationSeconds,
                        synthType = oracleResult.synthType,
                        lyricData = oracleResult.lyricData,
                        artworkColor1 = oracleResult.artworkColor1,
                        artworkColor2 = oracleResult.artworkColor2,
                        isFavorite = false,
                        isPremiumOnly = false,
                        isDownloaded = true // Local files are immediately available offline!
                    )
                    
                    isAiEngineUsed.value = true
                    searchResult.value = song
                    isSearchingGlobal.value = false
                } catch (e: Exception) {
                    android.util.Log.e("MainViewModel", "Gemini query errored, falling back: ${e.message}")
                    generateLocalFallbackSong(trimmedQuery)
                }
            } else {
                generateLocalFallbackSong(trimmedQuery)
            }
        }
    }

    private suspend fun generateLocalFallbackSong(query: String) {
        searchProgressMessage.value = "Initiating client sound-mapping engine..."
        delay(400)
        
        // Smart synthType matching
        val synthTypes = listOf("CYBER", "SPACE", "FOREST", "LOFI")
        val synthType = when {
            query.contains("lof", ignoreCase = true) || query.contains("chill", ignoreCase = true) -> "LOFI"
            query.contains("space", ignoreCase = true) || query.contains("ambient", ignoreCase = true) -> "SPACE"
            query.contains("forest", ignoreCase = true) || query.contains("acoustic", ignoreCase = true) -> "FOREST"
            query.contains("cyber", ignoreCase = true) || query.contains("electro", ignoreCase = true) -> "CYBER"
            else -> synthTypes.random()
        }
        
        val colors1 = listOf("#FF7209B7", "#FF4361EE", "#FF3F37C9", "#FF03071E")
        val colors2 = listOf("#FFF72585", "#FF4CC9F0", "#FF48CAE4", "#FFDC2F02")
        val color1 = colors1.random()
        val color2 = colors2.random()
        
        var title = query.replaceFirstChar { it.uppercase() }
        var artist = "Ugandan/Global Star"
        
        if (query.contains("-")) {
            val parts = query.split("-", limit = 2)
            artist = parts[0].trim().replaceFirstChar { it.uppercase() }
            title = parts[1].trim().replaceFirstChar { it.uppercase() }
        } else if (query.contains("by", ignoreCase = true)) {
            val parts = query.split(Regex("(?i)\\bby\\b"), 2)
            title = parts[0].trim().replaceFirstChar { it.uppercase() }
            artist = parts[1].trim().replaceFirstChar { it.uppercase() }
        }
        
        val lyrics = buildString {
            append("[0] • Sound wave ignition •|")
            append("[5] Reconstructing frequency pathways for $artist|")
            append("[12] Analyzing acoustic wave parameters for $title|")
            append("[22] Soundstage matrix synchronized on $synthType|")
            append("[35] Sound loop synth generated successfully|[50] Moving into steady-state rhythm harmonic|")
            append("[72] Interactive graphic sound waves pulsing|[90] Aligning physical synth phases|[115] • Smooth signal fade out •")
        }
        
        val song = DbSong(
            title = title,
            artist = artist,
            album = "Offline Synthetic Single",
            genre = "Synthesized $synthType",
            durationSeconds = 135,
            synthType = synthType,
            lyricData = lyrics,
            artworkColor1 = color1,
            artworkColor2 = color2,
            isFavorite = false,
            isPremiumOnly = false,
            isDownloaded = true
        )
        
        isAiEngineUsed.value = false
        searchResult.value = song
        isSearchingGlobal.value = false
    }

    fun importOracleSong(song: DbSong) {
        viewModelScope.launch {
            val insertedId = repository.insertSong(song)
            val savedSong = song.copy(id = insertedId)
            
            // Append loaded song to current queue & auto-play
            val updatedQueue = _currentQueue.value.toMutableList()
            updatedQueue.add(savedSong)
            _currentQueue.value = updatedQueue
            
            playSong(savedSong)
        }
    }

    fun clearSearchResult() {
        searchResult.value = null
        searchQuery.value = ""
    }
}
