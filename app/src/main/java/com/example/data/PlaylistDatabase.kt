package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("playlistId")],
)
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val songId: Long,
    val position: Int,
)

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_songs ORDER BY playlistId, position ASC")
    fun observeAllEntries(): Flow<List<PlaylistSongCrossRef>>

    @Query("SELECT songId FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getSongIdsForPlaylist(playlistId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(entity: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun clearPlaylistSongs(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<PlaylistSongCrossRef>)

    @Transaction
    suspend fun replacePlaylistSongs(playlistId: Long, songIds: List<Long>) {
        clearPlaylistSongs(playlistId)
        if (songIds.isNotEmpty()) {
            insertEntries(
                songIds.mapIndexed { index, songId ->
                    PlaylistSongCrossRef(playlistId = playlistId, songId = songId, position = index)
                },
            )
        }
    }

    @Transaction
    suspend fun appendSongs(playlistId: Long, newSongIds: List<Long>) {
        val current = getSongIdsForPlaylist(playlistId).toMutableList()
        newSongIds.forEach { id ->
            if (!current.contains(id)) current.add(id)
        }
        replacePlaylistSongs(playlistId, current)
    }
}

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val songId: Long,
    val addedAtMs: Long = System.currentTimeMillis(),
)

@Dao
interface FavoriteDao {
    @Query("SELECT songId FROM favorites ORDER BY addedAtMs DESC")
    fun observeFavoriteIds(): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE songId = :songId")
    suspend fun removeFavorite(songId: Long)
}

@Entity(tableName = "listening_history")
data class ListeningHistoryEntity(
    @PrimaryKey val songId: Long,
    val playCount: Int = 1,
    val lastPlayedAtMs: Long = System.currentTimeMillis(),
)

@Dao
interface HistoryDao {
    @Query("SELECT * FROM listening_history ORDER BY lastPlayedAtMs DESC")
    fun observeHistory(): Flow<List<ListeningHistoryEntity>>

    @Query("SELECT * FROM listening_history WHERE songId = :songId LIMIT 1")
    suspend fun getBySongId(songId: Long): ListeningHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ListeningHistoryEntity)

    @Transaction
    suspend fun recordPlay(songId: Long, playedAtMs: Long) {
        val existing = getBySongId(songId)
        val nextCount = (existing?.playCount ?: 0) + 1
        upsert(
            ListeningHistoryEntity(
                songId = songId,
                playCount = nextCount,
                lastPlayedAtMs = playedAtMs,
            ),
        )
    }

    @Query("DELETE FROM listening_history")
    suspend fun clearAll()
}

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        FavoriteEntity::class,
        ListeningHistoryEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AuxioDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao

    abstract fun favoriteDao(): FavoriteDao

    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile private var instance: AuxioDatabase? = null

        private val MIGRATION_2_3 =
            object : Migration(2, 3) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `listening_history` (`songId` INTEGER NOT NULL, `playCount` INTEGER NOT NULL, `lastPlayedAtMs` INTEGER NOT NULL, PRIMARY KEY(`songId`))",
                    )
                }
            }

        fun getInstance(context: Context): AuxioDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AuxioDatabase::class.java,
                    "auxio_ink_playlists.db",
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}

class PlaylistRepository(
    private val dao: PlaylistDao,
    private val favoriteDao: FavoriteDao,
    private val historyDao: HistoryDao,
) {
    val historyEntries: Flow<List<ListeningHistoryEntity>> = historyDao.observeHistory()
    val favoriteIds: Flow<Set<Long>> =
        favoriteDao.observeFavoriteIds().let { flow ->
            kotlinx.coroutines.flow.flow {
                flow.collect { emit(it.toSet()) }
            }
        }

    val playlists: Flow<List<Playlist>> =
        combine(dao.observePlaylists(), dao.observeAllEntries()) { entities, entries ->
            val byPlaylist = entries.groupBy { it.playlistId }
            entities.map { entity ->
                Playlist(
                    id = entity.id,
                    name = entity.name,
                    songIds = byPlaylist[entity.id]?.sortedBy { it.position }?.map { it.songId } ?: emptyList(),
                    createdAtMs = entity.createdAtMs,
                )
            }
        }

    suspend fun toggleFavorite(songId: Long, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            favoriteDao.removeFavorite(songId)
        } else {
            favoriteDao.addFavorite(FavoriteEntity(songId = songId))
        }
    }

    suspend fun recordSongPlay(songId: Long) {
        historyDao.recordPlay(songId = songId, playedAtMs = System.currentTimeMillis())
    }

    suspend fun clearHistory() {
        historyDao.clearAll()
    }

    suspend fun createPlaylist(name: String, initialSongIds: List<Long> = emptyList()): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        val id = dao.insertPlaylist(PlaylistEntity(name = trimmed))
        if (initialSongIds.isNotEmpty()) {
            dao.replacePlaylistSongs(id, initialSongIds)
        }
        return id
    }

    suspend fun renamePlaylist(id: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            dao.renamePlaylist(id, trimmed)
        }
    }

    suspend fun deletePlaylist(id: Long) = dao.deletePlaylist(id)

    suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        if (songIds.isNotEmpty()) {
            dao.appendSongs(playlistId, songIds)
        }
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        val current = dao.getSongIdsForPlaylist(playlistId).filter { it != songId }
        dao.replacePlaylistSongs(playlistId, current)
    }

    suspend fun reorderPlaylistSongs(playlistId: Long, orderedSongIds: List<Long>) {
        dao.replacePlaylistSongs(playlistId, orderedSongIds)
    }
}
