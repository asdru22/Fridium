# Fridium

A [libGDX](https://libgdx.com/) project generated with [gdx-liftoff](https://github.com/libgdx/gdx-liftoff).

A sample project implementing an isometric pixel-art game with procedural terrain. Includes launchers for each platform and a small but winnable game.

## Platforms

- `shared`: The rules, the content and the messages, used by both sides.
- `server`: The host's side, which decides what happens. Uses `shared`.
- `client`: The player's side: screens, drawing, sound and input. Uses `server` and `shared`.
- `lwjgl3`: Primary desktop platform using LWJGL3; was called 'desktop' in older docs.

## Gradle

This project uses [Gradle](https://gradle.org/) to manage dependencies.
The Gradle wrapper was included, so you can run Gradle tasks using `gradlew.bat` or `./gradlew` commands.
Useful Gradle tasks and flags:

- `--continue`: when using this flag, errors will not stop the tasks from running.
- `--daemon`: thanks to this flag, Gradle daemon will be used to run chosen tasks.
- `--offline`: when using this flag, cached dependency archives will be used.
- `--refresh-dependencies`: this flag forces validation of all dependencies. Useful for snapshot versions.
- `build`: builds sources and archives of every project.
- `cleanEclipse`: removes Eclipse project data.
- `cleanIdea`: removes IntelliJ project data.
- `clean`: removes `build` folders, which store compiled classes and built archives.
- `eclipse`: generates Eclipse project data.
- `idea`: generates IntelliJ project data.
- `lwjgl3:jar`: builds application's runnable jar, which can be found at `lwjgl3/build/libs`.
- `lwjgl3:run`: starts the application.
- `test`: runs unit tests (if any).

Note that most tasks that are not specific to a single project can be run with `name:` prefix, where the `name` should be replaced with the ID of a specific project.
For example, `client:clean` removes `build` folder only from the `client` project.

## Releasing

Publish a release on GitHub, with a new tag on `master`. The workflow `.github/workflows/release.yml` tests that version, builds it and attaches `Fridium-windows.zip` to the release. The zip has Java in it, so players only unzip it and start `Fridium.exe`.
