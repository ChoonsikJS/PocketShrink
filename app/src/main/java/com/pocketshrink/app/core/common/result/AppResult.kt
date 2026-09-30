package com.pocketshrink.app.core.common.result

/**
 * 전사 표준 Result 래퍼 인터페이스
 */
sealed interface AppResult<out T> {
    data class Success<out T>(val data: T) : AppResult<T>
    data class Error(val exception: AppException) : AppResult<Nothing>
    data object Loading : AppResult<Nothing>

    val isSuccess: Boolean get() = this is Success
    val isError: Boolean get() = this is Error

    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }
}

/**
 * 도메인 특화 예외 계층 구조
 */
sealed class AppException(
    override val message: String,
    override val cause: Throwable? = null
) : Exception(message, cause) {
    data class StoragePermissionDenied(val missingPermissions: List<String>) :
        AppException("필수 저장소 권한이 거부되었습니다: $missingPermissions")

    data class InsufficientStorageSpace(val requiredBytes: Long, val availableBytes: Long) :
        AppException("여유 공간이 부족합니다. (필요: ${requiredBytes / 1024 / 1024}MB, 가용: ${availableBytes / 1024 / 1024}MB)")

    data class ZipIntegrityFailed(val archiveName: String, val expectedCrc: Long, val actualCrc: Long) :
        AppException("ZIP 아카이브 무결성 검증 실패 (CRC32 불일치): $archiveName")

    data class MediaStoreTrashFailed(val urisCount: Int) :
        AppException("시스템 휴지통 이동 요청이 거부되었습니다. (대상: $urisCount 개)")

    data class FileNotFound(val path: String) :
        AppException("파일을 찾을 수 없습니다: $path")

    data class GeneralException(override val cause: Throwable) :
        AppException(cause.localizedMessage ?: "알 수 없는 오류가 발생했습니다.", cause)
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Error -> AppResult.Error(exception)
    is AppResult.Loading -> AppResult.Loading
}
