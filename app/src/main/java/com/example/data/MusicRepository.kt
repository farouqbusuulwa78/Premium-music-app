package com.example.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class MusicRepository(private val context: Context) {

    private val db: MusicDatabase by lazy {
        Room.databaseBuilder(
            context.applicationContext,
            MusicDatabase::class.java,
            "melody_music_database"
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    private val musicDao by lazy { db.musicDao() }

    val allSongs: Flow<List<DbSong>> by lazy { musicDao.getAllSongs() }
    val favoriteSongs: Flow<List<DbSong>> by lazy { musicDao.getFavoriteSongs() }
    val allPlaylists: Flow<List<DbPlaylist>> by lazy { musicDao.getAllPlaylists() }

    suspend fun checkAndSeedDatabase() {
        val existingSongs = allSongs.first()
        if (existingSongs.isEmpty()) {
            val seedSongs = listOf(
                DbSong(
                    title = "Astral Drifting",
                    artist = "Cosmo Pad",
                    album = "Milkyway Odyssey",
                    genre = "Ambient Pad",
                    durationSeconds = 120,
                    synthType = "SPACE",
                    lyricData = "[0] • Soft Silence •|[5] Entering synchronous orbit|[12] Engines fading, solar wind whispers|[20] Stardust glowing on the solar arrays|[30] Floating in a cosmic deep blue ocean|[41] Celestial harmonics matching our alignment|[50] Drifting further past the rings of Saturn|[60] Complete peaceful weightlessness|[72] Gravity is only a distant memory|[85] Floating, floating in eternal deep sleep|[100] • Deep Space Outro •",
                    artworkColor1 = "#FF0D1B2A",
                    artworkColor2 = "#FF415A77",
                    isFavorite = true,
                    isPremiumOnly = false
                ),
                DbSong(
                    title = "Neon Horizon",
                    artist = "SynthWave 1982",
                    album = "Outrun the Grid",
                    genre = "Cyberpunk Synthwave",
                    durationSeconds = 90,
                    synthType = "CYBER",
                    lyricData = "[0] • Synthesizers hum •|[4] Starting the engine in the neon rain|[10] Retro cyber grid light up the horizon|[16] Revving the engine, shifting gears now|[24] Digital speedometer clicking up to max|[32] Accelerating into vector space|[40] Lasers blinking in the dynamic dark|[48] Virtual exhaust trail glowing bright red|[56] Shifting back down into a cruising pulse|[66] Cybernetic driving under violet stars|[78] Grid city fading in the rear-view mirror|[85] • Retro Beats Fade Out •",
                    artworkColor1 = "#FFFF007F",
                    artworkColor2 = "#FF7F00FF",
                    isFavorite = false,
                    isPremiumOnly = true
                ),
                DbSong(
                    title = "Autumn Chimes",
                    artist = "Forest Oracle",
                    album = "Ancient Roots",
                    genre = "Crystalline Ambient",
                    durationSeconds = 100,
                    synthType = "FOREST",
                    lyricData = "[0] • Wind through the trees •|[6] Golden leaves falling onto clear water|[15] Crystalline chime rings through the canopy|[24] A gentle dew refreshing the soil|[34] Nature's chime orchestra plays in major key|[44] Woodland wind playing with the chimes|[54] Deep roots pulling wisdom from below|[64] Golden sunset rays filter through pine|[74] Squirrels nesting, night falls quietly|[84] Chimes echoing into twilight sleep|[95] • Mossy Woods Sleep Outro •",
                    artworkColor1 = "#FF11998E",
                    artworkColor2 = "#FF38EF7D",
                    isFavorite = true,
                    isPremiumOnly = false
                ),
                DbSong(
                    title = "Sunset Boulevard",
                    artist = "Lofi Sunset Club",
                    album = "Chill Lounge Vol. 1",
                    genre = "Warm Lofi Beats",
                    durationSeconds = 110,
                    synthType = "LOFI",
                    lyricData = "[0] • Vinyl crackles •|[5] Sip your hot tea, look out the window|[14] Nostalgia hits with warm analog chords|[23] Chill lofi pulse carrying away stress|[32] Golden hour warm orange haze|[42] Slow down your breath, relax your shoulders|[52] Static pops, warmth from cozy vinyl record|[62] A warm breeze on Sunset Boulevard|[72] Neighborhood lights blinking awake slowly|[82] Evening shadows wrapping around the room|[92] Snuggling into cozy warm blankets|[102] • Tape Warble Fade •",
                    artworkColor1 = "#FFFF5F6D",
                    artworkColor2 = "#FFFFC371",
                    isFavorite = false,
                    isPremiumOnly = false
                ),
                DbSong(
                    title = "Zen Raindrop",
                    artist = "Temple Whispers",
                    album = "Nirvana Bells",
                    genre = "Meditation Focus",
                    durationSeconds = 130,
                    synthType = "FOREST",
                    lyricData = "[0] • Heavy rain patter •|[8] First drop falls on the bronze bell|[18] Concentrate on the ringing tone|[28] Breathing in, washing away clutter|[38] Breathing out, letting go of tension|[48] Gentle stream trickles through flat stones|[58] Ambient harmonic bell resonances|[68] Clarity filling the entire space|[78] Rain dropping rhythmically, purely|[88] Calm wind chimes answering the rain|[98] Pure, pristine bell notes vibrating|[112] Mind at rest, floating in sound|[120] • Distant Thunder •",
                    artworkColor1 = "#FF1F4068",
                    artworkColor2 = "#FF162447",
                    isFavorite = true,
                    isPremiumOnly = true
                ),
                DbSong(
                    title = "Midnight Cyber Chase",
                    artist = "Neuro Hacker",
                    album = "System Override",
                    genre = "Darksynth Techno",
                    durationSeconds = 95,
                    synthType = "CYBER",
                    lyricData = "[0] • Systems online •|[6] Intruding the firewall, sequence active|[15] Digital database download at speed|[24] Security alarms flashing bright red|[32] Executing run_mode bypassing routing|[41] Police sirens in digital code tracks|[50] Hardcore bass pulsating through synapses|[60] Shifting channels, trace deleted!|[70] Secure handshake, offline mode active|[80] Deep breathing in the server rooms|[88] Mission complete, system shutdown|[94] • Power Down hum •",
                    artworkColor1 = "#FF1A0B2E",
                    artworkColor2 = "#FFEF2D56",
                    isFavorite = false,
                    isPremiumOnly = true
                ),
                DbSong(
                    title = "Nebula Voyager",
                    artist = "Nova Stella",
                    album = "Galactic Pathways",
                    genre = "Synth Ambient Space",
                    durationSeconds = 125,
                    synthType = "SPACE",
                    lyricData = "[0] • Quiet synth sweep •|[6] Steering through the asteroid clusters|[18] Thrusters at quarter pulse, quiet hum|[30] High-frequency signals bouncing back|[45] Approaching designated celestial gate|[60] Visualizing the helix nebula closely|[75] Infinite cosmic starfields opening|[90] Peaceful planetary floatation|[105] Autopilot active, cruising nicely|[115] • Smooth space fading •",
                    artworkColor1 = "#FF1E2A38",
                    artworkColor2 = "#FF0F1722",
                    isFavorite = false,
                    isPremiumOnly = false
                ),
                DbSong(
                    title = "Cyber City Grid",
                    artist = "Hologram Club",
                    album = "Reflections of Light",
                    genre = "Outrun Cyberpunk",
                    durationSeconds = 98,
                    synthType = "CYBER",
                    lyricData = "[0] • Neon crackle •|[5] Charging energy capacitors|[12] Rain drops hitting the glass canopy|[24] Entering high speed cruise, digital lane|[36] Neon skyscrapers flickering overhead|[48] Visualizing vector lines|[60] Shimmering reflections in chrome|[72] Grid lines matching system speed|[84] Slow coast into midnight station|[92] • Power core charging down •",
                    artworkColor1 = "#FFFF00A0",
                    artworkColor2 = "#FF00FFFF",
                    isFavorite = false,
                    isPremiumOnly = false
                ),
                DbSong(
                    title = "Deep Canopy",
                    artist = "Whispering Leaves",
                    album = "Organic Soundscapes",
                    genre = "Quiet Forest Ambient",
                    durationSeconds = 105,
                    synthType = "FOREST",
                    lyricData = "[0] • Gentle brook sound •|[6] Walking on wet moss and pine needles|[15] Canopy blocks out the noon sun|[28] Breathing in deep forest oxygen|[42] Chimes calling through old oak trees|[56] Finding a calm circle of stones|[70] Echoing nature echoes|[82] Soft breeze shaking leaves|[94] Forest whispering its secrets|[100] • Water stream fading •",
                    artworkColor1 = "#FF0A4426",
                    artworkColor2 = "#FF12733E",
                    isFavorite = false,
                    isPremiumOnly = false
                ),
                DbSong(
                    title = "Solar Wind Chill",
                    artist = "Solaris Project",
                    album = "Heliosphere Vibes",
                    genre = "Cosmic Chillout",
                    durationSeconds = 115,
                    synthType = "SPACE",
                    lyricData = "[0] • Solar wind hiss •|[5] Sailing on warm light waves|[14] Dynamic magnetic fields glowing|[26] Cosmic rays hitting golden sails|[38] Radiating solar flares in distance|[50] Cruising past Mercury in style|[64] Golden light reflecting nicely|[78] Solar wind propulsion system hums|[92] Approaching deep space boundary|[105] • Cosmic flare fade •",
                    artworkColor1 = "#FFFF8C00",
                    artworkColor2 = "#FF4B0082",
                    isFavorite = false,
                    isPremiumOnly = true
                ),
                DbSong(
                    title = "Tokyo Rain Beats",
                    artist = "Lofi Shogun",
                    album = "Warm Coffee Cups",
                    genre = "Chill Lofi Beats",
                    durationSeconds = 112,
                    synthType = "LOFI",
                    lyricData = "[0] • Coffee shop chatter •|[6] Rain falls on the train station roof|[18] Warm coffee cup heating my hands|[30] Gentle jazz record spinning slow|[44] Tokyo neon lights reflecting on wet roads|[58] Breathing in the coffee steam|[72] Vinyl crackles warming the soul|[86] Soft breeze blowing through umbrella|[98] Walking down quiet lanes under the lights|[106] • Train passing fade-out •",
                    artworkColor1 = "#FFFF4B2B",
                    artworkColor2 = "#FF240B36",
                    isFavorite = false,
                    isPremiumOnly = false
                ),
                DbSong(
                    title = "Neon Horizon Pt. II",
                    artist = "SynthWave 1982",
                    album = "Grid Explorer",
                    genre = "Cyber Retro Cruiser",
                    durationSeconds = 94,
                    synthType = "CYBER",
                    lyricData = "[0] • Synth ignition •|[4] Back in the cockpit, light rain falling|[12] Charging the turbo boost valve|[24] Laser grid lights guiding us home|[36] Retro digital speedometer charging up|[48] Speeding along the elevated expressway|[60] Tokyo skyline glowing in high resolution|[72] Shifting gear to extreme velocity|[84] Grid lines zooming past nicely|[90] • Ignition power down •",
                    artworkColor1 = "#FFFF00D4",
                    artworkColor2 = "#FF220033",
                    isFavorite = false,
                    isPremiumOnly = true
                )
            )
            for (song in seedSongs) {
                musicDao.insertSong(song)
            }

            // Create initial default premium playlists
            val mainPlaylistId = musicDao.insertPlaylist(
                DbPlaylist(
                    name = "Premium Late Night Chill",
                    description = "A warm select cut of premium analog and cosmic tracks to help you relax, focus, or drift asleep."
                )
            )

            // Add some songs to this default playlist
            val songsInDb = musicDao.getAllSongs().first()
            if (songsInDb.isNotEmpty()) {
                musicDao.insertPlaylistSong(PlaylistSongCrossRef(mainPlaylistId, songsInDb[0].id, 0))
                musicDao.insertPlaylistSong(PlaylistSongCrossRef(mainPlaylistId, songsInDb[2].id, 1))
                musicDao.insertPlaylistSong(PlaylistSongCrossRef(mainPlaylistId, songsInDb[3].id, 2))
            }
        }
    }

    suspend fun insertSong(song: DbSong): Long = musicDao.insertSong(song)
    suspend fun updateSong(song: DbSong) = musicDao.updateSong(song)

    suspend fun setSongDownloaded(songId: Long, isDownloaded: Boolean) {
        musicDao.updateSongDownloadStatus(songId, isDownloaded)
    }

    suspend fun createPlaylist(name: String, description: String): Long {
        return musicDao.insertPlaylist(DbPlaylist(name = name, description = description))
    }

    suspend fun deletePlaylist(playlistId: Long) = musicDao.deletePlaylist(playlistId)

    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        val maxIndex = musicDao.getMaxOrderIndex(playlistId) ?: -1
        musicDao.insertPlaylistSong(PlaylistSongCrossRef(playlistId, songId, maxIndex + 1))
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        musicDao.removeSongFromPlaylist(playlistId, songId)
    }

    fun getSongsForPlaylistSorted(playlistId: Long): Flow<List<DbSong>> {
        return musicDao.getSongsForPlaylistSorted(playlistId)
    }

    fun getPlaylistWithSongs(playlistId: Long): Flow<PlaylistWithSongs?> {
        return musicDao.getPlaylistWithSongs(playlistId)
    }

    suspend fun reorderPlaylistSongs(playlistId: Long, songIds: List<Long>) {
        musicDao.reorderPlaylistSongs(playlistId, songIds)
    }

    suspend fun toggleFavorite(song: DbSong) {
        musicDao.updateSong(song.copy(isFavorite = !song.isFavorite))
    }

    suspend fun addPlayHistory(songId: Long) {
        musicDao.insertHistory(DbPlaybackHistory(songId = songId))
    }

    fun getRecentHistory(): Flow<List<DbPlaybackHistory>> = musicDao.getRecentHistory()
}
