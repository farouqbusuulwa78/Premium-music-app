package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "songs")
data class DbSong(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationSeconds: Int,
    val synthType: String, // "LOFI", "CYBER", "FOREST", "SPACE"
    val lyricData: String,  // Formatted like: "[0] Intro|[5] Floating in a dream|[12] Warm electronic waves..."
    val artworkColor1: String, // Hex color e.g., "#FF1E1E24"
    val artworkColor2: String, // Hex color e.g., "#FF4A0E4E"
    val isFavorite: Boolean = false,
    val isPremiumOnly: Boolean = false, // Demo premium lock
    val isDownloaded: Boolean = false, // Track offline availability
    val localUri: String? = null // Path or URI to local device storage audio file
)

@Entity(tableName = "playlists")
data class DbPlaylist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val createdTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlist_song_cross_ref", primaryKeys = ["playlistId", "songId"])
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val songId: Long,
    val orderIndex: Int = 0 // Persist order within playlist
)

@Entity(tableName = "playback_history")
data class DbPlaybackHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: Long,
    val timestamp: Long = System.currentTimeMillis()
)

data class PlaylistWithSongs(
    @Embedded val playlist: DbPlaylist,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            PlaylistSongCrossRef::class,
            parentColumn = "playlistId",
            entityColumn = "songId"
        )
    )
    val songs: List<DbSong>
)

@Dao
interface MusicDao {
    @Query("SELECT * FROM songs ORDER BY id ASC")
    fun getAllSongs(): Flow<List<DbSong>>

    @Query("SELECT * FROM songs WHERE isFavorite = 1")
    fun getFavoriteSongs(): Flow<List<DbSong>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: DbSong): Long

    @Update
    suspend fun updateSong(song: DbSong)

    @Query("UPDATE songs SET isDownloaded = :isDownloaded WHERE id = :songId")
    suspend fun updateSongDownloadStatus(songId: Long, isDownloaded: Boolean)

    @Query("SELECT * FROM playlists ORDER BY createdTimestamp DESC")
    fun getAllPlaylists(): Flow<List<DbPlaylist>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: DbPlaylist): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistSong(crossRef: PlaylistSongCrossRef)

    @Query("DELETE FROM playlist_song_cross_ref WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)

    @Transaction
    @Query("SELECT * FROM playlists WHERE id = :playlistId")
    fun getPlaylistWithSongs(playlistId: Long): Flow<PlaylistWithSongs?>

    @Query("""
        SELECT s.* FROM songs s
        INNER JOIN playlist_song_cross_ref ref ON s.id = ref.songId
        WHERE ref.playlistId = :playlistId
        ORDER BY ref.orderIndex ASC
    """)
    fun getSongsForPlaylistSorted(playlistId: Long): Flow<List<DbSong>>

    @Query("SELECT MAX(orderIndex) FROM playlist_song_cross_ref WHERE playlistId = :playlistId")
    suspend fun getMaxOrderIndex(playlistId: Long): Int?

    @Query("UPDATE playlist_song_cross_ref SET orderIndex = :newIndex WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun updatePlaylistSongOrder(playlistId: Long, songId: Long, newIndex: Int)

    @Transaction
    suspend fun reorderPlaylistSongs(playlistId: Long, songIds: List<Long>) {
        songIds.forEachIndexed { index, songId ->
            updatePlaylistSongOrder(playlistId, songId, index)
        }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: DbPlaybackHistory)

    @Query("SELECT * FROM playback_history ORDER BY timestamp DESC LIMIT 20")
    fun getRecentHistory(): Flow<List<DbPlaybackHistory>>
}

@Database(
    entities = [DbSong::class, DbPlaylist::class, PlaylistSongCrossRef::class, DbPlaybackHistory::class],
    version = 3,
    exportSchema = false
)
abstract class MusicDatabase : RoomDatabase() {
    abstract fun musicDao(): MusicDao
}
