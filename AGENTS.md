# Project instructions

## Before committing

When asked to create a Git commit, run `./gradlew regularBuild` from the
repository root after the final changes and before running `git commit`.
Create the commit only if the build passes. If the build fails or cannot
run, report the blocker and leave the changes uncommitted. If you change
any files intended for the commit after the build passes, rerun the build.
