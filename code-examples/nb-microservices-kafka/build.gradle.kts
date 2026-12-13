plugins {
    id("org.springframework.boot") version "4.1.3" apply false
}

subprojects {
    apply(plugin = "java")
    apply(plugin = "org.springframework.boot")
    repositories { mavenCentral() }
    configure<JavaPluginExtension> {
        toolchain.languageVersion = JavaLanguageVersion.of(25)
        sourceSets.named("main") {
            java.srcDir(rootProject.file("shared/src/main/java"))
            resources.srcDir(rootProject.file("shared/src/main/resources"))
            if (project.name != "workflow-service") {
                java.srcDir(rootProject.file("participant/src/main/java"))
                resources.srcDir(rootProject.file("participant/src/main/resources"))
            }
        }
    }
    dependencies {
        "implementation"(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))
        "implementation"("org.springframework.boot:spring-boot-starter-jdbc")
        "implementation"("org.springframework.boot:spring-boot-starter-webmvc")
        "runtimeOnly"("com.h2database:h2")
        "implementation"("org.springframework.boot:spring-boot-starter-kafka")
        if (project.name == "workflow-service") {
            "implementation"("org.springframework.boot:spring-boot-starter-security-oauth2-client")
            "implementation"("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
            "implementation"("org.flowable:flowable-spring-boot-starter-process:8.0.0")
        }
    }
    tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
        archiveFileName.set("app.jar")
    }
    if (project.name == "workflow-service") {
        tasks.named<ProcessResources>("processResources") {
            from(rootProject.file("ui/dist")) { into("static") }
        }
    }
}
