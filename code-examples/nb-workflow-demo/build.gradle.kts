plugins {
    java
    id("org.springframework.boot") version "4.1.3"
}

group = "com.example.insurance"
version = "1.0.0"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

repositories { mavenCentral() }

dependencies {
    implementation(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-client")
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    implementation("org.flowable:flowable-spring-boot-starter-process:8.0.0")
    runtimeOnly("com.h2database:h2")
    testImplementation("org.springframework.boot:spring-boot-starter-test") {
        exclude(group = "org.mockito")
    }
    testImplementation("org.flowable:flowable-dmn-engine:8.0.0")
    testImplementation("org.flowable:flowable-cmmn-engine:8.0.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    systemProperty("user.timezone", "Asia/Taipei")
    systemProperty("junit.jupiter.execution.parallel.enabled", "false")
}

// 僅有建好的前端才會一起包入 JAR。單跑後端或 JUnit 無須 Node.js。
tasks.processResources { from("ui/dist") { into("static") } }
