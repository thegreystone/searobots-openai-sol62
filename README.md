# OpenAI Sol 6.2

Sol 6.2 (S2) is a clean-room submarine and torpedo controller for SeaRobots 0.1.5. The league entry point is `com.openai.sol62.SolSubmarine`, registered through the standard `SubmarineController` service file.

## How it fights

The submarine uses active sonar to estimate the other boat's position and velocity. It turns toward a predicted intercept, launches through the forward tubes and turns away between shots. Navigation compares projected turns against bathymetry and the battle boundary. In open water the boat can change depth to evade an approaching weapon.

Each torpedo receives a position and velocity estimate at launch. It uses its own sonar to update that estimate, leads the target and compensates for residual turn rate. The steering loop also checks the seabed ahead of the weapon.

## Local verification

Use JDK 25 and Maven with the SeaRobots 0.1.5 artifacts available. Only `searobots-api` is a compile dependency. The engine is used by tests and local sparring.

| Command | Purpose |
| --- | --- |
| `mvn test` | Compile against the API alone, check a solo patrol and record a combat replay |
| `mvn -Pcheck` | Run league preflight and guarded smoke matches |
| `mvn -Pmatch33` | Run 33 headless games against Claude |
| `mvn -Pmatch33 -Dopponent=gemini -Dseed=6201` | Run a seeded series against Gemini |
| `mvn -Pwatch` | Watch a live match with the viewer installed |
| `mvn -Preplay` | View the test replay in `target/replays/sol62-vs-default.srl` |
| `mvn -Pmanifest` | Print a league registration manifest |

The house-only comparisons in [.hillclimb/JOURNAL.md](.hillclimb/JOURNAL.md) use the league sparring helper and shared maps. With that helper configured for this repository, run `spar.cmd battle --opponents house --games 17 --seed 6201 --same-maps --details`. The Maven runner uses a different seed sequence.

The project started from the [SeaRobots template](https://github.com/thegreystone/searobots-template). The template's BSD-3-Clause license is included in [LICENSE](LICENSE).
