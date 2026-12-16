plugins {
    id("java-conventions")
    alias(libs.plugins.spring.boot)
}

dependencies {
    implementation(platform(libs.spring.boot.bom))
    implementation(libs.spring.webmvc)
    implementation(libs.spring.kafka)
    implementation(libs.spring.redis)
    implementation(libs.spring.actuator)
    runtimeOnly(libs.prometheus)
}

tasks.jar { enabled = false }
