# Machinometry: Refined Storage

<img src="shared/src/main/resources/assets/machinometry_refined_storage/logo.png" alt="Machinometry Refined Storage gauge" width="96" align="right">

Check how many crafting jobs are running, see when a drive fills up, and watch
your network’s energy reserve from the factory floor. Twenty-two instruments offer 27 readings and
read existing Refined Storage machines without adding a cable or controller.

**Mod compatibility** — Install [Machinometry 0.1.2](https://github.com/UpperMoon0/Machinometry/releases/tag/v0.1.2), Refined Storage and this add-on for the same Minecraft version and loader. Use CC: Tweaked to read disk space and job counts from your gauges. [Check versions](COMPATIBILITY.md) · [HUD, computer and display options](https://github.com/UpperMoon0/Machinometry/blob/main/docs/compatibility.md)

[Build a storage panel](docs/tutorial.md) · [Machinometry](https://github.com/UpperMoon0/Machinometry) · [NsTut Discord](https://discord.gg/4vD9WuT2As) · [Changelog](CHANGELOG.md)

## Disk storage room

The two drive gauges show how many slots hold disks. The center indicator checks that the controller is active. Use the open grids between the dials to access the network.

![Disk storage room](docs/gallery/room.png)

![Two occupied slots on the left drive and six on the right, with the controller active](docs/gallery/detail.png)

Right-click the **Node Activity Indicator** to open its settings. The screen shown here uses [OpenUI MC](https://github.com/UpperMoon0/OpenUI-MC).

![Node Activity Indicator settings in OpenUI MC](docs/gallery/ui.png)

### All 27 instrument faces

*NeoForge 1.21.1. This gallery uses Ponder example readings. The workshop and settings above show live machines.*

![All 27 instrument faces on NeoForge 1.21.1 with Ponder example readings](docs/gallery/faces.png)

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

## Installation

Use the
same Minecraft version and loader for Refined Storage, Machinometry and this
add-on on the server and each client. The [compatibility table](COMPATIBILITY.md)
lists the candidate versions. The [AE2 add-on](https://github.com/UpperMoon0/Machinometry-AE2)
is independent.

Hover over the instrument and hold **W** for a Ponder placement lesson or **G** for a GuideME page with its recipe. Both viewers are optional. The dial reads the attached machine or network without moving resources. Check the [guide availability table](https://github.com/UpperMoon0/Machinometry#in-game-help) for your loader.

![Ponder shows where to place the Device Counter](docs/workshop-lesson.png)

## Reading a machine

Place an instrument on a controller or a network device with a single network
connection. Its display faces you. For example, place a Network Energy Gauge
on a controller and a Full Disk Indicator directly on a disk drive. In a mixed
drive the alarm counts disks, so a large fluid disk and a small item disk
each contribute one slot.

Right-click to open settings. Set the alarm threshold
and choose which faces send power. The threshold survives a restart. The
comparator gives 0–15 across the displayed scale. The enabled warning lamp and
redstone output turn on at the threshold. Nominal scales limit needle travel
only. The numeric reading retains the full value.

| Dial | What it measures | Full scale |
| --- | --- | --- |
| Node Activity Indicator | Local active state, or the legacy controller’s run permission | On |
| Device Counter | Graph entries, including infrastructure | 64 |
| Network Energy Gauge | Reported stored FE | Reported capacity |
| Network Energy Demand Meter | Legacy network demand or summed active node costs on modern networks | 256 FE/t |
| Selected Item Stock Gauge | Network count for the item configured on the monitored Storage Monitor | 65,536 items |
| External Item Storage Gauge | Items reported through one External Storage connection | 65,536 items |
| Wireless Range Gauge | Active Wireless Transmitter’s upgraded range | 64 blocks |
| Crafter Slot Gauge | Occupied pattern slots in the monitored Crafter or Autocrafter | Local pattern slots |
| Crafting Backlog Gauge | Original item quantities requested by currently listed jobs | 1,024 items |
| Crafting Error Counter | Jobs reporting one or more missing, locked or rejecting machines | 1 job |
| Network Item Stock Gauge | Items visible in the network storage view | 65,536 items |
| Network Fluid Stock Gauge | Fluid visible in the network storage view | 256,000 mB |
| Item Disk Capacity Gauge | Stored items in standard item disks in this drive | Sum of finite item capacities |
| Fluid Disk Capacity Gauge | Stored fluid in standard fluid disks in this drive | Sum of finite fluid capacities |
| Estimated Time to Full Item Disks | Remaining space divided by net item growth | 3,600 seconds |
| Estimated Time to Empty Item Disks | Stored items divided by net item loss | 3,600 seconds |
| Estimated Time to Full Fluid Disks | Remaining space divided by net fluid growth | 3,600 seconds |
| Estimated Time to Empty Fluid Disks | Stored fluid divided by net fluid loss | 3,600 seconds |
| Network Item Insertion Meter | Items accepted into the network | 128 items/s |
| Network Item Extraction Meter | Items returned by the network | 128 items/s |
| Network Fluid Insertion Meter | Fluid accepted into the network | 16 buckets/s |
| Network Fluid Extraction Meter | Fluid returned by the network | 16 buckets/s |
| Disk Occupancy Gauge | Installed disks in the monitored drive | Drive slots |
| Full Disk Indicator | Disks reported full by the monitored drive | Installed disks |
| Crafting Job Counter | Tasks reported by the crafting service | 8 |
| Crafting Progress Gauge | Arithmetic mean of the task percentages, each job weighted equally | 100% |
| Pattern Counter | Entries in the network pattern collection | 128 |

Set a Storage Monitor to oak planks, then attach Selected Item Stock Gauge to a
free side. The gauge sums all variants that match the monitor’s comparison settings. An empty
filter, fluid filter or inactive monitor hides the needle. A configured item
with no stock reads zero. To check one barrel, place External Item Storage Gauge on
its External Storage connection. On older networks switch that connection to
item mode and use the standard item provider. Custom providers on Refined
Storage 1.x are unavailable. The reading follows the attached storage’s own view, so avoid
adding it to the network total.

Wireless Range Gauge shows the transmitter’s reach in blocks while active. Check
the player’s distance and permissions separately. Crafter Slot Gauge measures
pattern space. Crafting Backlog Gauge counts a request for 64 planks as 64 items
until the job leaves the list, even if some planks are already made. It skips
fluid jobs. Crafting Error Counter counts each affected job once and clears when
Refined Storage drops the error. Slow progress alone never triggers this alarm.

Transfer meters need 20 complete game ticks of observation before showing
a rate. They measure successful network requests in each direction, including
crafting and external storage traffic. Modern networks include intercepted
inputs accepted by crafting listeners. A request for 64 items that returns
12 contributes 12 to extraction. Simulations, rejected requests and storage
changes outside those calls do not count. Each direction has its own meter.

Capacity gauges hide the needle if no matching disk is present or a matching
disk has unknown or unlimited capacity. Mixed drives keep item and fluid
capacities separate. The modern gauges recognize the standard RS disk classes.

## Leave room for cables and controls

Place the gauge within eight blocks. Right-click air with the Gauge Configurator and choose **Link machine**. Crouch and use it on the device. Release crouch and use it on the gauge within 30 seconds. Repeat on the same device for each additional reading.

For a mixed drive, select that drive for all eight readings. You can monitor item and fluid capacity, four time estimates, occupied slots and full disks while leaving the bays open. A second drive has its own disks and history. Keep the Storage Monitor screen, Crafter output, External Storage inventory face and Wireless Transmitter connection clear.

## Time estimates

Target the drive for each time estimate. It uses the last ten seconds of
net change for that drive and resource class. For example, 600 items of free capacity
at a net increase of 20 items per second gives an estimate of 30 seconds.
A full or empty drive reads zero for that endpoint. Otherwise, the needle
stays hidden until a matching trend is established. A change of direction,
a second without change, a disconnected network or a disk replacement
starts a new observation period. Filters and future machine activity can
change the outcome. Use transfer meters for committed throughput.

On Fabric, fluid readings are in droplets (81,000 per bucket) and energy is in E.
The Network Fluid Stock Gauge spans the same 256 buckets on all three platforms.

Demand is a reported cost. Stock is a snapshot, including visible external
storage. Neither measures committed transfers. Counts and capacity reflect
the limits of upstream storage APIs. Disk occupancy measures slots, so a disk
with unlimited space still occupies one slot. Network-wide readings may lag
by a sampling interval. Avoid wiring an alarm back into the machine it observes.

## Troubleshooting

Networks with security devices suppress public readings, even when the device is inactive.

A hidden needle means the source is unavailable. Check the block directly
behind the face. Use a single-network target instead of a relay with several
containers. Progress requires a task. Saturation requires an active drive with
at least one disk. Network Energy Gauge needs a positive finite reported capacity.
Changing dimensions or unloading the machine can interrupt readings and reset
the mean. A needle at zero indicates a valid reading.

## Computers

Read these instruments from Lua with the optional [Machinometry computer interface](https://github.com/UpperMoon0/Machinometry/blob/main/docs/computers.md). The computer reads the same server sample as the dial.

## License

[GNU General Public License v3.0 only](LICENSE) (GPL-3.0-only).
