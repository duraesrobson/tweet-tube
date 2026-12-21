package com.tweetube.app.share

import android.content.Intent
import com.tweetube.app.data.TweetLinkParser

/** Lê o link de um intent ACTION_SEND (menu Compartilhar do X, navegador etc.). */
object ShareIntake {
    fun extract(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val type = intent.type ?: return null
        if (!type.startsWith("text/")) return null

        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        if (text.isEmpty()) return null

        return TweetLinkParser.findShareableLink(text)
    }
}
