# Compatibility evidence

[Upstream release catalogue](https://modrinth.com/mod/refined-storage/versions)
and the source tags below identify the dependencies. No row has completed
client, server, crafting and coexistence acceptance yet.

| Minecraft | Loader | Refined Storage | Status |
| --- | --- | --- | --- |
| 1.12.2 | Forge | 1.6.16 | No legacy foundation module |
| 1.16.5 | Forge | 1.9.18 | No legacy foundation module |
| 1.20.1 | Forge 47.3.12 | [1.12.4](https://github.com/refinedmods/refinedstorage/tree/v1.12.4), ZITLFjjf | Java 17 candidate |
| 1.20.1 | Fabric | — | No official release in the catalogue |
| 1.21.1 | NeoForge 21.1.240 | [2.0.13](https://github.com/refinedmods/refinedstorage2/tree/v2.0.13), sHHQkypn | Java 21 candidate |
| 1.21.1 | Fabric | 2.0.13, zuAgTOpc | Foundation lacks the corresponding probe platform |
| 26.1.2 | NeoForge and Fabric | [3.5.0](https://github.com/refinedmods/refinedstorage2/tree/v3.5.0), l1fy4PmE and bDMUp3yv | Foundation lacks the corresponding probe platforms |
| 26.2 | NeoForge and Fabric | — | No matching official release found |

Candidates use Machinometry 0.1.0. Forge reads existing network and node
managers. NeoForge reads the graph, energy, storage and crafting components
of a single network container. Network samples use weak identity keys.
