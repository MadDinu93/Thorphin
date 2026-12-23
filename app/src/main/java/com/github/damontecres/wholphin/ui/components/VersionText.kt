package com.github.damontecres.wholphin.ui.components

import org.jellyfin.sdk.model.api.MediaSourceInfo

private val spaces = Regex("[\\s\\p{Z}]+")

// Only the known ones, because release names are full of dots: "Film.2022.IMAX" has no extension
private val videoExtension = Regex("\\.(mkv|mp4|m4v|avi|mov|webm|wmv|mpe?g|m?2?ts|iso|strm)$", RegexOption.IGNORE_CASE)

/**
 * The complete name of the file, without its extension. Remux sends `/remux/<id>/<file name>` or just the name as the
 * path, and only `/remux/<id>` when it does not know the name.
 */
val MediaSourceInfo.fileName: String?
    get() {
        val path = path?.takeIf { it.isNotBlank() && "://" !in it } ?: return null
        val last = path.substringAfterLast('/').substringAfterLast('\\')
        if (path.startsWith("/remux/")) {
            return last.takeIf { path.count { char -> char == '/' } > 2 && it.isNotBlank() }
        }
        return last.replace(videoExtension, "").ifBlank { null }
    }

/**
 * The name on one line. Stream add-ons send a small table of many short lines, which would fill half of the screen.
 */
val MediaSourceInfo.nameOnOneLine: String?
    get() =
        name
            ?.lines()
            ?.map { it.replace(spaces, " ").trim() }
            ?.filter { it.isNotBlank() }
            ?.joinToString("  |  ")
            ?.ifBlank { null }

/** What tells a version apart from the others: the file name if the server sent it */
val MediaSourceInfo.versionTitle: String
    get() = fileName ?: nameOnOneLine ?: path ?: id ?: ""

/** The name given by the server or the add-on, null when [versionTitle] already says the same */
val MediaSourceInfo.versionDetails: String?
    get() = nameOnOneLine?.takeIf { it != versionTitle }

/** Lets a long file name continue on the next line after a dot instead of in the middle of a word */
fun String.breakableAfterDots(): String = replace(Regex("([._])(?=\\S)"), "$1\u200B")
