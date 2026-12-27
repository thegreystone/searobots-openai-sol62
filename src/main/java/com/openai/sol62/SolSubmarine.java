package com.openai.sol62;

import se.hirt.searobots.api.*;

import static java.lang.Math.*;
import static com.openai.sol62.Track.*;

public final class SolSubmarine implements SubmarineController {
    private Navigation navigation;
    private TerrainMap terrain;
    private Track target;
    private double lastShot;
    private double lastThreat;
    private double threatBearing;
    private double threatRange;
    private double threatDepth;
    private Vec3[] previousEchoes;
    private double previousPing;
    private double turn;
    private double heardBearing;
    private double heardTime;
    private double searchStart;

    @Override
    public String name() {
        return "Sol 6.2";
    }

    @Override
    public String shortName() {
        return "S2";
    }

    @Override
    public TorpedoController createTorpedoController() {
        return new SolTorpedo();
    }

    @Override
    public void onMatchStart(MatchContext context) {
        navigation = new Navigation(context);
        terrain = context.terrain();
        target = new Track();
        lastShot = lastThreat = -1000;
        turn = 1;
        heardTime = -1000;
        searchStart = 0;
        previousEchoes = new Vec3[0];
        previousPing = -1000;
    }

    @Override
    public void onTick(SubmarineInput input, SubmarineOutput output) {
        double now = input.tick() * input.deltaTimeSeconds();
        SubmarineState self = input.self();
        Pose pose = self.pose();
        Vec3 p = pose.position();
        if (input.activeSonarCooldownTicks() == 0) {
            output.activeSonarPing();
        }
        if (!input.activeSonarReturns().isEmpty()) {
            assessThreats(input, p, now);
        }
        for (SonarContact echo : input.activeSonarReturns()) {
            if (echo.classification() == SonarContact.Classification.SUBMARINE) {
                target.update(locate(p, echo), now, echo.range());
            }
        }

        for (SonarContact contact : input.sonarContacts()) {
            if (contact.classification() == SonarContact.Classification.SUBMARINE
                    && contact.signalExcess() > 40) {
                heardTime = now;
                heardBearing = contact.bearing();
            }
        }

        double center = atan2(-p.x(), -p.y());
        double course = center;
        boolean tracking = target.fixes > 0 && now - target.time < 40;
        boolean evading = now - lastThreat < 25;
        if (tracking) {
            Vec3 offset = target.predict(now).subtract(p);
            double range = offset.length();
            double uncertainty = 0.04 * range + 10 * (now - target.time);
            double confidence = range / (range + uncertainty);
            output.publishContactEstimate(new ContactEstimate(p.x() + offset.x(), p.y() + offset.y(),
                    confidence, confidence, uncertainty, bearing(target.velocity), target.velocity.length(), "active"));
            double lead = min(30, intercept(offset, target.velocity, 22));
            Vec3 aim = offset.add(target.velocity.scale(lead));
            course = bearing(aim);
            double angle = wrap(course - pose.heading());
            int remaining = self.torpedoesRemaining();
            // Repeated long pursuits can leave little range at the end.
            // Close a little more once half the supply is gone.
            double launchRange = remaining <= 4 ? 3300 : 3500;
            boolean attack = remaining > 0 && range < launchRange && now - target.time < 7
                    && (!evading || threatRange > 1700)
                    && abs(angle) < 0.65 && range > 140;
            if (attack && now - lastShot >= 7 && clearTube(pose)) {
                fire(output, now, pose);
                lastShot = now;
                turn = angle < 0 ? 1 : -1;
            }
            if (now - lastShot < 50 || remaining == 0) {
                course = bearing(offset) + turn * 1.9;
            }
            if (evading && !attack) {
                course = threatBearing + PI;
            }
        }
        if (!tracking && now - heardTime < 25) {
            course = heardBearing;
        }
        if (!tracking && evading) {
            course = threatBearing + PI;
        }
        if (tracking || evading || now - heardTime < 25) {
            searchStart = now;
        } else if (self.torpedoesRemaining() == 8 && now - searchStart > 900) {
            // Break out of a repeated central orbit only after a long search.
            double sector = floor((now - searchStart - 900) / 320);
            double heading = sector * 1.75;
            course = atan2(3900 * sin(heading) - p.x(), 3900 * cos(heading) - p.y());
        }
        double depth = evading ? -90 + 48 * sin(now * 0.076) : -60;
        if (evading && threatRange < 360) {
            // Move away from the incoming depth, leaving the horizontal
            // escape course in place. Allow for the next few seconds of climb.
            double projected = p.z() + 8 * self.velocity().linear().z();
            depth = projected > threatDepth && p.z() < -45 ? -15 : -185;
        }
        navigation.steer(input, output, course, depth);
        output.setStatus(evading ? "Evading" : tracking ? "Tracking" : "Searching");
    }

    // Compare consecutive returns in world coordinates so our own motion does
    // not turn an outgoing projectile into an apparent incoming one.
    private void assessThreats(SubmarineInput input, Vec3 origin, double now) {
        Vec3[] echoes = new Vec3[input.activeSonarReturns().size()];
        double nearest = 2600;
        int count = 0;
        for (SonarContact echo : input.activeSonarReturns()) {
            if (echo.classification() != SonarContact.Classification.TORPEDO) {
                continue;
            }
            Vec3 point = locate(origin, echo);
            echoes[count++] = point;
            if (echo.range() >= nearest || echo.estimatedSpeed() < 8) {
                continue;
            }
            Vec3 match = null;
            double best = 250;
            for (Vec3 previous : previousEchoes) {
                if (previous == null) {
                    break;
                }
                double distance = previous.distanceTo(point);
                if (distance < best) {
                    match = previous;
                    best = distance;
                }
            }
            if (match != null && now - previousPing < 8) {
                double approach = match.distanceTo(origin) - echo.range();
                if (approach < 25 && echo.range() > 350) {
                    continue;
                }
            } else if (echo.range() > 900 || now - lastShot < 15) {
                continue;
            }
            nearest = echo.range();
            lastThreat = now;
            threatRange = nearest;
            threatBearing = echo.bearing();
            threatDepth = point.z();
        }
        previousEchoes = echoes;
        previousPing = now;
    }

    // The projectile must clear the seabed and the launching hull before turning.
    private boolean clearTube(Pose pose) {
        Vec3 p = pose.position();
        double dx = sin(pose.heading()) * cos(pose.pitch());
        double dy = cos(pose.heading()) * cos(pose.pitch());
        for (int d = 40; d <= 160; d += 10) {
            double floor = terrain.elevationAt(p.x() + d * dx, p.y() + d * dy);
            if (floor + 10 > p.z() + d * sin(pose.pitch())) {
                return false;
            }
        }
        return true;
    }

    private void fire(SubmarineOutput output, double now, Pose pose) {
        Vec3 point = target.predict(now);
        Vec3 v = target.velocity;
        String mission = point.x() + "," + point.y() + "," + point.z() + ","
                + v.x() + "," + v.y() + "," + v.z() + "," + now;
        output.launchTorpedo(new TorpedoLaunchCommand(pose.heading(), pose.pitch(), 6, mission));
    }
}
