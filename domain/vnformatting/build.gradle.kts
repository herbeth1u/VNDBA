plugins {
    id("vndba.android.library")
}

android {
    namespace = "org.vndba.domain.vnformatting"
}

dependencies {
    // `api`: the functions return `UiText`, `VnCardLabelUi`, `VoteUi`, `PlatformUi` and `LanguageUi`.
    api(projects.domain.designsystem)
    // `api`: the functions take the types of VNDB, which a `:data` module exposes (ARCH-DEP-10).
    api(projects.data.vnlist)
    api(projects.data.character)
    api(projects.data.preferences)
    api(projects.data.release)
    implementation(projects.core.common)
    // The failures of a page.
    implementation(projects.core.network)
}
