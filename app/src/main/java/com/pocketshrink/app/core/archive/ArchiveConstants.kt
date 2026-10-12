package com.pocketshrink.app.core.archive

/**
 * PocketShrink 아카이브 관련 단일 공통 상수
 */
object ArchiveConstants {
    /** 기본 전용 보관함 경로 (외부 공유 저장소) */
    const val ARCHIVE_DIRECTORY_NAME = "PocketShrink/Archives"

    /** 구버전 임시 보관소 경로 (하위 호환 감지용) */
    const val ARCHIVE_LEGACY_BACKUP_DIR = "pocketshrink/backup_archive"

    /** ZIP 파일 헤더 Comment 식별 시그니처 접두사 */
    const val ARCHIVE_COMMENT_PREFIX = "PocketShrink:v1|"

    /** 아카이브 파일 확장자 */
    const val ARCHIVE_EXTENSION = ".zip"

    /** 식별 대상 이미지 확장자 집합 */
    val IMAGE_EXTENSIONS: Set<String> = setOf(
        "jpg", "jpeg", "png", "webp", "gif", "heic", "heif"
    )

    /** 아카이브 파일명 패턴 (예: Camera_archive_20261012.zip) */
    val ARCHIVE_NAME_REGEX: Regex = Regex(
        """^(.+)_archive(?:_\d+)?(?:\s*\(\d+\))?\.zip$""",
        RegexOption.IGNORE_CASE
    )
}
