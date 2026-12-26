plugins {
    id("platform")
}

platform {
    services("bstats", "faststats")
}

dependencies {
    api(project(":statistica-common"))

    compileOnly(libs.spigot)

    "bstatsApi"(project(":statistica-integration:integration-bstats"))
    "bstatsImplementation"(libs.bstats.bukkit)

    "faststatsApi"(project(":statistica-integration:integration-faststats"))
    "faststatsImplementation"(libs.faststats.bukkit)
}
