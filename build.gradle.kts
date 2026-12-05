plugins {
    application
}

group = "ua.kpi.comsys"
version = "1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

application {
    mainClass = "ua.kpi.comsys.vthreads.PerformanceBenchmarkMain"
}

tasks.test {
    useJUnitPlatform()
}