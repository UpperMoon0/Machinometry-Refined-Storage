# Machinometry: Refined Storage

Fit your storage room with twenty-seven physical instruments. Mount a dial on a
controller to monitor energy, compare item and fluid stocks across networks,
or watch the progress of active crafting jobs. Drive indicators distinguish
occupied slots from disks that have actually filled up. Separate input and
output meters show how many items or how much fluid moved through the
network in the last 20 game ticks. Four time gauges estimate when item or fluid disks will fill or empty at the current net rate.

## Disk storage room

The two drive gauges show how many slots hold disks. The center indicator checks that the controller is active. Use the open grids between the dials to access the network.

![Disk storage room](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Refined-Storage/main/docs/gallery/room.png)

![Two occupied slots on the left drive and six on the right, with the controller active](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Refined-Storage/main/docs/gallery/detail.png)

Right-click the **Node Activity Indicator** to open its settings. The screen shown here uses [OpenUI MC](https://github.com/UpperMoon0/OpenUI-MC).

![Node Activity Indicator settings in OpenUI MC](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Refined-Storage/main/docs/gallery/ui.png)

### All 27 instrument faces

*NeoForge 1.21.1. This gallery uses Ponder example readings. The workshop and settings above show live machines.*

![All 27 instrument faces on NeoForge 1.21.1 with Ponder example readings](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Refined-Storage/main/docs/gallery/faces.png)

## Switching readings at the crafting grid

Craft the first instrument in a row. Place it alone in any crafting grid to get the next one. Repeat to cycle back.

- Estimated Time to Full Item Disks → Time to Empty Item Disks → Time to Full Item Disks
- Estimated Time to Full Fluid Disks → Time to Empty Fluid Disks → Time to Full Fluid Disks
- Network Item Insertion → Item Extraction → Fluid Insertion → Fluid Extraction → Item Insertion

Use separate meters to see incoming and outgoing traffic at the same time.

Existing installations keep their readings and alarms. Conversions create a fresh item. Use an unconfigured spare if you want to preserve a setup.

## Using the instruments

Follow a Storage Monitor’s item filter, check one external inventory or read
the range of a wireless transmitter. Check your crafter’s pattern slots,
track item requests and wire an alarm for jobs reporting a machine fault.

Right-click to open settings. Set a threshold, then
wire the warning output to a lamp or read the dial with a
comparator. The instruments observe the machines behind them without joining
the network.

Requires [Machinometry](https://github.com/UpperMoon0/Machinometry) and
Refined Storage on both client and server. Match the Minecraft version and
loader across all three mods.

[Instrument guide](https://github.com/UpperMoon0/Machinometry-Refined-Storage) · [NsTut Discord](https://discord.gg/4vD9WuT2As)

[GNU General Public License v3.0 only](https://github.com/UpperMoon0/Machinometry-Refined-Storage/blob/main/LICENSE)
