# Item Track

Item Track adds counters to the gear you use. See how much damage your shield has blocked, how many jumps you’ve made in a pair of boots, or how much treasure you’ve reeled in with a fishing rod. The counter is stored on the item and displayed in its tooltip.

## Commands

Hold an item and run:

```mcfunction
/stattrack add <stat>
```

Tab completion shows the stats available for the held item.

- `/stattrack` — View the held item’s stat.
- `/stattrack remove` — Clear the held item’s tracker.
- `/stattrack limit` — Check your tracking usage.

Tracking is unlimited by default. Set a cap with `/stattrack config limit <number|unlimited>`. Fabric Permissions API is also supported.

## Available Stats

| Stat | Command ID | Compatible items |
| --- | --- | --- |
| Player Kills | `player_kills` | Held item |
| Mob Kills | `mob_kills` | Held item |
| Most Killed Mob | `most_killed` | Held item |
| Most Killed Player | `most_killed_player` | Held item |
| Blocks Mined | `blocks_mined` | Held item |
| Damage Absorbed | `damage_absorbed` | Armor |
| Blocks Flown | `blocks_flown` | Elytra |
| Arrows Fired | `arrows_fired` | Bow or crossbow |
| Logs Stripped | `logs_stripped` | Axe |
| Treasure Catches | `treasure_catches` | Fishing rod |
| Distance Traveled | `distance_traveled` | Boots or leggings. Counts walking and sprinting. |
| Jumps | `jumps` | Boots |
| Damage Blocked | `damage_blocked` | Shield |

*Item lore styling inspired by Monumenta MMO.*
