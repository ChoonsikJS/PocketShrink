package com.pocketshrink.app.domain.usecase

import com.pocketshrink.app.core.common.result.AppException
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.domain.repository.ArchiveRepository
import javax.inject.Inject

class CompressFolderPhotosUseCase @Inject constructor(
    private val archiveRepository: ArchiveRepository
) {
    suspend operator fun invoke(
        bucketId: String,
        photos: List<Photo>,
        compressionLevel: Int = 5,
        onProgress: (percentage: Float, currentFile: String) -> Unit = { _, _ -> }
    ): AppResult<Archive> {
        if (photos.isEmpty()) {
            return AppResult.Error(AppException.FileNotFound("압축할 대상 사진이 선택되지 않았습니다."))
        }

        return archiveRepository.compressFolderPhotos(
            bucketId = bucketId,
            targetPhotos = photos,
            compressionLevel = compressionLevel,
            onProgress = onProgress
        )
    }
}
