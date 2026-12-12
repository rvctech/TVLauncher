# LeanTV release rules.
# The default proguard-android-optimize.txt rules cover AndroidX/Compose/DataStore.
# No broad -keep of com.leantv.** — R8 shrinking/obfuscation is intended to run.
# Add narrow keeps here only if a release-only crash proves one necessary.
