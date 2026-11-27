// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    // OWASP Dependency-Check am Root: scannt die Dependencies aller Module (dependencyCheckAnalyze)
    alias(libs.plugins.owasp.dependencycheck)
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.dokka) apply false // Doku (Phase 6): :app:dokkaHtml
}

// CVE-Scan der Dependencies. Erst report-only (failBuildOnCVSS = 11 -> failt nie),
// Findings werden gesichtet (build/reports/dependency-check-report.html), dann strenger.
dependencyCheck {
    formats.set(listOf("HTML", "JSON"))
    failBuildOnCVSS.set(11.0f)
}