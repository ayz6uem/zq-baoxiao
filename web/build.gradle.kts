plugins {
    java
    id("org.springframework.boot") version "3.2.0"
    id("io.spring.dependency-management") version "1.1.4"
}

dependencies {
    implementation(project(":service"))
    implementation(libs.springbootStarterWeb)
    implementation(libs.springbootStarterDataJpa)
    implementation(libs.springbootStarterValidation)
    implementation(libs.springbootStarterActuator)
    implementation(libs.flyway)
    
    implementation(libs.poi)
    implementation(libs.poiOoxml)
    
    implementation(libs.mapstruct)
    annotationProcessor(libs.mapstructProcessor)
    annotationProcessor(libs.lombok)
    
    runtimeOnly(libs.postgresql)
    runtimeOnly(libs.h2)
    
    testImplementation(libs.springbootStarterTest)
}

tasks.bootJar {
    archiveBaseName.set("zq-baoxiao-web")
    archiveVersion.set("1.0.0")
}

tasks.withType<org.springframework.boot.gradle.tasks.bundling.BootJar> {
    mainClass.set("com.zq.baoxiao.web.BaoxiaoApplication")
}
