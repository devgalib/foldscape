# Dependencies ship their own consumer rules. Nothing in Foldscape is reached by reflection.

# Kotlin checks every argument that Java might pass as null. Foldscape is Kotlin throughout, and
# the checks would run in every frame.
-processkotlinnullchecks remove
