package com.openai.sol62;

import se.hirt.searobots.api.*;

import static java.lang.Math.*;
import static com.openai.sol62.Track.*;

/** Autonomous pursuit with a separate sonar track for each projectile. */
final class SolTorpedo implements TorpedoController {
    private final Track target = new Track();
    private TerrainMap terrain;
    private Vec3 launch;
    private double launchTime;
    private double minimumPitch;
    private double detourTurn;

    @Override
    public void onLaunch(TorpedoLaunchContext context) {
        terrain = context.terrain();
        launch = context.launchPosition();
        String[] data = context.missionData().split(",");
        target.position = new Vec3(Double.parseDouble(data[0]), Double.parseDouble(data[1]),
                Double.parseDouble(data[2]));
        target.velocity = new Vec3(Double.parseDouble(data[3]), Double.parseDouble(data[4]),
                Double.parseDouble(data[5]));
        launchTime = Double.parseDouble(data[6]);
        target.time = launchTime;
        target.fixes = 1;
    }

    @Override
    public void onTick(TorpedoInput input, TorpedoOutput output) {
        double now = input.tick() * input.deltaTimeSeconds();
        Pose pose = input.self();
        Vec3 origin = pose.position();
        if (input.activeSonarCooldownTicks() == 0) {
            output.activeSonarPing();
        }
        double best = Double.POSITIVE_INFINITY;
        Vec3 fix = null;
        for (SonarContact echo : input.activeSonarReturns()) {
            Vec3 candidate = locate(origin, echo);
            // The launching boat can be the strongest return for much of the run.
            if (candidate.distanceTo(launch) < 45 + (now - launchTime) * 16
                    && candidate.distanceTo(target.predict(now)) > 100 + 0.08 * echo.range()) {
                continue;
            }
            double error = candidate.distanceTo(target.predict(now));
            if (error < best) {
                best = error;
                fix = candidate;
            }
        }
        if (fix != null) {
            target.update(fix, now, origin.distanceTo(fix));
        }

        Vec3 offset = target.predict(now).subtract(origin);
        double time = intercept(offset, target.velocity, 22);
        // Long extrapolations are unreliable while the target is turning.
        double lead = min(time, 25);
        Vec3 aim = offset.add(target.velocity.scale(lead));
        Vec3 groundVelocity = input.groundVelocity();
        Vec3 current = groundVelocity.subtract(input.velocity().linear());
        aim = aim.subtract(current.scale(lead));
        double yawError = wrap(bearing(aim) - pose.heading());
        double pitch = atan2(aim.z(), hypot(aim.x(), aim.y()));
        if (input.tick() % 5 == 0 || now - launchTime < 3) {
            minimumPitch = clearance(pose);
        }
        if (input.tick() % 25 == 0) {
            detourTurn = time > 20 ? chooseDetour(pose, yawError) : 0;
        }
        if (detourTurn != 0) {
            yawError = detourTurn;
        }
        pitch = max(pitch, minimumPitch);
        Vec3 rates = input.velocity().angular();
        // Cancel the angular displacement that will accrue while the fins unwind.
        double yawLag = min(8, time * 0.45);
        double pitchLag = min(5, time * 0.45);
        // Lead the rotating line of sight during the final approach. Taper the
        // correction to zero at both ends of the window to avoid a steering jump.
        if (time < 20 && offset.lengthSquared() > 1) {
            Vec3 relative = target.velocity.subtract(groundVelocity);
            double horizontal = hypot(offset.x(), offset.y());
            double yawRate = (relative.x() * offset.y() - relative.y() * offset.x())
                    / max(1, horizontal * horizontal);
            double closing = -offset.dot(relative) / offset.lengthSquared();
            double pitchRate = (relative.z() + offset.z() * closing) / max(1, horizontal);
            double correction = min(time, 20 - time) * 0.6;
            yawError += correction * yawRate;
            pitch += correction * pitchRate;
        }
        output.setRudder(Math.clamp(5 * (yawError - yawLag * rates.z()), -0.67, 0.67));
        output.setSternPlanes(Math.clamp(5 * (pitch - pose.pitch() - pitchLag * rates.y()), -0.67, 0.67));
        output.setThrottle(1);
        Vec3 point = origin.add(aim);
        output.publishTarget(point.x(), point.y(), point.z());
    }

    // A rise near the surface requires a horizontal detour. Check the route
    // early enough for the projectile to build yaw before reaching the shoal.
    private double chooseDetour(Pose pose, double aimError) {
        Vec3 p = pose.position();
        double ahead = pose.heading();
        double x = sin(ahead);
        double y = cos(ahead);
        for (int d = 40; d <= 510; d += 10) {
            if (terrain.elevationAt(p.x() + d * x, p.y() + d * y) > -8) {
                return bestTurn(p, ahead, aimError);
            }
        }
        return 0;
    }

    private double bestTurn(Vec3 p, double heading, double aimError) {
        double best = Double.POSITIVE_INFINITY;
        double result = 0;
        for (int i = -4; i <= 4; i++) {
            double turn = i * 0.32;
            double dx = sin(heading + turn);
            double dy = cos(heading + turn);
            double cost = abs(turn - aimError) + 0.5 * abs(turn - detourTurn);
            for (int d = 80; d <= 560; d += 20) {
                double floor = terrain.elevationAt(p.x() + dx * d, p.y() + dy * d);
                cost += max(0, floor + 18) * 0.04;
            }
            if (cost < best) {
                best = cost;
                result = turn;
            }
        }
        return result;
    }

    private double clearance(Pose pose) {
        Vec3 p = pose.position();
        double x = sin(pose.heading());
        double y = cos(pose.heading());
        double slope = -1;
        for (int d = 10; d <= 320; d += 10) {
            double floor = terrain.elevationAt(p.x() + x * d, p.y() + y * d);
            slope = max(slope, (floor + 9 - p.z()) / d);
        }
        return atan(slope);
    }
}
