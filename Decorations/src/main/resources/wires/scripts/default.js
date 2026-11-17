// All dimensions are blocks/metres. The resource rod is centred, +Y long,
// one block tall and 1/16 block wide; scale converts these nominal dimensions.
function generate(start, end) {
    const ROD_WIDTH = 1 / 16;
    const CONTACT_DIAMETER = 0.025;
    const MESSENGER_DIAMETER = 0.025;
    const DROPPER_DIAMETER = 0.0125;
    const SUPPORT_HEIGHT = 1.5;
    const SAG = 0.75;
    const MAX_CHORD_ERROR = 0.01;
    const DROPPER_SPACING = 5;
    const parts = [];
    const dx = end.x - start.x;
    const dy = end.y - start.y;
    const dz = end.z - start.z;
    const length = Math.hypot(dx, dy, dz);
    if (length === 0) return parts;

    function contact(t) {
        return {x: start.x + dx * t, y: start.y + dy * t, z: start.z + dz * t};
    }
    function messenger(t) {
        const point = contact(t);
        point.y += SUPPORT_HEIGHT - 4 * SAG * t * (1 - t);
        return point;
    }
    function rod(a, b, diameter) {
        const x = b.x - a.x, y = b.y - a.y, z = b.z - a.z;
        const segmentLength = Math.hypot(x, y, z);
        if (segmentLength === 0) return;
        // Rotate +Y to the segment. atan2 remains stable for downward vertical rods.
        const horizontal = Math.hypot(x, z);
        let rotation;
        if (horizontal === 0) {
            rotation = y < 0 ? {x: 1, y: 0, z: 0, w: 0} : {x: 0, y: 0, z: 0, w: 1};
        } else {
            const halfAngle = Math.atan2(horizontal, y) / 2;
            const sine = Math.sin(halfAngle);
            rotation = {x: z / horizontal * sine, y: 0, z: -x / horizontal * sine, w: Math.cos(halfAngle)};
        }
        parts.push({
            position: {x: (a.x + b.x) / 2, y: (a.y + b.y) / 2, z: (a.z + b.z) / 2},
            rotation,
            scale: {x: diameter / ROD_WIDTH, y: segmentLength, z: diameter / ROD_WIDTH},
            item: {material: "PAPER", itemModelKey: "javarailways:wire_rod"}
        });
    }
    function curve(t0, a, t1, b) {
        const mid = (t0 + t1) / 2;
        const point = messenger(mid);
        const error = Math.hypot(point.x - (a.x + b.x) / 2,
                                 point.y - (a.y + b.y) / 2,
                                 point.z - (a.z + b.z) / 2);
        if (error > MAX_CHORD_ERROR) {
            curve(t0, a, mid, point);
            curve(mid, point, t1, b);
        } else {
            rod(a, b, MESSENGER_DIAMETER);
        }
    }

    // The contact wire is exactly the stored baseline and needs one display entity.
    rod(start, end, CONTACT_DIAMETER);
    const intervals = Math.ceil(length / DROPPER_SPACING);
    // Split at dropper positions first, so every dropper meets a rendered curve vertex.
    for (let i = 0; i < intervals; i++) {
        const t0 = i / intervals, t1 = (i + 1) / intervals;
        curve(t0, messenger(t0), t1, messenger(t1));
    }
    for (let i = 0; i <= intervals; i++) {
        const t = i / intervals;
        rod(contact(t), messenger(t), DROPPER_DIAMETER);
    }
    return parts;
}
