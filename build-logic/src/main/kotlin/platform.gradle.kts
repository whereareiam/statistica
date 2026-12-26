plugins {
    id("library")
}

// A platform module carries the code for every service that supports the platform, and names them:
//
//     platform { services("bstats", "faststats") }
//
// Each service is an optional feature that brings its integration module and its library: a plugin asks
// for the capabilities it wants, and only those are pulled in.
//
//     implementation("me.whereareiam:statistica-platform-velocity:<version>") {
//         capabilities { requireCapability("me.whereareiam:statistica-platform-velocity-bstats") }
//     }
extensions.create<PlatformExtension>("platform", project)
