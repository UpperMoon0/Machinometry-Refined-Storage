# Build a Refined Storage panel

Use a small powered network with a Controller, Grid and Disk Drive. Install one ordinary, finite item disk. Choose a test network without a Security Manager or security device. Secured networks intentionally hide public readings, even when the device is inactive.

![The blue scale on the far right shows one active node. Its yellow relay window means the configured alarm is on.](workshop.png)

*The blue scale on the far right shows one active node. Its yellow relay window means the configured alarm is on.*

## 1. Tell a full drive from a full disk

1. Place **Disk Occupancy** on a free side of the drive. Place **Item Disk Capacity** on another side. Both displays should face out.
2. Right-click each display with an empty hand. Occupancy should show one installed disk. Capacity should show how many items it holds and its total space.
3. Insert 64 cobblestone through the Grid. If the disk was empty and the network has no other storage, the item count rises to 64. Occupancy stays at one disk.
4. Add **Saturation Alarm** to the drive. Fill the disk. The alarm now sees one full disk out of one. Install a second empty disk and the fraction becomes one out of two, even if the new disk is much larger.

For a warning at 80% of **item space**, use Item Disk Capacity. Sneak and right-click with an empty hand until the threshold reads 80%. The sequence goes from 100% to disabled, then up in ten-point steps. Place a redstone lamp beside the dial. Keep its signal clear of the Controller’s redstone input.

## 2. Watch one item from another room

Set the network’s Storage Monitor to oak planks. Attach **Selected Item Stock** to a free side and inspect the exact count. A configured item with none in storage gives zero. A blank filter, a fluid filter or an inactive monitor hides the needle.

With Machinometry: Create and Create 6 on Minecraft 1.20.1 or 1.21.1, you can show a reading from any Machinometry instrument on a Display Board.

1. Mount the gauge on its machine and check the reading with an empty hand.
2. Assemble a Display Board and drive it with a spinning cogwheel.
3. Hold a Display Link and right-click the board to select the destination.
4. Without sneaking, place the link on a free face of the gauge. Open the link, choose **Instrument Reading**, select a row and confirm.

The link refreshes once per second. Two dashes mean the reading is unavailable. Keep the gauge, machine and display loaded and within Create’s link range. For a warning lamp, use the alarm output at the gauge.

To check a single barrel, mount **External Item Storage** on its External Storage connection. The network stock total can already include the barrel. Adding the two readings would double-count those items.

## 3. Follow a job from request to delivery

Install a plank pattern in a Crafter or Autocrafter, depending on your version. Provide 16 oak logs and ask the Grid to craft 64 oak planks. Use a larger request if the job finishes too quickly to inspect.

| Question | Dial | Where to put it |
| --- | --- | --- |
| Did I install a pattern here? | Crafter Slots | On the machine holding the pattern |
| Is the job listed? | Crafting Monitor | On the Controller or a connected single-network device |
| How much did I request? | Crafting Backlog | On the same network |
| How far along are the jobs? | Crafting Progress | On the same network |
| Did a machine report a problem? | Crafting Errors | On the same network |

The backlog includes all 64 requested planks until the task leaves the list. It excludes fluid jobs. Progress gives every job equal weight and goes blank when there are no jobs. A slow job can have zero reported errors. Check the processing machine and its connection if an error appears.

## 4. Compare traffic with a forecast

Mount **Item Insertion** and **Item Extraction** on connected devices. Allow 20 complete ticks for the first rate reading. Move items in and out through the Grid. Equal traffic can leave the stored amount unchanged while both meters register transfers.

Mount **Estimated Time to Full Item Disks** directly on the drive. Keep inserting items steadily for ten seconds. With 600 spaces free and net growth of 20 items per second, expect about 30 seconds remaining. A pause, reversal or disk swap can clear the estimate. A full disk reads zero seconds to full.

[All 27 dials and their scales](../README.md#reading-a-machine) · [Supported versions](../COMPATIBILITY.md)
