package com.zenkai.editor.integrations.zenkai

import android.content.Intent
import android.net.Uri
import android.os.Build

data class IncomingMediaHandoff(
    val uris: List<Uri>,
    val sourceApp: String?,
    val suggestedProjectName: String?,
)

/**
 * Handles standard Android Content URI handoffs (ACTION_EDIT, ACTION_SEND, ACTION_SEND_MULTIPLE)
 * from Zenkai Screen Recorder or any other Android media application without hard coupling.
 */
object ZenkaiEcosystemHandoff {

    const val EXTRA_SOURCE_APP = "com.zenkai.extra.SOURCE_APP"
    const val EXTRA_PROJECT_NAME = "com.zenkai.extra.PROJECT_NAME"
    const val ZENKAI_RECORDER_PACKAGE = "com.zenkai.recorder"

    fun parseIntent(intent: Intent?): IncomingMediaHandoff? {
        if (intent == null) return null
        val uris = when (intent.action) {
            Intent.ACTION_EDIT, Intent.ACTION_VIEW -> listOfNotNull(intent.data)
            Intent.ACTION_SEND -> listOfNotNull(readParcelableUri(intent, Intent.EXTRA_STREAM))
            Intent.ACTION_SEND_MULTIPLE -> readParcelableUriList(intent, Intent.EXTRA_STREAM)
            else -> emptyList()
        }
        if (uris.isEmpty()) return null

        val explicitSource = intent.getStringExtra(EXTRA_SOURCE_APP)
        val referrerPackage = explicitSource ?: intent.getStringExtra("android.intent.extra.REFERRER_NAME")
        val suggestedName = intent.getStringExtra(EXTRA_PROJECT_NAME)

        return IncomingMediaHandoff(
            uris = uris,
            sourceApp = referrerPackage,
            suggestedProjectName = suggestedName,
        )
    }

    @Suppress("DEPRECATION")
    private fun readParcelableUri(intent: Intent, key: String): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(key, Uri::class.java)
        } else {
            intent.getParcelableExtra(key)
        }

    @Suppress("DEPRECATION")
    private fun readParcelableUriList(intent: Intent, key: String): List<Uri> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(key, Uri::class.java).orEmpty()
        } else {
            intent.getParcelableArrayListExtra<Uri>(key).orEmpty()
        }
}
