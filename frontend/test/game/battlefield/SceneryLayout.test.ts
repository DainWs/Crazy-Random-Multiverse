import { describe, expect, it } from 'vitest';
import SceneryLayout from '@/game/battlefield/SceneryLayout';

// VIEW-68
describe('SceneryLayout', () => {
  const image = { width: 1920, height: 1080 };

  it('covers the whole window', () => {
    expect(new SceneryLayout({ width: 1000, height: 600 }).windowSize()).toEqual({ width: 1000, height: 600 });
  });

  it('starts the tiles at the origin when the window is as big as the image', () => {
    expect(new SceneryLayout({ width: 1920, height: 1080 }).surroundingsTilePosition(image)).toEqual({ x: 0, y: 0 });
  });

  it('starts the tiles inside the image when the window is smaller', () => {
    expect(new SceneryLayout({ width: 1000, height: 600 }).surroundingsTilePosition(image)).toEqual({ x: 460, y: 240 });
  });

  it('starts the tiles before the image when the window is bigger, so the next tile fills the edge', () => {
    expect(new SceneryLayout({ width: 2000, height: 1080 }).surroundingsTilePosition(image)).toEqual({ x: -40, y: 0 });
  });
});
