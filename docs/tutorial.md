# Build a Refined Storage panel

Use a small powered network with a Controller, Grid and Disk Drive. Install one ordinary, finite item disk. Choose a test network without a Security Manager or security device. Secured networks intentionally hide public readings, even when the device is inactive. Once a meter sees a protected network, it drops the previous transfer counts. After access returns, allow one full second for a new reading.

![The blue scale on the far right shows one active node. Its yellow relay window means the configured alarm is on.](workshop.png)

*The blue scale on the far right shows one active node. Its yellow relay window means the configured alarm is on.*

## Leave space at the drive

Build a row of dials within eight blocks. Right-click air with the Gauge Configurator and choose **Link machine**. Crouch and use the tool on the drive, then stand up and use it on one dial within 30 seconds. Repeat for each dial. The drive bays and cables stay accessible, even when all eight drive instruments share one mixed drive. Changing the monitored drive also changes which disks and trends you see.

## 1. Tell a full drive from a full disk

1. Place **Disk Occupancy Gauge** on a free side of the drive. Place **Item Disk Capacity Gauge** on another side. Both displays should face out.
2. Check both displays. Occupancy should show one installed disk. Capacity should show how full that disk is.
3. Insert 64 cobblestone through the Grid. If the disk was empty and the network has no other storage, the item count rises to 64. Occupancy stays at one disk.
4. Add **Full Disk Indicator** to the drive. Fill the disk. The alarm now sees one full disk out of one. Install a second empty disk and the fraction becomes one out of two, even if the new disk is much larger.

For a warning at 80% of **item space**, use Item Disk Capacity Gauge. Right-click to open settings. Set the threshold to 80% and select **Apply** if shown. Place a redstone lamp beside the dial. Keep its signal clear of the Controller’s redstone input.

## 2. Watch one item from another room

Set the network’s Storage Monitor to oak planks. Attach **Selected Item Stock Gauge** to a free side and inspect the exact count. A configured item with none in storage gives zero. A blank filter, a fluid filter or an inactive monitor hides the needle.

With Machinometry: Create and Create 6 on Minecraft 1.20.1 or 1.21.1, you can show a reading from any Machinometry instrument on a Display Board.

1. Mount the gauge on its machine and check that the needle is visible.
2. Assemble a Display Board and drive it with a spinning cogwheel.
3. Hold a Display Link and right-click the board to select the destination.
4. Without sneaking, place the link on a free face of the gauge. Open the link, choose **Instrument Reading**, select a row and confirm.

The link refreshes once per second. Two dashes mean the reading is unavailable. Keep the gauge, machine and display loaded and within Create’s link range. For a warning lamp, use the alarm output at the gauge.

To check a single barrel, mount **External Item Storage Gauge** on its External Storage connection. The network stock total can already include the barrel. Adding the two readings would double-count those items.

## 3. Follow a job from request to delivery

Install a plank pattern in a Crafter or Autocrafter, depending on your version. Provide 16 oak logs and ask the Grid to craft 64 oak planks. Use a larger request if the job finishes too quickly to inspect.

| Question | Dial | Where to put it |
| --- | --- | --- |
| Did I install a pattern here? | Crafter Slot Gauge | On the machine holding the pattern |
| Is the job listed? | Crafting Job Counter | On the Controller or a connected single-network device |
| How much did I request? | Crafting Backlog Gauge | On the same network |
| How far along are the jobs? | Crafting Progress Gauge | On the same network |
| Did a machine report a problem? | Crafting Error Counter | On the same network |

The backlog includes all 64 requested planks until the task leaves the list. It excludes fluid jobs. Progress gives every job equal weight and goes blank when there are no jobs. A slow job can have zero reported errors. Check the processing machine and its connection if an error appears.

## 4. Compare traffic with a forecast

Mount two **Network Item Insertion Meters** on connected devices. Open **Readings** on the second to select **Network Item Extraction**. Allow 20 complete ticks for the first rate reading. Move items in and out through the Grid. Equal traffic can leave the stored amount unchanged while both meters register transfers.

Read the ivory band on the fluid meter. A wide crown marks insertion into the network. A wide foot marks extraction. Both attach to the side of a network device. Neither moves fluid.

![ME fluid meters on the left and Refined Storage meters on the right, each pair measuring 8,000 mB/s in and 4,000 mB/s out](fluid-meters.png)

*On both networks, 400 mB enters and 200 mB leaves each tick. The needles differ because the default scales differ. Each pair works independently.*

The ME and Refined Storage meters keep their original automatic scales so existing percentage alarms and comparators stay calibrated. ME uses 256 items/s and 10,000 native fluid units/s. Refined Storage uses 128 items/s and 16 buckets/s. To compare traffic on the same scale, set **Full scale** on both networks to 128 for items or 16,000 mB for fluids (1,296,000 droplets on Fabric). This calibrates the comparator and percentage alarm. The physical dial keeps its native scale.

Mount **Estimated Time to Full Item Disks** directly on the drive. Keep inserting items steadily for ten seconds. With 600 spaces free and net growth of 20 items per second, expect about 30 seconds remaining. A pause, reversal or disk swap can clear the estimate. A full disk reads zero seconds to full.

[All 27 dials and their scales](../README.md#reading-a-machine) · [Supported versions](../COMPATIBILITY.md)
