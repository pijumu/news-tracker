plugins {
    java
}

java.toolchain.languageVersion = JavaLanguageVersion.of(libs.versions.java.get())

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.archunit)
    testRuntimeOnly(libs.junit.launcher)
}

tasks.test {
    useJUnitPlatform()
}
