# Compatibility evidence

[Upstream release catalogue](https://modrinth.com/mod/refined-storage/versions)
and the source tags below identify the dependencies. No row has completed
client, server, crafting and coexistence acceptance yet.

| Minecraft | Loader | Refined Storage | Status |
| --- | --- | --- | --- |
| 1.12.2 | Forge 14.23.5.2864 | [1.6.16](https://github.com/refinedmods/refinedstorage/tree/v1.6.16), [wEzhu0F6](https://modrinth.com/mod/refined-storage/version/wEzhu0F6) | Java 8 candidate, 27 instruments |
| 1.16.5 | Forge 36.2.42 | [1.9.18](https://github.com/refinedmods/refinedstorage/tree/v1.9.18), [ubJGKwUA](https://modrinth.com/mod/refined-storage/version/ubJGKwUA) | Java 8 runtime candidate, integrated server fixture passed |
| 1.20.1 | Forge 47.3.12 | [1.12.4](https://github.com/refinedmods/refinedstorage/tree/v1.12.4), ZITLFjjf | Java 17 candidate |
| 1.20.1 | Fabric | — | No official release in the catalogue |
| 1.21.1 | NeoForge 21.1.240 | [2.0.13](https://github.com/refinedmods/refinedstorage2/tree/v2.0.13), sHHQkypn | Java 21 candidate |
| 1.21.1 | Fabric | 2.0.13, zuAgTOpc | Java 21 candidate |
| 26.1.2 | NeoForge 26.1.2.99 | [3.5.0](https://github.com/refinedmods/refinedstorage2/tree/v3.5.0), [l1fy4PmE](https://modrinth.com/mod/refined-storage/version/l1fy4PmE) | Java 25 candidate, transfer and crafting fixtures passed |
| 26.1.2 | Fabric Loader 0.19.3, API 0.155.2+26.1.2 | 3.5.0, [bDMUp3yv](https://modrinth.com/mod/refined-storage/version/bDMUp3yv) | Java 25 candidate, transfer and crafting fixtures passed |
| 26.2 | NeoForge and Fabric | — | No matching official release found |

Candidates use Machinometry 0.1.2. Forge reads existing network and node
managers. Both newer loaders read the graph, energy, storage and crafting components
of a single network container. Network samples use weak identity keys.

## Transfer observation

On 1.16.5 and 1.20.1 the hook wraps the individual storage calls inside
[Network on 1.16.5](https://github.com/refinedmods/refinedstorage/blob/v1.9.18/src/main/java/com/refinedmods/refinedstorage/apiimpl/network/Network.java) and
[Network on 1.20.1](https://github.com/refinedmods/refinedstorage/blob/v1.12.4/src/main/java/com/refinedmods/refinedstorage/apiimpl/network/Network.java).
The network overwrites its offer after a partial insertion, so the hook
accounts for each storage's accepted amount once. Extraction uses the
final returned stack. Only PERFORM calls count.

The modern hook reads the final return value of EXECUTE requests on
RootStorageImpl in [2.0.13](https://github.com/refinedmods/refinedstorage2/blob/v2.0.13/refinedstorage-storage/src/main/java/com/refinedmods/refinedstorage/api/storage/root/RootStorageImpl.java)
and [3.5.0](https://github.com/refinedmods/refinedstorage2/blob/v3.5.0/refinedstorage-storage-api/src/main/java/com/refinedmods/refinedstorage/api/storage/root/RootStorageImpl.java).
This includes intercepted inputs, as specified by the network API. The
network owns one rolling buffer per requested direction and resource class.
An expired subscription requires another complete observation interval.

## Live checks

The expanded NeoForge 1.21.1 fixture used a creative controller, a 1k
item store, an Autocrafter, a Wireless Transmitter, a Storage Monitor and an
External Storage connection to a barrel holding seven diamonds. It checked
the six additional dials, including an unset filter, a configured zero and
64 planks after crafting. A separate processing order with no attached machine
triggered the Crafting Errors alarm. Other live results below cover earlier
versions of the fixture unless stated otherwise.

The three required Forge 1.20.1 server GameTests passed. Alongside transfer
and reserve checks, a real crafter converted 16 oak logs to 64 planks. The
monitor showed an active job and intermediate progress. Removing the
controller cleared both gauges. A replacement restored the indexed pattern
with no stale job. The two original server GameTests passed on the 1.21.1 candidates. On Minecraft 26.1.2, transfer and crafting fixtures passed on each loader alongside vanilla’s built-in test. Run the matching command from the project root with a Machinometry binary available in Maven Local. Check the server log for three passed tests on Forge 1.20.1 and two on 1.21.1.

```sh
./gradlew -p platforms/forge-1.20.1 -PgameTests runGameTestServer
./gradlew -p platforms/neoforge-1.21.1 -PgameTests runGameTestServer
./gradlew -p platforms/fabric-1.21.1 -PgameTests runGameTestServer
```

On Forge 1.16.5 and 1.20.1, two disks accepted 2,000 of 2,100 items. Modern disks accepted 1,024 of 1,100. The fixtures also checked extraction, 4,100 fluid units in each direction (droplets on Fabric and mB on Forge and NeoForge), simulation, rejection and expiry. The modern crafting fixture observes an active job through completion.

On 1.21.1 and 26.1.2, a separate fixture cuts the cable between two drives, changes stock from 37 to 51 logs and secures the upstream network. After reconnection every dial must withhold readings until security is removed. The stock panel must then recover the new count. This scenario passed on NeoForge 1.21.1.

For 1.21.1 and 26.1.2, add `-PoffsetTests` to the GameTest command with a foundation candidate supporting `OffsetPanel.bind`. This puts both disks in one drive and binds eight panels to the same device. The checks cover separate item and fluid forecasts, capacities, disk counts, access to the drive front, protected network suppression and removal. Without this flag the tests use separate adjacent drives.

Both server tests passed with a local 1.21.1 NeoForge candidate and Refined Storage 2.0.13 using offset mode. The drive test binds the panels through the server API. It checks that the front block remains air. Player clicks, opening the disk menu and front extraction on a Storage Monitor still require separate client verification.

Fabric loads this add-on last in the fixture to exercise registration after Fabric API copies the supported block set. Use a foundation build containing [the late-registration fix](https://github.com/UpperMoon0/Machinometry/commit/b7476b714d48cca5449d18389cf9a0b3deca3dee). Older candidate binaries with the same development version can reject the block entity.

## Building Minecraft 26.1.2

Use Java 25 with the Gradle 9.4.0 wrapper inside the selected platform directory.
Both loaders consume a pinned Machinometry binary. The 26.1.2 build derives its
item definitions and string recipe ingredients from the shared models and
recipes.

```sh
(cd platforms/fabric-26.1.2 && ./gradlew build && ./gradlew -PgameTests runGameTestServer)
(cd platforms/neoforge-26.1.2 && ./gradlew build && ./gradlew -PgameTests runGameTestServer)
```

## Testing Forge 1.16.5

Launch Gradle with Java 21, with Java 17 and 8 available as toolchains. The
compiler targets Java 8. The opt-in smoke client creates a disposable flat
world, loads two 1k item blocks and one 64k fluid block, and checks four active
meters before removing the controller. Check the console for
both `MACHINOMETRY_RS_1165_TRANSFER_PASS` and `MACHINOMETRY_RS_1165_CRAFT_PASS`.
The latter requires a successful 64-plank job after controller replacement.

```sh
./gradlew -p platforms/forge-1.16.5 -Psmoke runClient
```

## Testing Forge 1.12.2

The 1.12.2 candidate uses Java 8 and its own Gradle wrapper. The [controller](https://github.com/refinedmods/refinedstorage/blob/v1.6.16/src/main/java/com/raoulvdberge/refinedstorage/tile/TileController.java)
stores the network directly. Its storage cache sends batched updates and
rebuilds. The tracker records the last player and timestamp. Neither exposes
committed quantities for each direction. A Forge loading plugin observes normal returns from
the four controller methods in RS 1.6.16. Only performed calls contribute.
Insertion subtracts the remainder from the requested amount. Extraction uses
the returned amount. If any method signature is missing, all four readings
stay unavailable. Stock gauges still use the cache. Look for
`MACHINOMETRY_RS_1122_STOCK_PASS` after testing simulations, 35 items in,
8 out, 4,100 mB in and out, window expiry and controller removal.
The client also passed the controller replacement and autocrafting check.
The physical monitor observed an active task, the progress gauge reported
an intermediate percentage and 16 logs yielded 64 planks. Require the
final `MACHINOMETRY_RS_1122_CRAFT_PASS` marker.

```sh
(cd platforms/forge-1.12.2 && ./gradlew build && ./gradlew -Psmoke runClient)
```
