# Native regression fixture

Build with JDK 25 and Gradle using `gradle -p tests/pipez-cache-native build -PtestMods=/absolute/path/to/disposable/server/mods`.
Use Minecraft 26.1.2 / NeoForge 26.1.2.129 and the mod's dependencies. Bind the disposable server to 127.0.0.1 and start with `-Dpipez.cache.fixture=true`. The test command `pipezcacheqa` refuses player or non-loopback execution. Never use a player world.

Run the original build with `-Dpipez.cache.expected=false` to reproduce the original unnecessary work, then the correction with `-Dpipez.cache.expected=true`. Both runs must pass their respective controls. Results are written to `pipez-cache-test.json`. Synthetic operation counts demonstrate removed work; they do not predict whole-server TPS.
