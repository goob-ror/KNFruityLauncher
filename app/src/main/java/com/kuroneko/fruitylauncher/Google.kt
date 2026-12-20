package com.kuroneko.fruitylauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent

/** Opens Google's own search screens. KN has no internet permission and never sees what you search. */
object Google {
    private const val APP = "com.google.android.googlequicksearchbox"
    private fun web() = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))

    fun search(ctx: Context) = Apps.startFirst(
        ctx,
        Intent("com.google.android.googlequicksearchbox.GOOGLE_SEARCH").setPackage(APP),
        Intent(Intent.ACTION_WEB_SEARCH).setPackage(APP),
        web(),
    )

    fun voice(ctx: Context) = Apps.startFirst(
        ctx,
        Intent(RecognizerIntent.ACTION_WEB_SEARCH).setPackage(APP),
        Intent(Intent.ACTION_VOICE_COMMAND),
        web(),
    )

    fun lens(ctx: Context) = Apps.startFirst(
        ctx,
        Intent(Intent.ACTION_VIEW, Uri.parse("google://lens")).setPackage(APP),
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage("com.google.ar.lens"),
        Intent("com.google.android.googlequicksearchbox.GOOGLE_SEARCH").setPackage(APP),
        web(),
    )
}
