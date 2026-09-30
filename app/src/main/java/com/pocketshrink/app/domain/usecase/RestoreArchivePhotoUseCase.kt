package com.pocketshrink.app.domain.usecase

import android.net.Uri
import com.pocketshrink.app.core.common.result.AppException
import com.pocketshrink.app.core.common.result.AppResult
import com.pocketshrink.app.domain.repository.ArchiveRepository
import javax.inject.Inject

class RestoreArchivePhotoUseCase @Inject constructor(
    private val archiveRepository: ArchiveRepository
) {
    suspend operator fun invoke(
        archiveId: String,
        entryNames: List<String>,
        targetBucketName: String
    ): AppResult<List<Uri>> {
        if (entryNames.isEmpty()) {
            return AppResult.Error(AppException.FileNotFound("복원할 대상 사진이 선택되지 않았습니다."))
        }

        return archiveRepository.restoreArchivePhotos(
            archiveId = archiveId,
            entryNames = entryNames,
            targetBucketName = targetBucketName
        )
    }
}
