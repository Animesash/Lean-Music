# R8/ProGuard rules for the release build (minify + resource shrinking are
# enabled in app/build.gradle.kts).
#
# No project-specific keep rules are required at the moment:
#  - Jetpack Compose, Material 3 and Media3 ship consumer rules inside their
#    AARs, which R8 picks up automatically;
#  - manifest-referenced components (MainActivity, MusicService) are kept by
#    the default AGP keep rules.
# If a runtime crash after enabling minify points to a stripped class, add the
# narrowest possible -keep rule here instead of disabling minification.
