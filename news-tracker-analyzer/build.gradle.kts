plugins {
    id("spring-conventions")
    id("quality-conventions")
}

dependencies {
    implementation(libs.spring.jdbc)
    implementation(libs.spring.flyway)
    runtimeOnly(libs.flyway.postgres)
    runtimeOnly(libs.postgres)
}
