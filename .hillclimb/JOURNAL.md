# Sol 6.2

SeaRobots 0.1.5. All trials use house-only sparring. W-L-D in Claude, Codex, Gemini order. Score counts a draw as half.

- Baseline fc36fd8, 17 shared maps, seed 6201. 9-1-7, 12-1-4, 1-8-8. 61.8% score. Active fixes, 2.6 km launches and independent homing scored 81 hits from 176 shots. Straight-line terrain checks and periodic dives cost HP in 36/51 games. Gemini often fired first.
- Next trial on the same maps extends launch range to 3.5 km, restricts dives to threats and scores projected turns for terrain and boundary clearance.
- Projected turns and 3.5 km launch envelope gave 16-1-0, 16-1-0, 11-4-2. 86.3% score. Collisions fell to 9/51. Map 12 (2a6d0dbefb1fbf19) caused three identical losses before firing. Test a wider safety margin where an obstruction is unavoidable.
- Wider clearance and braking for all shallow water eliminated collision damage against Gemini, but fell to 10-5-2. Keep the faster approach on ordinary slopes.
- Reverse only if projected floor rises above -40 m in the next 35 s. Same 17 maps gave 17-0-0, 17-0-0, 12-3-2. Score 92.2%, 89 hits from 224 shots. Six games with collision damage and no losses to terrain. All three map 12 games won. Peak CPU 687 ms.
- Independent Maven match33 against Gemini, seed 6262, six threads. 26 wins in 33, seven saved non-win replays, zero forfeits. Peak CPU 890 ms under the 30 s match cap.
