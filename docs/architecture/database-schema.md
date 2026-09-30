# 🗄️ [Database Schema] Room Local Database Specification

- **문서 버전**: 1.0.0
- **데이터베이스 명**: `pocketshrink_db` (Room Database v1)
- **작성자**: `android_core_dev` (안드로이드 코어/아키텍처 시니어 개발자)
- **최종 갱신일**: 2026-09-29

---

## 1. 데이터베이스 설계 목적 및 ERD

PocketShrink는 오프라인 우선(Offline-First) 정책에 따라 미디어스토어의 사진 메타데이터 캐싱, 사용자 지정 폴더 카테고리/태그, 압축된 ZIP 아카이브와 내부 파일들의 인덱스를 관리하기 위해 Room Database를 사용합니다.

```mermaid
erDiagram
    FOLDER ||--o{ PHOTO : "contains"
    FOLDER ||--o{ ARCHIVE : "has"
    ARCHIVE ||--|{ ARCHIVE_ITEM : "contains entries"

    FOLDER {
        string bucketId PK
        string bucketName
        string relativePath
        int photoCount
        long totalSizeBytes
        string coverPhotoUri
        string customCategoryTag
        boolean isPinned
        long lastUpdatedEpochMs
    }

    PHOTO {
        long mediaStoreId PK
        string uriString
        string filePath
        string fileName
        string bucketId FK
        string bucketName
        long sizeBytes
        int width
        int height
        string mimeType
        long dateTakenEpochMs
        long dateModifiedEpochMs
        boolean isScreenshot
        string clusterHash
        boolean isTrashPending
        boolean isArchived
        string archiveId FK
    }

    ARCHIVE {
        string archiveId PK
        string fileName
        string absolutePath UK
        string bucketId FK
        string bucketName
        long originalTotalSizeBytes
        long compressedSizeBytes
        float compressionRatio
        int itemCount
        long crc32Checksum
        boolean isEncrypted
        long createdAtEpochMs
    }

    ARCHIVE_ITEM {
        string archiveItemId PK
        string archiveId FK
        string entryName
        long originalMediaStoreId
        long uncompressedSizeBytes
        long compressedSizeBytes
        long crc32
        string mimeType
        int width
        int height
        long dateTakenEpochMs
    }
```

---

## 2. Room 엔티티 모델링 (Entity Definitions)

### 2.1 `PhotoEntity`
기기 내 사진의 빠른 필터링(스크린샷, 유사 사진, 앨범별 조회)을 지원하기 위해 복합 인덱스를 구성합니다.

```kotlin
package com.side.pocketshrink.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "photos",
    indices = [
        Index(value = ["bucket_id", "date_taken_epoch_ms"]),
        Index(value = ["is_screenshot", "date_taken_epoch_ms"]),
        Index(value = ["cluster_hash"]),
        Index(value = ["is_archived"]),
        Index(value = ["is_trash_pending"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = ArchiveEntity::class,
            parentColumns = ["archive_id"],
            childColumns = ["archive_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class PhotoEntity(
    @PrimaryKey
    @ColumnInfo(name = "media_store_id")
    val mediaStoreId: Long,

    @ColumnInfo(name = "uri_string")
    val uriString: String,

    @ColumnInfo(name = "file_path")
    val filePath: String,

    @ColumnInfo(name = "file_name")
    val fileName: String,

    @ColumnInfo(name = "bucket_id")
    val bucketId: String,

    @ColumnInfo(name = "bucket_name")
    val bucketName: String,

    @ColumnInfo(name = "size_bytes")
    val sizeBytes: Long,

    @ColumnInfo(name = "width")
    val width: Int,

    @ColumnInfo(name = "height")
    val height: Int,

    @ColumnInfo(name = "mime_type")
    val mimeType: String,

    @ColumnInfo(name = "date_taken_epoch_ms")
    val dateTakenEpochMs: Long,

    @ColumnInfo(name = "date_modified_epoch_ms")
    val dateModifiedEpochMs: Long,

    @ColumnInfo(name = "is_screenshot", defaultValue = "0")
    val isScreenshot: Boolean,

    @ColumnInfo(name = "cluster_hash")
    val clusterHash: String? = null,

    @ColumnInfo(name = "is_trash_pending", defaultValue = "0")
    val isTrashPending: Boolean = false,

    @ColumnInfo(name = "is_archived", defaultValue = "0")
    val isArchived: Boolean = false,

    @ColumnInfo(name = "archive_id")
    val archiveId: String? = null
)
```

### 2.2 `FolderEntity`
갤러리 앨범 및 사용자 지정 카테고리 태그 메타데이터입니다.

```kotlin
package com.side.pocketshrink.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey
    @ColumnInfo(name = "bucket_id")
    val bucketId: String,

    @ColumnInfo(name = "bucket_name")
    val bucketName: String,

    @ColumnInfo(name = "relative_path")
    val relativePath: String,

    @ColumnInfo(name = "photo_count", defaultValue = "0")
    val photoCount: Int,

    @ColumnInfo(name = "total_size_bytes", defaultValue = "0")
    val totalSizeBytes: Long,

    @ColumnInfo(name = "cover_photo_uri")
    val coverPhotoUri: String?,

    @ColumnInfo(name = "custom_category_tag")
    val customCategoryTag: String? = null, // TRIP, STUDY, RECEIPT, WORK, DAILY

    @ColumnInfo(name = "is_pinned", defaultValue = "0")
    val isPinned: Boolean = false,

    @ColumnInfo(name = "last_updated_epoch_ms")
    val lastUpdatedEpochMs: Long = System.currentTimeMillis()
)
```

### 2.3 `ArchiveEntity`
생성된 인폴더 ZIP 아카이브 메타데이터 및 압축 효율 통계 레코드입니다.

```kotlin
package com.side.pocketshrink.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "archives",
    indices = [
        Index(value = ["absolute_path"], unique = true),
        Index(value = ["bucket_id"])
    ]
)
data class ArchiveEntity(
    @PrimaryKey
    @ColumnInfo(name = "archive_id")
    val archiveId: String,

    @ColumnInfo(name = "file_name")
    val fileName: String,

    @ColumnInfo(name = "absolute_path")
    val absolutePath: String,

    @ColumnInfo(name = "bucket_id")
    val bucketId: String,

    @ColumnInfo(name = "bucket_name")
    val bucketName: String,

    @ColumnInfo(name = "original_total_size_bytes")
    val originalTotalSizeBytes: Long,

    @ColumnInfo(name = "compressed_size_bytes")
    val compressedSizeBytes: Long,

    @ColumnInfo(name = "compression_ratio")
    val compressionRatio: Float,

    @ColumnInfo(name = "item_count")
    val itemCount: Int,

    @ColumnInfo(name = "crc32_checksum")
    val crc32Checksum: Long,

    @ColumnInfo(name = "is_encrypted", defaultValue = "0")
    val isEncrypted: Boolean = false,

    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
```

### 2.4 `ArchiveItemEntity`
ZIP 아카이브 내부 파일 엔트리 인덱스입니다. 아카이브 뷰어에서 압축을 풀지 않고도 세부 정보를 즉시 보여줍니다.

```kotlin
package com.side.pocketshrink.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "archive_items",
    indices = [
        Index(value = ["archive_id"]),
        Index(value = ["entry_name"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = ArchiveEntity::class,
            parentColumns = ["archive_id"],
            childColumns = ["archive_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ArchiveItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "archive_item_id")
    val archiveItemId: String,

    @ColumnInfo(name = "archive_id")
    val archiveId: String,

    @ColumnInfo(name = "entry_name")
    val entryName: String,

    @ColumnInfo(name = "original_media_store_id")
    val originalMediaStoreId: Long? = null,

    @ColumnInfo(name = "uncompressed_size_bytes")
    val uncompressedSizeBytes: Long,

    @ColumnInfo(name = "compressed_size_bytes")
    val compressedSizeBytes: Long,

    @ColumnInfo(name = "crc32")
    val crc32: Long,

    @ColumnInfo(name = "mime_type")
    val mimeType: String,

    @ColumnInfo(name = "width", defaultValue = "0")
    val width: Int = 0,

    @ColumnInfo(name = "height", defaultValue = "0")
    val height: Int = 0,

    @ColumnInfo(name = "date_taken_epoch_ms")
    val dateTakenEpochMs: Long
)
```

---

## 3. DAO 인터페이스 명세 (Data Access Objects)

### 3.1 `PhotoDao`
```kotlin
package com.side.pocketshrink.core.database.dao

import androidx.paging.PagingSource
import androidx.room.*
import com.side.pocketshrink.core.database.entity.PhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {

    @Query("SELECT * FROM photos WHERE is_trash_pending = 0 AND is_archived = 0 ORDER BY date_taken_epoch_ms DESC")
    fun getAllActivePhotosPaging(): PagingSource<Int, PhotoEntity>

    @Query("SELECT * FROM photos WHERE bucket_id = :bucketId AND is_trash_pending = 0 AND is_archived = 0 ORDER BY date_taken_epoch_ms DESC")
    fun getPhotosByBucketPaging(bucketId: String): PagingSource<Int, PhotoEntity>

    @Query("SELECT * FROM photos WHERE is_screenshot = 1 AND is_trash_pending = 0 AND is_archived = 0 ORDER BY date_taken_epoch_ms DESC")
    fun getScreenshotsFlow(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE cluster_hash IS NOT NULL AND cluster_hash = :clusterHash")
    suspend fun getPhotosInCluster(clusterHash: String): List<PhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhotos(photos: List<PhotoEntity>)

    @Query("UPDATE photos SET is_trash_pending = :isPending WHERE media_store_id IN (:ids)")
    suspend fun updateTrashPendingStatus(ids: List<Long>, isPending: Boolean)

    @Query("UPDATE photos SET is_archived = 1, archive_id = :archiveId WHERE media_store_id IN (:ids)")
    suspend fun markAsArchived(ids: List<Long>, archiveId: String)

    @Query("DELETE FROM photos WHERE media_store_id IN (:ids)")
    suspend fun deletePhotosByIds(ids: List<Long>)
}
```

### 3.2 `FolderDao`
```kotlin
package com.side.pocketshrink.core.database.dao

import androidx.room.*
import com.side.pocketshrink.core.database.entity.FolderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {

    @Query("SELECT * FROM folders ORDER BY is_pinned DESC, photo_count DESC")
    fun getAllFoldersFlow(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE bucket_id = :bucketId")
    suspend fun getFolderById(bucketId: String): FolderEntity?

    @Upsert
    suspend fun upsertFolders(folders: List<FolderEntity>)

    @Query("UPDATE folders SET custom_category_tag = :tag WHERE bucket_id = :bucketId")
    suspend fun updateCategoryTag(bucketId: String, tag: String?)

    @Query("UPDATE folders SET is_pinned = :isPinned WHERE bucket_id = :bucketId")
    suspend fun updatePinned(bucketId: String, isPinned: Boolean)
}
```

### 3.3 `ArchiveDao` & `ArchiveItemDao` (원자적 트랜잭션 포함)
```kotlin
package com.side.pocketshrink.core.database.dao

import androidx.room.*
import com.side.pocketshrink.core.database.entity.ArchiveEntity
import com.side.pocketshrink.core.database.entity.ArchiveItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ArchiveDao {

    @Query("SELECT * FROM archives ORDER BY created_at_epoch_ms DESC")
    fun getAllArchivesFlow(): Flow<List<ArchiveEntity>>

    @Query("SELECT * FROM archives WHERE bucket_id = :bucketId ORDER BY created_at_epoch_ms DESC")
    fun getArchivesByFolderFlow(bucketId: String): Flow<List<ArchiveEntity>>

    @Query("SELECT * FROM archives WHERE archive_id = :archiveId")
    suspend fun getArchiveById(archiveId: String): ArchiveEntity?

    @Query("SELECT SUM(original_total_size_bytes - compressed_size_bytes) FROM archives")
    fun getTotalSavedBytesFlow(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArchive(archive: ArchiveEntity)

    @Delete
    suspend fun deleteArchive(archive: ArchiveEntity)
}

@Dao
interface ArchiveItemDao {

    @Query("SELECT * FROM archive_items WHERE archive_id = :archiveId ORDER BY date_taken_epoch_ms DESC")
    fun getItemsForArchiveFlow(archiveId: String): Flow<List<ArchiveItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArchiveItems(items: List<ArchiveItemEntity>)

    @Query("DELETE FROM archive_items WHERE archive_id = :archiveId")
    suspend fun deleteItemsByArchiveId(archiveId: String)
}
```

---

## 4. Room Database 인스턴스 정의
```kotlin
package com.side.pocketshrink.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.side.pocketshrink.core.database.dao.*
import com.side.pocketshrink.core.database.entity.*

@Database(
    entities = [
        PhotoEntity::class,
        FolderEntity::class,
        ArchiveEntity::class,
        ArchiveItemEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class PocketShrinkDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
    abstract fun folderDao(): FolderDao
    abstract fun archiveDao(): ArchiveDao
    abstract fun archiveItemDao(): ArchiveItemDao
}
```
