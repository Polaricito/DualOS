package com.fahadali.oneos.core.model

import java.net.URLEncoder
import java.util.Locale

/**
 * DualOS's own links (2.0.2): the system images are assets of the repository's releases, one release per
 * model ("images-a536e"), and logs are shared as an issue on the repository. The Galaxy A53 5G's regional
 * variants (SM-A536B, E, U, N, W…) run other firmware, so each has its own image release once one is
 * hosted for it; until then a model takes [DEFAULT_IMAGE_MODEL]'s, the one every system has run on.
 */
object DualOsLinks {
    const val REPOSITORY = "Polaricito/DualOS"
    const val REPOSITORY_URL = "https://github.com/$REPOSITORY"
    const val RELEASES_URL = "$REPOSITORY_URL/releases"

    /** The issue form logs are shared with (.github/ISSUE_TEMPLATE/session-logs.yml). */
    const val ISSUE_TEMPLATE = "session-logs.yml"

    /** The models with an image release of their own. */
    val IMAGE_MODELS: Set<String> = setOf(Profiles.MODEL_A536E)

    /** The release every other model takes its images from. */
    const val DEFAULT_IMAGE_MODEL = Profiles.MODEL_A536E

    /** "SM-A536E" → "a536e". */
    fun modelSlug(model: String): String =
        model.trim().uppercase(Locale.ROOT).removePrefix("SM-").lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }

    /** The model whose image release [model] downloads from: its own when there is one. */
    fun imageModel(model: String?): String {
        val m = model?.trim()?.uppercase(Locale.ROOT).orEmpty()
        return if (m in IMAGE_MODELS) m else DEFAULT_IMAGE_MODEL
    }

    /** "images-a536e": the release tag of [model]'s system images. */
    fun imagesTag(model: String?): String = "images-" + modelSlug(imageModel(model))

    /** The release page with every system image for [model]. */
    fun imagesPage(model: String?): String = "$RELEASES_URL/tag/${imagesTag(model)}"

    /** The direct, resumable download of [image] for [model] (GitHub's CDN). */
    fun imageDownload(image: ImageRef, model: String?): String =
        "$RELEASES_URL/download/${imagesTag(model)}/${image.gzName}"

    /**
     * A new issue on the repository's session-logs form, its fields filled in. Every value is one the
     * log bundle itself already carries after redaction (model, system, app version, the bundle's name and
     * summary); nothing personal goes into the address.
     */
    fun newIssue(title: String, fields: Map<String, String>): String {
        val q = linkedMapOf("template" to ISSUE_TEMPLATE, "title" to title)
        q.putAll(fields)
        return "$REPOSITORY_URL/issues/new?" + q.entries.joinToString("&") { (k, v) -> "$k=${enc(v)}" }
    }

    /** Longest summary the issue address carries (GitHub refuses very long addresses). */
    const val SUMMARY_MAX = 1500

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8").replace("+", "%20")
}
