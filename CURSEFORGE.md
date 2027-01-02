# Machinometry: Refined Storage

Fit your storage room with 22 instruments with 27 readings. Mount a dial on a
controller to monitor energy, compare item and fluid stocks across networks,
or watch the progress of active crafting jobs. Drive indicators distinguish
occupied slots from disks that have actually filled up. Selectable input and
output modes show how many items or how much fluid moved through the
network in the last 20 game ticks. Two switchable time gauges estimate when item or fluid disks will fill or empty at the current net rate.

**Mod compatibility** — Install [Machinometry 0.1.2](https://github.com/UpperMoon0/Machinometry/releases/tag/v0.1.2), Refined Storage and this add-on for the same Minecraft version and loader. Use CC: Tweaked to read disk space and job counts from your gauges. [Check versions](https://github.com/UpperMoon0/Machinometry-Refined-Storage/blob/main/COMPATIBILITY.md) · [HUD, computer and display options](https://github.com/UpperMoon0/Machinometry/blob/main/docs/compatibility.md)

[![Watch the Machinometry trailer on YouTube](https://i.ytimg.com/vi/eMo6mSLYGQw/maxresdefault.jpg)](https://www.youtube.com/watch?v=eMo6mSLYGQw)

[Watch the Machinometry trailer on YouTube](https://www.youtube.com/watch?v=eMo6mSLYGQw)

## Disk storage room

The two drive gauges show how many slots hold disks. The center indicator checks that the controller is active. Use the open grids between the dials to access the network.

![Disk storage room](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Refined-Storage/main/docs/gallery/room.png)

![Two occupied slots on the left drive and six on the right, with the controller active](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Refined-Storage/main/docs/gallery/detail.png)

Right-click the **Node Activity Indicator** to open its settings. The screen shown here uses [OpenUI MC](https://github.com/UpperMoon0/OpenUI-MC).

![Node Activity Indicator settings in OpenUI MC](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Refined-Storage/main/docs/gallery/ui.png)

### All 27 instrument faces

*NeoForge 1.21.1. This gallery uses Ponder example readings. The workshop and settings above show live machines.*

![All 27 instrument faces on NeoForge 1.21.1 with Ponder example readings](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Refined-Storage/main/docs/gallery/faces.png)

## Selecting a reading

Craft the first gauge in each row. Right-click it with an empty hand, open **Readings**, choose a **Measurement** and press **Apply reading**. Choose a mode before linking an offset panel. Alarm settings are saved separately. A new alternate mode starts with its alarm off.

- Time to Full Item Disks → Time to Empty Item Disks
- Time to Full Fluid Disks → Time to Empty Fluid Disks
- Network Item Insertion → Item Extraction → Fluid Insertion → Fluid Extraction

Mount two copies to see incoming and outgoing traffic together.

Old installations keep their reading and alarm. Craft a spare legacy variant alone to recover the primary gauge. This produces a fresh item.

Requires **Machinometry 0.1.2** or newer. Open **Readings** in the gauge settings to inspect recent samples. Under **Display**, choose **Diagnostic** or **Live value**, then press **Apply reading**. The Gauge Configurator copies the measurement, display and active alarm to compatible gauges. The needle and alarm keep using the live reading.

| Recent measurement | Instrument |
| --- | --- |
| Estimated seconds to zero at net drain | Selected Item Stock Gauge, Network Energy Gauge |
| Drop from the sampled peak | Wireless Range Gauge, External Item Storage Gauge, Device Counter, Pattern Counter |
| Smallest spare capacity, negative on overload | Crafter Slot Gauge, Item Disk Capacity Gauge, Fluid Disk Capacity Gauge |
| Current value minus the sampled minimum | Crafting Backlog Gauge, Network Energy Demand Meter |
| Consecutive ticks above or below zero | Crafting Error Counter, Full Disk Indicator, Crafting Job Counter |
| Consecutive ticks at zero | Node Activity Indicator |
| Net change per game second | Network Item Stock Gauge, Network Fluid Stock Gauge |
| Changes between consecutive readings | Disk Occupancy Gauge |
| Ticks unchanged | Crafting Progress Gauge |

Only supported instruments appear on each version. Durations cover the current sample window. Forecasts assume the observed net rate continues.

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

## Documentation and support

- [Instrument guide](https://github.com/UpperMoon0/Machinometry-Refined-Storage)
- [Join the Discord community](https://discord.gg/4vD9WuT2As)
- [Report bugs on GitHub](https://github.com/UpperMoon0/Machinometry-Refined-Storage/issues)

[GNU General Public License v3.0 only](https://github.com/UpperMoon0/Machinometry-Refined-Storage/blob/main/LICENSE)
