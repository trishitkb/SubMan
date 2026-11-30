package com.subman.app.data.model

data class ServicePreset(
    val name: String,
    val category: String,
)

object ServicePresets {
    val all = listOf(
        ServicePreset("Netflix", "Entertainment"),
        ServicePreset("Prime Video", "Entertainment"),
        ServicePreset("JioHotstar", "Entertainment"),
        ServicePreset("Spotify", "Music"),
        ServicePreset("Apple Music", "Music"),
        ServicePreset("YouTube Music", "Music"),
        ServicePreset("Jio", "Internet & Telecom"),
        ServicePreset("Airtel", "Internet & Telecom"),
        ServicePreset("Vi", "Internet & Telecom"),
        ServicePreset("BSNL", "Internet & Telecom"),
        ServicePreset("Broadband", "Internet & Telecom"),
        ServicePreset("Google One", "Cloud & Storage"),
        ServicePreset("iCloud+", "Cloud & Storage"),
        ServicePreset("Dropbox", "Cloud & Storage"),
        ServicePreset("Microsoft 365", "Software & Tools"),
        ServicePreset("GitHub", "Software & Tools"),
        ServicePreset("JetBrains", "Software & Tools"),
        ServicePreset("Coursera", "Education"),
        ServicePreset("Udemy", "Education"),
        ServicePreset("NPTEL", "Education"),
        ServicePreset("PlayStation Plus", "Gaming"),
        ServicePreset("Xbox Game Pass", "Gaming"),
        ServicePreset("Amazon Prime", "Shopping & Membership"),
        ServicePreset("Other", "Other"),
    )

    val categories = all.map(ServicePreset::category).distinct()
}
