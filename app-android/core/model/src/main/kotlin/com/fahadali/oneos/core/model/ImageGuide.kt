package com.fahadali.oneos.core.model

import java.util.Locale

/**
 * docs/download-images.md (0.4.42, owner: "people are confused which GZ to download"): for every
 * system image, the file to download (name, size, SHA-256) and every phone this build switches
 * with it, from [Profiles.BUILT_IN] itself, so the list is never out of step with the app.
 * ImageGuideTest compares the checked-in file with [markdown].
 */
object ImageGuide {
    fun markdown(images: List<ImageRef> = Images.ALL, profiles: List<PhoneProfile> = Profiles.BUILT_IN): String {
        val out = StringBuilder()
        out.append("# Which system image to download\n\n")
        out.append("Generated from the app's phone list (`ImageGuide`); `ImageGuideTest` keeps it in step. ")
        out.append("Download only the `.gz` of a system your phone is listed under, then pick it in DualOS. ")
        out.append("DualOS checks the file's SHA-256 before it uses it.\n\n")
        out.append("Downloads: each system's own link below (DualOS's GitHub release for your model, resumable). ")
            .append("The Galaxy A53 5G's models run different firmware, so each has its own release once one is hosted for it; ")
            .append("the others use the ").append(DualOsLinks.DEFAULT_IMAGE_MODEL).append("'s: ")
            .append(DualOsLinks.imagesPage(null)).append("\n")
        for (image in images) {
            val phones = profiles.filter { it.enabled }.mapNotNull { p -> p.choice(image.id)?.let { p to it } }
            out.append("\n## ").append(image.label).append("\n\n")
            out.append("- File: `").append(image.gzName).append("` (")
                .append(String.format(Locale.ROOT, "%.2f GB", image.gzBytes / 1e9)).append(")\n")
            out.append("- SHA-256: `").append(image.gzSha256).append("`\n")
            out.append("- Download: ").append(image.downloadUrl(null)).append("\n")
            if (phones.isEmpty()) {
                out.append("- Phones: none in this build\n")
                continue
            }
            out.append("- Phones:\n")
            for ((p, c) in phones) {
                out.append("  - ").append(p.label).append(" (").append(p.modelPrefix).append(", ").append(p.socModel).append(")")
                if (!c.tested) out.append(", not tested yet")
                else out.append(", optimised on the ").append(c.testedModels.sorted().joinToString(", "))
                    .append(", experimental on the other models")
                out.append("\n")
            }
        }
        return out.toString()
    }
}
