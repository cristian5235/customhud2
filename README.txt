Custom HUD (Fabric, MC 1.21.11) - recreates the Lunar-style HUD from the screenshots at GUI scale 3.
Hotbar, crosshair, inventory and tab list stay VANILLA (customTabList is off by default).

- Bottom-right item/armor column: main hand, helmet, chest, legs, boots, offhand (empty ones skipped).
  Damageable = durability number (green->red) + durability bar; others = total count in your inventory.
- Top-right effect tiles: icon, level (II, III..) and time left (seconds, or minutes like 5m).
- /hudedit : drag the two boxes, toggle them, Esc to save. Config: config/customhud.json
- GUI scale is forced to 3 at startup (forceGuiScale3).

BUILD: fix versions in gradle.properties from https://fabricmc.net/develop (MC 1.21.11, Yarn),
add the Gradle wrapper, ./gradlew build -> build/libs/customhud-1.0.0.jar -> mods/ (+ Fabric API).
