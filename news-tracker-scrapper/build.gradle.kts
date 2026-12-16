plugins {
    id("spring-conventions")
    id("quality-conventions")
}

dependencies {
    implementation(libs.jsoup)
    implementation(libs.spring.jdbc)
    implementation(libs.spring.flyway)
    implementation(libs.pdfbox)
    implementation(libs.compress)
    runtimeOnly(libs.xz)
    runtimeOnly(libs.flyway.postgres)
    runtimeOnly(libs.postgres)
}
