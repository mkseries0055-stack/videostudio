package com.example.videostudio

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import com.arthenica.ffmpegkit.FFprobeKit

object AudioIc {
    // গোল ফ্রেমের ভেতরে গানের নোট (অডিও ফাইলের থাম্বনেইলে)
    const val NOTE_CIRCLE =
        "M12,2a10,10 0 1,0 0,20a10,10 0 1,0 0,-20M10,16V9l7,-1v6M6,16a2,2 0 1,0 4,0a2,2 0 1,0 -4,0M13,14a2,2 0 1,0 4,0a2,2 0 1,0 -4,0"

    // আউটপুট তালিকার অডিও সারির আইকন
    const val MUSIC =
        "M9,18V6l10,-2v12M3,18a3,3 0 1,0 6,0a3,3 0 1,0 -6,0M13,16a3,3 0 1,0 6,0a3,3 0 1,0 -6,0"

    const val PENCIL = "M4,20h4L19,9l-4,-4L4,16zM13.5,6.5l4,4"
    const val VOLUME = "M4,9v6h4l5,4V5L8,9zM16,9a4,4 0 0 1 0,6M18.5,6.5a8,8 0 0 1 0,11"
}

// ফোনের সব অডিও ফাইলের তালিকা (VideoItem-এ ভরা, যাতে বাকি কিউ আগের মতোই চলে)
fun loadAudios(ctx: Context): List<VideoItem> {
    val out = ArrayList<VideoItem>()
    val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val proj = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.DISPLAY_NAME,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.SIZE,
        MediaStore.Audio.Media.BUCKET_DISPLAY_NAME,
        MediaStore.Audio.Media.DATE_ADDED
    )
    try {
        val order = MediaStore.Audio.Media.DATE_ADDED + " DESC"
        ctx.contentResolver.query(base, proj, null, null, order)?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val iName = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val iDur = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val iSize = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val iBucket = c.getColumnIndexOrThrow(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            val iDate = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            while (c.moveToNext()) {
                val size = c.getLong(iSize)
                if (size <= 0L) continue
                val id = c.getLong(iId)
                out.add(
                    VideoItem(
                        id,
                        ContentUris.withAppendedId(base, id),
                        c.getString(iName) ?: "audio",
                        c.getLong(iDur),
                        size,
                        c.getString(iBucket) ?: "Other",
                        c.getLong(iDate)
                    )
                )
            }
        }
    } catch (_: Throwable) {
    }
    return out
}

object AudioCheck {

    // ফাইলের ভেতরের ডেটা দেখে অডিও আছে কি না যাচাই (নাম বা এক্সটেনশন নয়)
    fun hasAudio(ctx: Context, uri: Uri): Boolean {
        try {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, uri)
                if (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes") {
                    return true
                }
            } finally {
                try { r.release() } catch (_: Throwable) {}
            }
        } catch (_: Throwable) {
        }

        try {
            ctx.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                val session = FFprobeKit.getMediaInformation("/proc/self/fd/" + pfd.fd)
                val streams = session.mediaInformation?.streams
                if (streams != null) {
                    for (s in streams) {
                        if (s.type == "audio") return true
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return false
    }

    // গানের নিজের ট্যাগ (Edit Metadata-র ঘরে আগে থেকে দেখানোর জন্য)
    fun readTags(ctx: Context, uri: Uri): Map<String, String> {
        val m = LinkedHashMap<String, String>()
        try {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, uri)
                fun put(key: String, code: Int) {
                    val v = r.extractMetadata(code)
                    if (!v.isNullOrBlank()) m[key] = v
                }
                put("title", MediaMetadataRetriever.METADATA_KEY_TITLE)
                put("artist", MediaMetadataRetriever.METADATA_KEY_ARTIST)
                put("album", MediaMetadataRetriever.METADATA_KEY_ALBUM)
                put("genre", MediaMetadataRetriever.METADATA_KEY_GENRE)
                put("date", MediaMetadataRetriever.METADATA_KEY_YEAR)
            } finally {
                try { r.release() } catch (_: Throwable) {}
            }
        } catch (_: Throwable) {
        }
        return m
    }
}
