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
- Withhold pings after firing unless a weapon is audible, with wider threat detection. Scores 84.3% and 93.1% on f2ef9b2e77916510 and 6201. More shots and more pings overall on the fresh maps. Quiet search at ten-second intervals until passive contact scored 88.2% on both. Retain the original ping schedule.
- Increasing steering gain in the last eight seconds of flight scored 92.2% and 91.2%. One additional draw on each, no gain in kills. Keep constant gain.
- Three-shot limit and 90 s withdrawal used 193 and 198 weapons versus 226 and 222. Scores 94.1% and 87.3%. Fewer shots cost kills against Gemini on 6201. Keep flexible salvo size.
- Independent random seed 0326df0f4953363b with 2d3ea45. 17-0-0, 16-0-1, 12-4-1. 90.2% score. Gemini games 2, 4, 14 and 17 spent all eight weapons. Three losses and one timeout among those four.
- Range-triggered depth change at 700 and 350 m after the salvo scored 89.2%, 92.2%, 91.2% on f2ef9b2e77916510, 6201, 0326df0f4953363b. Two additional losses on the first set outweighed one timeout converted to a win on the last. Retain periodic depth changes.
- Round 2. Fresh seeds d84ad119a2bb090b and 5a2f62a0eb4ed7a6 scored 83.3% and 78.4% at 730f55d. All three games on map 5d327267f367bd28 ended in terrain damage at 60 s. Gemini game 8 on the second seed ended in a boundary forfeit.
- Raised the shallow-water threshold from -40 to -55 m. Penalized projected boundary margins below 150 m and applied reverse below 100 m. The two new seeds scored 86.3%, 79.4%. Map 6 now has two wins and one combat loss. No boundary forfeits. Earlier seeds 6201, f2ef9b2e77916510, 0326df0f4953363b each scored 94.1%. Across 255 games, 220-18-17 (89.6%) versus 217-26-12 (87.5%).
- Against Gemini alone, six-second displacement for cruise velocity and a 40 s lead limit gave 57-20-8 over the five seeds. Original tracking gave 60-17-8. Keep 25 s and the latest filtered velocity.
- Restricting launch angle to 0.32 rad beyond 2.8 km gave Gemini results 59-16-10. Equal score to 60-17-8, fewer wins. Keep 0.65 rad.
- Giving the nearest echo priority and including closing bow contacts scored 53-22-10 against Gemini. The original bearing filter performed better.
- Gemini proximity fuse 5 m gave 59-17-9 and 11 m gave 58-18-9. Keep 6 m. Wider fuse raised hit count but reduced kills.
- Independent random seed a8ec6b56218e2c81 after 45aba70 scored 16-1-0, 16-0-1, 9-5-3 (84.3%). Claude game 2 and Gemini game 14 lost before firing. Three other Gemini losses spent eight weapons. No boundary forfeits.
- Round 3. New random seeds e28cc1ec796583a1 and c024f073f48e08c2 at f58fd17 gave 17-0-0, 17-0-0, 9-6-2 and 17-0-0, 14-1-2, 8-6-3. Two Gemini losses on the latter seed fired no weapons. Sustained 15 m/s retreats after long-range launches often left Sol's weapons hundreds of metres short. Use these seeds plus d84ad119a2bb090b, 5a2f62a0eb4ed7a6 and 6201 as a five-seed Gemini comparison (48-26-11).
- Holding the attack course through threat warnings scored 39-25-21 against Gemini. Instead, steering toward a strong passive submarine bearing for up to 25 s when the active track is stale scored 49-23-13. On c024f073f48e08c2 game 8, Sol turned a no-shot loss into a win with 987 HP.
- Full house reruns on the two fresh seeds scored 88.2% and 83.3%, up from 86.3% and 81.4%. Extra checks on f2ef9b2e77916510 and 0326df0f4953363b scored 95.1% and 91.2% versus 94.1% and 94.1%. Combined 175-14-15 versus 174-16-14, a small gain. Keep the passive search cue.
