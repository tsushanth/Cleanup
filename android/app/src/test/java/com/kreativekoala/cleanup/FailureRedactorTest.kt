package com.kreativekoala.cleanup

import com.kreativekoala.cleanup.domain.service.ArchiveAuthService.ArchiveError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.FileNotFoundException
import java.net.UnknownHostException

class FailureRedactorTest {

    @Test
    fun removesStoragePathsFromExceptionMessages() {
        val msg = FileNotFoundException("/storage/emulated/0/DCIM/Camera/IMG_20241201_101500.jpg: open failed: ENOENT").toString()
        val out = FailureRedactor.scrub(msg)
        assertFalse(out, out.contains("IMG_"))
        assertFalse(out, out.contains("DCIM"))
        assertTrue(out, out.startsWith("java.io.FileNotFoundException: <path>"))
    }

    @Test
    fun removesAppDataPathsAndUris() {
        assertEquals("open <path> failed", FailureRedactor.scrub("open /data/user/0/com.kreativekoala.smartspace/files/vault/a1b2.enc failed"))
        assertEquals("bad <uri>", FailureRedactor.scrub("bad content://media/external/images/media/1234"))
        assertEquals("x <uri>", FailureRedactor.scrub("x https://bucket.s3.amazonaws.com/u/holiday.mp4?X-Amz-Signature=abc"))
    }

    @Test
    fun removesBareFileNames() {
        assertEquals("cannot read <file>", FailureRedactor.scrub("cannot read holiday.mp4"))
        assertEquals("decode <file> failed", FailureRedactor.scrub("decode Screenshot_2024.PNG failed"))
    }

    @Test
    fun keepsStackFramesReadable() {
        val frames = "\tat com.kreativekoala.cleanup.domain.service.VaultService.add(VaultService.kt:175)\n" +
            "\tat java.util.zip.ZipFile.open(ZipFile.java:12)\n" +
            "\tat android.media.MediaCodec.encode(Native Method)"
        assertEquals(frames, FailureRedactor.scrub(frames))
    }

    @Test
    fun apiPathReplacesItemIds() {
        assertEquals("/v1/items/{id}", FailureRedactor.apiPath("/v1/items/3f2a9c1e-0b7d-4e55-9a51-2c4d1e0f9b88"))
        assertEquals("/v1/download/status/{id}", FailureRedactor.apiPath("/v1/download/status/abc123"))
        assertEquals("/v1/upload/presign", FailureRedactor.apiPath("/v1/upload/presign"))
    }

    @Test
    fun expectedErrorsAreNotAppFailures() {
        assertFalse(AppFailures.isAppFailure(UnknownHostException("no signal")))
        assertFalse(AppFailures.isAppFailure(kotlinx.coroutines.CancellationException("left screen")))
        assertFalse(AppFailures.isAppFailure(ArchiveError.QuotaExceeded))
        assertFalse(AppFailures.isAppFailure(ArchiveError.NotAuthenticated))
        assertTrue(AppFailures.isAppFailure(ArchiveError.InvalidResponse))
        assertTrue(AppFailures.isAppFailure(IllegalStateException("boom")))
    }

    @Test
    fun crashTextKeepsOnlyClassNamesAndFrames() {
        val stack = "java.lang.RuntimeException: Unable to start activity: java.io.FileNotFoundException: /storage/emulated/0/DCIM/My Trip/IMG 1.jpg\n" +
            "\tat com.kreativekoala.cleanup.ui.MainActivity.onCreate(MainActivity.kt:42)\n" +
            "\tat java.base/java.lang.Thread.run(Thread.java:840)\n" +
            "\tat android.media.MediaCodec.encode(Native Method)\n" +
            "Caused by: java.io.FileNotFoundException: Vacation photo with grandma (No such file or directory)\n" +
            "\tat java.io.FileInputStream.open0(Unknown Source)\n" +
            "\t... 12 more\n" +
            "my secret note text"
        val out = FailureRedactor.crashText(stack)
        listOf("Trip", "IMG", "Vacation", "grandma", "secret", "storage").forEach { assertFalse(out, out.contains(it)) }
        assertEquals(
            "java.lang.RuntimeException: <message removed>\n" +
                "\tat com.kreativekoala.cleanup.ui.MainActivity.onCreate(MainActivity.kt:42)\n" +
                "\tat java.base/java.lang.Thread.run(Thread.java:840)\n" +
                "\tat android.media.MediaCodec.encode(Native Method)\n" +
                "Caused by: java.io.FileNotFoundException: <message removed>\n" +
                "\tat java.io.FileInputStream.open0(Unknown Source)\n" +
                "\t... 12 more\n" +
                "<line removed>",
            out,
        )
        assertEquals("java.lang.IllegalStateException", FailureRedactor.crashText("java.lang.IllegalStateException"))
    }
}
