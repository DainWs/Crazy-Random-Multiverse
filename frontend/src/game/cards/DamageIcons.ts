import type { Point2D } from "@/domain/Geometry";

type DamageIcon = 'HEART' | 'SHIELD' | 'MAGIC_SHIELD' | 'SWORD' | 'CROSSED_SWORDS';

/** One of the crossed swords before leaning: thick, because the black line drawn over its edge hides half of its own thickness. */
const THICK_SWORD_OUTLINE: Point2D[] = [
  { x: 0, y: -0.6 }, { x: 0.14, y: -0.42 }, { x: 0.14, y: 0.12 }, { x: 0.3, y: 0.12 }, { x: 0.3, y: 0.36 }, { x: 0.13, y: 0.36 },
  { x: 0.13, y: 0.57 }, { x: -0.13, y: 0.57 }, { x: -0.13, y: 0.36 }, { x: -0.3, y: 0.36 }, { x: -0.3, y: 0.12 },
  { x: -0.14, y: 0.12 }, { x: -0.14, y: -0.42 }
];

/** How far each of the crossed swords leans from the vertical, in radians. */
const CROSSED_SWORD_TILT = Math.PI / 4;

/** The outlines of each icon of the floating text, from the back to the front, in a square from -0.5 to 0.5 with y growing down (VIEW-6, VIEW-36). */
const ICON_OUTLINES = new Map<DamageIcon, Point2D[][]>([
  ['HEART', [[
    { x: 0, y: 0.5 }, { x: -0.5, y: -0.05 }, { x: -0.5, y: -0.3 }, { x: -0.3, y: -0.5 }, { x: -0.1, y: -0.45 },
    { x: 0, y: -0.3 }, { x: 0.1, y: -0.45 }, { x: 0.3, y: -0.5 }, { x: 0.5, y: -0.3 }, { x: 0.5, y: -0.05 }
  ]]],
  ['SHIELD', [[{ x: -0.4, y: -0.5 }, { x: 0.4, y: -0.5 }, { x: 0.4, y: 0.05 }, { x: 0, y: 0.5 }, { x: -0.4, y: 0.05 }]]],
  ['SWORD', [[
    { x: 0, y: -0.5 }, { x: 0.1, y: -0.3 }, { x: 0.1, y: 0.1 }, { x: 0.35, y: 0.1 }, { x: 0.35, y: 0.22 }, { x: 0.1, y: 0.22 },
    { x: 0.1, y: 0.4 }, { x: 0.2, y: 0.5 }, { x: -0.2, y: 0.5 }, { x: -0.1, y: 0.4 }, { x: -0.1, y: 0.22 }, { x: -0.35, y: 0.22 },
    { x: -0.35, y: 0.1 }, { x: -0.1, y: 0.1 }, { x: -0.1, y: -0.3 }
  ]]],
  ['CROSSED_SWORDS', [tilt(THICK_SWORD_OUTLINE, -CROSSED_SWORD_TILT), tilt(THICK_SWORD_OUTLINE, CROSSED_SWORD_TILT)]],
  ['MAGIC_SHIELD', [[
    { x: 0, y: -0.5 }, { x: 0.4, y: -0.15 }, { x: 0.3, y: 0.3 }, { x: 0, y: 0.5 }, { x: -0.3, y: 0.3 }, { x: -0.4, y: -0.15 }
  ]]]
]);

function tilt(points: Point2D[], angle: number): Point2D[] {
  const [sin, cos] = [Math.sin(angle), Math.cos(angle)];

  return points.map(({ x, y }) => ({ x: x * cos - y * sin, y: x * sin + y * cos }));
}

/** The points of each outline of the icon, for an icon `size` tall, centered on the origin. */
function damageIconOutlines(icon: DamageIcon, size: number): Point2D[][] {
  return ICON_OUTLINES.get(icon)!.map((outline) => outline.map(({ x, y }) => ({ x: x * size, y: y * size })));
}

export type { DamageIcon };
export { damageIconOutlines };
