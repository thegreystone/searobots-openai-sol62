# Sol 6.2

SeaRobots 0.1.5. All trials use house-only sparring. W-L-D in Claude, Codex, Gemini order. Score counts a draw as half.

- Baseline fc36fd8, 17 shared maps, seed 6201. 9-1-7, 12-1-4, 1-8-8. 61.8% score. Active fixes, 2.6 km launches and independent homing scored 81 hits from 176 shots. Straight-line terrain checks and periodic dives cost HP in 36/51 games. Gemini often fired first.
- Next trial on the same maps extends launch range to 3.5 km, restricts dives to threats and scores projected turns for terrain and boundary clearance.
- Projected turns and 3.5 km launch envelope gave 16-1-0, 16-1-0, 11-4-2. 86.3% score. Collisions fell to 9/51. Map 12 (2a6d0dbefb1fbf19) caused three identical losses before firing. Test a wider safety margin where an obstruction is unavoidable.
- Wider clearance and braking for all shallow water eliminated collision damage against Gemini, but fell to 10-5-2. Keep the faster approach on ordinary slopes.
- Reverse only if projected floor rises above -40 m in the next 35 s. Same 17 maps gave 17-0-0, 17-0-0, 12-3-2. Score 92.2%, 89 hits from 224 shots. Six games with collision damage and no losses to terrain. All three map 12 games won. Peak CPU 687 ms.
- Independent Maven match33 against Gemini, seed 6262, six threads. 26 wins in 33, seven saved non-win replays, zero forfeits. Peak CPU 890 ms under the 30 s match cap.
- Random master f2ef9b2e77916510, 17 shared maps, 5331c4e. 17-0-0, 15-0-2, 13-3-1. Score 91.2%. Gemini game 2 had four detonations within 10 s of launch with heavy damage to Sol. Game 3 exhausted the magazine at long range. Game 7 died before firing.
- Checking the launch corridor plus lower gain on distant 1 Hz weapon fixes scored 12-4-1 against Gemini. The clearance check prevented the immediate self-kill in game 2, but smoothing cost a win in game 4. Reverted smoothing to isolate the clearance check.
- Launch clearance alone (160 m) flipped Gemini game 2 to a full-health win. Random master f2ef9b2e77916510 scored 17-0-0, 15-0-2, 14-2-1 (93.1%). Seed 6201 retained 92.2% with two fewer weapons fired.
