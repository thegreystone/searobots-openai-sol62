package com.openai.sol62;

import se.hirt.searobots.api.*;

import static java.lang.Math.*;
import static com.openai.sol62.Track.*;

public final class SolSubmarine implements SubmarineController {
    private MatchContext world;
    private Track target;
    private double lastShot;
    private double lastThreat;
    private double threatBearing;
    private double turn;
    private double floor;
    private double depth;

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
        world = context;
        target = new Track();
        lastShot = lastThreat = -1000;
        turn = 1;
        depth = -90;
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
            boolean attack = remaining > 0 && range < 2600 && now - target.time < 7
                    && abs(angle) < 0.65 && range > 140;
            if (attack && now - lastShot >= 8) {
                fire(output, now, pose);
                lastShot = now;
                turn = angle < 0 ? 1 : -1;
            }
            if (now - lastShot < 30 || remaining == 0) {
                course = bearing(offset) + turn * 1.9;
            }
            if (evading && !attack) {
                course = threatBearing + PI;
            }
        }
        if (!tracking && evading) {
            course = threatBearing + PI;
        }
        if (world.config().battleArea().distanceToBoundary(p.x(), p.y()) < 1150) {
            course = center;
        }
        if (input.tick() % 10 == 0) {
            floor = floorAhead(pose, self.velocity().angular().z());
            double desired = tracking ? -110 + 65 * sin(now * 0.076) : -65;
            depth = max(desired, floor + 35);
        }
        double yaw = self.velocity().angular().z();
        double error = wrap(course - pose.heading());
        output.setThrottle(1);
        output.setRudder(Math.clamp(1.6 * (error - 21 * yaw), -0.56, 0.56));
        double pitch = pose.pitch();
        double rate = self.velocity().angular().y();
        double climb = self.velocity().linear().z();
        double desiredPitch = Math.clamp((depth - p.z() - climb * 7) / 180, -0.36, 0.36);
        output.setSternPlanes(Math.clamp(2.5 * (desiredPitch - pitch - 9 * rate), -0.56, 0.56));
        output.setBallast(Math.clamp(0.5 + (depth - p.z() - climb * 12) / 50, 0, 1));
        output.setStatus(evading ? "Evading" : tracking ? "Tracking" : "Searching");
    }

    private double floorAhead(Pose pose, double yaw) {
        Vec3 p = pose.position();
        double floor = world.terrain().elevationAt(p.x(), p.y());
        double x = p.x();
        double y = p.y();
        for (int i = 1; i <= 30; i++) {
            double heading = pose.heading() + yaw * i;
            x += 15 * sin(heading);
            y += 15 * cos(heading);
            floor = max(floor, world.terrain().elevationAt(x, y) - 2.0 * i);
        }
        return floor;
    }

    private void fire(SubmarineOutput output, double now, Pose pose) {
        Vec3 point = target.predict(now);
        Vec3 v = target.velocity;
        String mission = point.x() + "," + point.y() + "," + point.z() + ","
                + v.x() + "," + v.y() + "," + v.z() + "," + now;
        output.launchTorpedo(new TorpedoLaunchCommand(pose.heading(), pose.pitch(), 6, mission));
    }
}
