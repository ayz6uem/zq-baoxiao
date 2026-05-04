plugins {
    `java-library`
}

dependencies {
    api(libs.springbootStarterValidation)
    api(libs.jacksonDatabind)
    api(libs.jacksonDatatypeJsr310)
    
    implementation(libs.mapstruct)
    annotationProcessor(libs.mapstructProcessor)
    annotationProcessor(libs.lombok)
}
