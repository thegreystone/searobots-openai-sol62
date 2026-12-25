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
    private double turn;
    private double heardBearing;
    private double heardTime;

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
        for (SonarContact echo : input.activeSonarReturns()) {
            if (echo.classification() == SonarContact.Classification.SUBMARINE) {
                target.update(locate(p, echo), now, echo.range());
            } else if (echo.classification() == SonarContact.Classification.TORPEDO
                    && echo.range() < 1500 && abs(wrap(echo.bearing() - pose.heading())) > 0.4) {
                lastThreat = now;
                threatBearing = echo.bearing();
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
            double lead = min(30, intercept(offset, target.velocity, 22));
            Vec3 aim = offset.add(target.velocity.scale(lead));
            course = bearing(aim);
            double angle = wrap(course - pose.heading());
            int remaining = self.torpedoesRemaining();
            boolean attack = remaining > 0 && range < 3500 && now - target.time < 7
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
        double depth = evading ? -90 + 48 * sin(now * 0.076) : -60;
        navigation.steer(input, output, course, depth);
        output.setStatus(evading ? "Evading" : tracking ? "Tracking" : "Searching");
    }

    // Before the weapon can turn, it must clear the seabed and the launching hull.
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
