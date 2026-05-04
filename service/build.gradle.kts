plugins {
    `java-library`
}

dependencies {
    api(project(":common"))
    
    implementation(libs.springbootStarterDataJpa)
    implementation(libs.springbootStarterValidation)
    implementation(libs.flyway)
    
    implementation(libs.mapstruct)
    annotationProcessor(libs.mapstructProcessor)
    annotationProcessor(libs.lombok)
    
    runtimeOnly(libs.postgresql)
    runtimeOnly(libs.h2)
    
    testImplementation(libs.springbootStarterTest)
}
