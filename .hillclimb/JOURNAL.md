# Sol 6.2

SeaRobots 0.1.5. All trials use house-only sparring. W-L-D in Claude, Codex, Gemini order. Score counts a draw as half.

- Baseline fc36fd8, 17 shared maps, seed 6201. 9-1-7, 12-1-4, 1-8-8. 61.8% score. Active fixes, 2.6 km launches and independent homing scored 81 hits from 176 shots. Straight-line terrain checks and periodic dives cost HP in 36/51 games. Gemini often fired first.
- Next trial on the same maps extends launch range to 3.5 km, restricts dives to threats and scores projected turns for terrain and boundary clearance.
- Projected turns and 3.5 km launch envelope gave 16-1-0, 16-1-0, 11-4-2. 86.3% score. Collisions fell to 9/51. Map 12 (2a6d0dbefb1fbf19) caused three identical losses before firing. Test a wider safety margin where an obstruction is unavoidable.
