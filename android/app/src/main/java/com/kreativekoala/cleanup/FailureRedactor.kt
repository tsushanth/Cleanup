package com.kreativekoala.cleanup

/**
 * SmartSpace reads the user's photos, videos and files, so an exception message (and the "Caused by:" lines of a crash stack) can carry
 * a file path, a content:// URI or a file name, for example "open failed: ENOENT (/storage/emulated/0/DCIM/IMG_1234.jpg)".
 * Every message and stack is passed through [scrub] before it leaves the phone, and backend paths through [apiPath].
 * Pure Kotlin, so it is unit tested on the JVM.
 */
object FailureRedactor {
    private val uri = Regex("""\b(?:content|file|https?)://\S+""", RegexOption.IGNORE_CASE)
    private val path = Regex("""(?<![\w.])/(?:storage|sdcard|mnt|data|system|cache|Android|DCIM|Download|Pictures|Movies|Music|Documents)\b\S*""")
    // A file name with a user-file extension. Source frames such as "(VaultService.kt:175)" are not matched: kt and java are not listed.
    private val fileName = Regex(
        """[^\s/\\:()'"]+\.(?:jpe?g|png|gif|webp|heic|heif|bmp|dng|raw|mp4|mkv|mov|3gp|webm|avi|m4v|mp3|m4a|aac|wav|ogg|flac|opus|amr|""" +
            """pdf|docx?|xlsx?|pptx?|txt|csv|zip|rar|7z|apk|apks|xapk|vcf|enc|tmp)\b(?!\.\w)""",
        RegexOption.IGNORE_CASE,
    )

    fun scrub(text: String): String = text
        .replace(uri, "<uri>")
        .replace(path, "<path>")
        .replace(fileName, "<file>")

    private val frame = Regex("""^\s*(?:at [\w$.<>/@-]+\([\w$.\- ]*(?::\d+)?\)|\.\.\. \d+ (?:more|common frames omitted))\s*$""")
    private val header = Regex("""^(\s*(?:Caused by: |Suppressed: )?)([\w$.]+)(:.*)?$""")

    /**
     * For crashes: keeps only code facts. Stack frames ("at pkg.Class.method(File.kt:12)") and exception class names stay; every
     * exception message and any other line is removed, so no file name, path or text from the phone can survive (a regex for
     * paths and names cannot be complete: a name with spaces or without a known extension slips through [scrub]).
     */
    fun crashText(text: String): String = text.lineSequence().joinToString("\n") { line ->
        when {
            frame.matches(line) -> line
            else -> header.matchEntire(line)?.let { m ->
                m.groupValues[1] + m.groupValues[2] + if (m.groupValues[3].isNotEmpty()) ": <message removed>" else ""
            } ?: if (line.isBlank()) line else "<line removed>"
        }
    }

    private val staticSegments = setOf(
        "v1", "auth", "register", "upload", "presign", "complete", "items", "download", "initiate", "status", "quota",
    )

    /** Keeps the API's own path words and replaces anything else (item ids) with {id}. */
    fun apiPath(encodedPath: String): String = encodedPath.split('/').joinToString("/") { seg ->
        if (seg.isEmpty() || seg in staticSegments) seg else "{id}"
    }
}

/**
 * Handled failures from the main user flows. Only the fixed flow name and the exception's class name are sent, never its message
 * (it can carry a file name). Not reported: cancellation, no network (IOException), HTTP errors (the interceptor already reports 5xx;
 * 4xx are expected answers such as quota exceeded), and the expected "sign in first" / "quota full" archive errors.
 */
object AppFailures {
    fun isAppFailure(t: Throwable): Boolean = when (t) {
        is java.util.concurrent.CancellationException,
        is java.io.IOException,
        is retrofit2.HttpException,
        is com.kreativekoala.cleanup.domain.service.ArchiveAuthService.ArchiveError.NotAuthenticated,
        is com.kreativekoala.cleanup.domain.service.ArchiveAuthService.ArchiveError.QuotaExceeded -> false
        else -> true
    }

    fun report(flow: String, t: Throwable) {
        if (isAppFailure(t)) FailureReporter.failure(flow, message = "$flow failed: ${t.javaClass.simpleName}") // i18n-ok: report text
    }
}
